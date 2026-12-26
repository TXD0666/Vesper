package io.vesper.cinema
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.util.Locale
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.withPermit

data class CinemaEntry(val id:String,val title:String,val original:String="",val year:String="",val kind:String="Фильм",val overview:String="",val poster:String="",val backdrop:String="",val rating:String="",val source:String="",val page:String="",val streams:List<String> = emptyList(),
 val places:List<Destination> = emptyList(),val people:String="",val genre:String="",val runtime:String="",val trailer:String="",val imdb:String="",val popularity:Double=0.0,val released:String="",val infoUrl:String="",val country:String="",val votes:Int=0)
data class SearchBatch(val entries:List<CinemaEntry>,val failures:List<String> = emptyList())
object CinemaCatalog {

 fun token(c:Context)=c.getSharedPreferences("nocturne_settings",Context.MODE_PRIVATE).getString("tmdb","").orEmpty()
 fun setToken(c:Context,t:String){c.getSharedPreferences("nocturne_settings",Context.MODE_PRIVATE).edit().putString("tmdb",t.trim()).apply()}
 private fun enc(s:String)=URLEncoder.encode(s,"UTF-8")
 private fun clean(s:String)=s.replace(Regex("<[^>]+>")," ").replace("&amp;","&").replace(Regex("\\s+")," ").trim()
 private fun norm(s:String)=s.lowercase(Locale.ROOT).replace('ё','е').replace(Regex("[^\\p{L}\\p{N}]"),"")
 private fun JSONObject.str(k:String)=optString(k).let{if(it=="null")"" else it}
 private fun date(s:String)=s.take(4)
 private fun valid(s:String)=Obsidian.classify(s)==1
 private fun request(url:String,token:String="",range:Boolean=false,host:String?=null):HttpURLConnection {
  require(valid(url)){"HTTPS required"}
  var current=url
  repeat(5){
   if(host!=null){
      val uri=java.net.URI(current)
      require(uri.scheme=="https"&&uri.host==host&&uri.port in listOf(-1,443)&&uri.userInfo==null){"host changed"}
   }
   val c=(URL(current).openConnection() as HttpURLConnection).apply{instanceFollowRedirects=false;connectTimeout=3800;readTimeout=5200;setRequestProperty("User-Agent","VESPER/0.20.1 (https://github.com/TXD0666/Vesper)");setRequestProperty("Accept-Encoding","identity");if(range)setRequestProperty("Range","bytes=0-4095");if(token.isNotBlank()&&URL(current).host=="api.themoviedb.org")setRequestProperty("Authorization","Bearer "+token)}
   try{val code=c.responseCode
    if(code in 300..399&&code!=304){val next=c.getHeaderField("Location")?:error("Redirect without location");current=URL(URL(current),next).toString();c.disconnect();require(valid(current)){"HTTPS redirect required"}}
    else return c
   }catch(e:Exception){c.disconnect();throw e}
  }
  error("Redirect limit")
 }
 internal fun publicPage(url:String,host:String)=json(url,host=host)
 internal fun json(url:String,token:String="",host:String?=null):String{
 val c=request(url,token,host=host)
 try{require(c.responseCode in 200..299){"HTTP "+c.responseCode};val out=java.io.ByteArrayOutputStream();c.inputStream.use{input->val b=ByteArray(8192);while(true){val n=input.read(b);if(n<0)break;require(out.size()+n<4_000_000){"Response too large"};out.write(b,0,n)}};return out.toString("UTF-8")}finally{c.disconnect()}
 }
 private fun tmdbEntry(o:JSONObject):CinemaEntry? {
 val type=o.str("media_type").ifBlank{if(o.has("title"))"movie" else "tv"};if(type!="movie"&&type!="tv")return null
 val id=o.optInt("id");if(id<=0||o.optBoolean("adult"))return null
 val title=o.str(if(type=="movie")"title" else "name");if(title.isBlank())return null
 val orig=o.str(if(type=="movie")"original_title" else "original_name")
 val poster=o.str("poster_path");val back=o.str("backdrop_path")
 return CinemaEntry("tmdb-"+type+"-"+id,title,orig,date(o.str(if(type=="movie")"release_date" else "first_air_date")),if(type=="tv")"Сериал" else if(o.optJSONArray("genre_ids")?.let{ids->(0 until ids.length()).any{ids.optInt(it)==16}}==true)"Мультфильм" else "Фильм",o.str("overview"),if(poster.startsWith("/"))"https://image.tmdb.org/t/p/w500"+poster else "",if(back.startsWith("/"))"https://image.tmdb.org/t/p/w780"+back else "",o.optDouble("vote_average",0.0).takeIf{it>0}?.let{String.format(Locale.US,"%.1f",it)}?:"","TMDB · метаданные","https://www.themoviedb.org/"+type+"/"+id,votes=o.optInt("vote_count").coerceAtLeast(0))
 }
 private fun tmdb(q:String,t:String):List<CinemaEntry>{
 val spec=Discovery.parse(q)
 val baseUrl="https://api.themoviedb.org/3/"
 fun rows(path:String):List<JSONObject>{
    val a=JSONObject(json(baseUrl+path,t)).getJSONArray("results")
    return (0 until minOf(a.length(),60)).mapNotNull{a.optJSONObject(it)}
 }
 val params="?language=ru-RU&include_adult=false"
 if(q.isBlank())return rows("trending/all/week?language=ru-RU").mapNotNull(::tmdbEntry)
 if(spec.genre!=null||spec.text.isBlank()){
    return listOf("movie","tv").flatMap{type->
        val genre=spec.genre?.let{if(type=="tv")when(it){28->10759;878->10765;53,27,10749->return@flatMap emptyList<CinemaEntry>();else->it}else it}
        val yearKey=if(type=="movie")"primary_release_year" else "first_air_date_year"
        val path="discover/"+type+params+"&sort_by=popularity.desc"+
          (genre?.let{"&with_genres="+it}?:"")+(if(spec.year.isBlank())"" else "&"+yearKey+"="+spec.year)
        rows(path).mapNotNull(::tmdbEntry)
    }
 }
 val hits=rows("search/multi"+params+"&query="+enc(spec.text))
 val actor=hits.firstOrNull{it.str("media_type")=="person"&&!it.optBoolean("adult")&&it.optInt("id")>0}
 val cast=actor?.let{
    val a=JSONObject(json(baseUrl+"person/"+it.optInt("id")+"/combined_credits?language=ru-RU",t)).optJSONArray("cast")
    (0 until (a?.length()?:0)).mapNotNull{idx->a?.optJSONObject(idx)}.sortedByDescending{row->row.optDouble("popularity",0.0)}.take(35)
 }.orEmpty()
 return (hits+cast).mapNotNull(::tmdbEntry)
 }
 private fun tvmaze(q:String):List<CinemaEntry>{
 val a=JSONArray(json(if(q.isBlank())"https://api.tvmaze.com/shows?page=0" else "https://api.tvmaze.com/search/shows?q="+enc(q)))
 return (0 until minOf(a.length(),20)).mapNotNull{i->val row=a.optJSONObject(i)?:return@mapNotNull null;val o=if(q.isBlank())row else row.optJSONObject("show")?:return@mapNotNull null;val title=o.str("name");if(title.isBlank())return@mapNotNull null
 CinemaEntry("tvmaze-"+o.optInt("id"),title,title,date(o.str("premiered")),"Сериал",clean(o.str("summary")),o.optJSONObject("image")?.str("medium").orEmpty(),rating=o.optJSONObject("rating")?.str("average").orEmpty(),source="TVmaze · CC BY-SA",page=o.str("url"),
    imdb=o.optJSONObject("externals")?.str("imdb").orEmpty().takeIf{it.startsWith("tt")}.orEmpty(),
    genre=o.optJSONArray("genres")?.let{a->(0 until a.length()).joinToString(", "){genreNames[a.optString(it)]?:a.optString(it)}}.orEmpty(),
    runtime=o.str("runtime").toIntOrNull()?.toString().orEmpty(),released=o.str("premiered")).let(Russian191::local)}
 }
 private fun wikidata(q:String):List<CinemaEntry>{
 if(q.isBlank())return emptyList()
 val api="https://www.wikidata.org/w/api.php?format=json&"
 val lang=if(q.any{it in 'А'..'я'||it=='ё'||it=='Ё'})"ru" else "en"
 val hits=JSONObject(json(api+"action=wbsearchentities&language="+lang+"&uselang="+lang+"&type=item&limit=18&search="+enc(q))).getJSONArray("search")
 val ids=(0 until hits.length()).mapNotNull{hits.optJSONObject(it)?.str("id")?.takeIf{v->v.matches(Regex("Q[0-9]+"))}}
 if(ids.isEmpty())return emptyList()
 val entities=JSONObject(json(api+"action=wbgetentities&props=labels%7Cdescriptions%7Cclaims&languages=ru%7Cen&ids="+enc(ids.joinToString("|")))).getJSONObject("entities")
 return ids.mapNotNull{id->
  val o=entities.optJSONObject(id)?:return@mapNotNull null
  fun localized(key:String,language:String)=o.optJSONObject(key)?.optJSONObject(language)?.str("value").orEmpty()
  val ru=localized("labels","ru");val en=localized("labels","en");val desc=localized("descriptions","ru");val enDesc=localized("descriptions","en");val both=(desc+" "+enDesc).lowercase(Locale.ROOT)
  val series=listOf("телесериал","телевизионный сериал","tv series","television series","web series","аниме-сериал").any{both.contains(it)}
  val movie=listOf("фильм","film","movie","мультфильм","кинокартина").any{both.contains(it)}
  if((!series&&!movie)||listOf("персонаж","character","film series","серия фильмов","film festival","кинофестиваль","порнограф","pornographic").any{both.contains(it)})return@mapNotNull null
  val title=ru.ifBlank{en};if(title.isBlank())return@mapNotNull null
  val file=o.optJSONObject("claims")?.optJSONArray("P18")?.optJSONObject(0)?.optJSONObject("mainsnak")?.optJSONObject("datavalue")?.str("value").orEmpty()
  val image=if(file.isNotBlank()&&!file.endsWith(".svg",true))"https://commons.wikimedia.org/wiki/Special:FilePath/"+enc(file).replace("+","%20")+"?width=500" else ""
  val year=o.optJSONObject("claims")?.optJSONArray("P577")?.optJSONObject(0)?.optJSONObject("mainsnak")?.optJSONObject("datavalue")?.optJSONObject("value")?.str("time")?.removePrefix("+")?.take(4).orEmpty().takeIf{it.all(Char::isDigit)}.orEmpty()
  CinemaEntry("wiki-"+id,title,en,year,if(series)"Сериал" else if(both.contains("мультфильм")||both.contains("animated film"))"Мультфильм" else "Фильм",desc.ifBlank{enDesc},poster=image,source="Wikidata · CC0 / Commons",page="https://www.wikidata.org/wiki/"+id)
 }
 }
 private fun apple(q:String):List<CinemaEntry>{
 if(q.isBlank())return emptyList()
 val a=JSONObject(json("https://itunes.apple.com/search?media=movie&entity=movie&limit=20&country=US&term="+enc(q))).getJSONArray("results")
 return (0 until minOf(a.length(),20)).mapNotNull{i->val o=a.optJSONObject(i)?:return@mapNotNull null;val title=o.str("trackName");if(title.isBlank())return@mapNotNull null;CinemaEntry("apple-"+o.optLong("trackId"),title,title,date(o.str("releaseDate")),"Фильм",o.str("longDescription"),source="Apple · каталог магазина США",page=o.str("trackViewUrl"))}
 }
 private fun legacyUserSources(c:Context):List<Pair<String,String>> = runCatching{val a=JSONArray(c.getSharedPreferences("vesper_sources",Context.MODE_PRIVATE).getString("list","[]")?:"[]");(0 until a.length()).mapNotNull{i->val o=a.getJSONObject(i);if(o.str("kind")=="catalog"&&valid(o.str("url")))o.str("name") to o.str("url") else null}.take(8)}.getOrDefault(emptyList())
 private val bodies=android.util.LruCache<String,Pair<Long,String>>(3)
 private fun providerText(url:String):String{
    val now=android.os.SystemClock.elapsedRealtime()
    bodies.get(url)?.let{if(now-it.first<90000)return it.second}
    return json(url).also{if(it.length<750000)bodies.put(url,now to it)}
 }
 private fun custom(s:Pair<String,String>):List<CinemaEntry>{
 val raw=providerText(s.second).trim();val a=if(raw.startsWith("["))JSONArray(raw)else JSONObject(raw).getJSONArray("videos")
 return (0 until minOf(a.length(),1000)).mapNotNull{i->val o=a.optJSONObject(i)?:return@mapNotNull null;val title=o.str("title");val url=o.str("url");if(title.isBlank()||!valid(url))return@mapNotNull null
 val alt=o.optJSONArray("alternatives");val links=(listOf(url)+(0 until (alt?.length()?:0)).mapNotNull{alt?.optString(it)?.takeIf(::valid)}).distinct().take(5)
 CinemaEntry("custom-"+s.second.hashCode()+"-"+i,title,o.str("original"),o.str("year").take(4),o.str("kind").ifBlank{"Фильм"},o.str("note"),o.str("poster").takeIf(::valid).orEmpty(),source=s.first,streams=links)}
 }
 private fun matches(e:CinemaEntry,q:String):Boolean{
 if(q.isBlank())return true;val n=norm(q);if(n.isBlank())return true
 return RebornIndex.rank(e,q)>=60||e.year==q.trim()
 }
 fun connect(metadata:CinemaEntry,available:List<CinemaEntry>):CinemaEntry{
 if(metadata.streams.isNotEmpty()||metadata.year.isBlank())return metadata
 val names=listOf(metadata.title,metadata.original).map(::norm).filter{it.isNotBlank()}.toSet()
 val found=available.filter{it.streams.isNotEmpty()&&it.year==metadata.year&&((it.kind=="Сериал")== (metadata.kind=="Сериал"))&&listOf(it.title,it.original).map(::norm).any{n->n in names}}
 return if(found.isEmpty())metadata else metadata.copy(streams=found.flatMap{it.streams}.distinct().take(24),source=metadata.source+" · "+found.joinToString{it.source}.take(140))
 }
 suspend fun search(c:Context,input:String):SearchBatch=withContext(Dispatchers.Default){
 val spec=Discovery.parse(input)
 val q=spec.text.ifBlank{input}

 val token=token(c);val calls=mutableListOf<Pair<String,suspend ()->List<CinemaEntry>>>()
 if(token.isNotBlank())calls.add("TMDB" to {tmdb(input,token)})
 val translated=if(q.isBlank())q else RebornIndex.find(q).firstOrNull{
    val rank=RebornIndex.rank(it,q)
    rank>=90||rank in 65..80
 }?.original?:q
 val genreCode=genreNames.entries.firstOrNull{it.value.equals(q,true)}?.key
 calls.add("Cinemeta" to {if(genreCode=="Anime")Anima18.fetch(1) else if(genreCode!=null)PublicCinema.browse("movie",genreCode,0) else PublicCinema.catalog(translated)})
 if(q.length>=2&&genreCode==null&&spec.text.isNotBlank()){
    val settings=NexusPrefs.read(c)
    for(provider in settings.enabled.filterNot{it==WebProvider.MEDIA||it.additional})calls.add(provider.label to {
        WebCatalog.search(provider,q).map{it.asEntry()}
    })
 }
 if(q.isNotEmpty())calls.add("Cinemeta TV" to {PublicCinema.catalog(translated,"series")})
 if(q.contains("мосфильм",true))calls.add("Мосфильм" to {PublicCinema.studioSearch(q)})
 calls.add("Red Head Sound" to {PublicCinema.voice(false).filter{matches(it,q)}.take(if(q.isBlank())8 else 20)})
 if(q.isNotBlank())calls.add("RHS TV" to {PublicCinema.voice(true).filter{matches(it,q)}})
 calls.add("TVmaze" to {tvmaze(q)})
 if(q.isNotBlank()){calls.add("Wikidata" to {wikidata(q)});if(token.isBlank()){val translated=RebornIndex.find(q).firstOrNull{RebornIndex.rank(it,q)>=86}?.original?:q;calls.add("Apple" to {apple(translated)})}}
 val libraries=NexusStore.all(c)
 libraries.filter{it.kind in MediaServers.kinds}.forEach{s->calls.add(s.name to {MediaServers.load(s,q)})}
 libraries.filter{it.kind=="catalog"||it.kind=="m3u"}.forEach{s->calls.add(s.name to {if(s.kind=="m3u")NexusStore.playlist(s.url,providerText(s.url),s.name) else custom(s.name to s.url)})}
 libraries.filter{it.kind in Feed191.kinds}.forEach{s->calls.add(s.name to {Feed191.load(s)})}
 val permits=kotlinx.coroutines.sync.Semaphore(12)
 val results=calls.map{(name,call)->async(Dispatchers.IO){try{permits.withPermit{Triple(name,call().map(Russian191::local),false)}}catch(e:CancellationException){throw e}catch(e:Exception){Triple(name,emptyList<CinemaEntry>(),true)}}}.awaitAll()
 val available=Premiere.archive+Direct20.movies+Commons.movies+Library(c).all().filter{it.catalogId.isBlank()}.map{it.entry()}+results.flatMap{it.second}.filter{it.streams.isNotEmpty()}
 val fresh=results.flatMap{it.second}.filter{it.streams.isEmpty()}
 val cached=if(results.any{it.third}||fresh.isEmpty())CatalogVault.read(c,input,token.isNotBlank()) else emptyList()
 val remote=if(q.isBlank())fresh.take(40)+cached.take(6) else fresh+cached
 val local=RebornIndex.find(q)+Anima18.shelf.filter{matches(it,q)}+Premiere.mos.filter{q.isNotBlank()&&matches(it,q)}
 val genreMatch=if(spec.genre!=null||spec.text.isBlank()&&spec.year.isNotBlank())
    (Premiere.archive+curated18+fresh).filter{spec.genre==null||it.genre.contains(spec.text,true)}
    else emptyList()
 val indexed=available.filter{it.year.isNotBlank()&&it.streams.isNotEmpty()}.groupBy{it.year}
 val combined=(genreMatch+remote+local+available.asSequence().filter{it.streams.isNotEmpty()&&matches(it,q)}.take(90).toList())
    .map{connect(it,indexed[it.year].orEmpty())}
 val ordered=if(q.isBlank())combined else combined.sortedWith(compareByDescending<CinemaEntry>{RebornIndex.rank(it,q)}.thenByDescending{it.poster.isNotBlank()})
 val merged=mutableListOf<CinemaEntry>()
 for(e in ordered){
 if(spec.year.isNotBlank()&&e.year!=spec.year)continue
 if(spec.genre!=null&&!e.id.startsWith("tmdb-")&&!e.genre.contains(spec.text,true))continue
 if(merged.size>=90)break
 val names=listOf(e.title,e.original).map(::norm).filter{it.isNotBlank()}.toSet()
 val i=merged.indexOfFirst{other->other.id==e.id||(e.year.isNotBlank()&&other.year==e.year&&((e.kind=="Сериал")== (other.kind=="Сериал"))&&listOf(other.title,other.original).map(::norm).any{it in names})}
 if(i<0)merged.add(Atlas.localized(e))else{
 val old=merged[i];val best=if(e.id.startsWith("tmdb-")&&!old.id.startsWith("tmdb-")||e.poster.isNotBlank()&&old.poster.isBlank())e else old
 val other=if(best===old)e else old
 merged[i]=best.enrich(other).copy(title=if(best.title.any{it in 'А'..'я'})best.title else other.title.takeIf{t->t.any{it in 'А'..'я'}}?:best.title,backdrop=best.backdrop.ifBlank{other.backdrop},streams=(old.streams+e.streams).distinct().take(24))
 }}
 if(fresh.isNotEmpty())withContext(Dispatchers.IO){CatalogVault.save(c,input,token.isNotBlank(),merged.take(40))}
 SearchBatch(merged.take(90),results.filter{it.third}.map{it.first})
 }
 // Media3 cannot infer HLS or DASH from an extensionless HTTPS endpoint.
 // Keep only a short-lived format hint, keyed by digest, never the URL or its credentials.
 private val formats191=object:LinkedHashMap<String,Pair<String,Long>>(64,.75f,true){
    override fun removeEldestEntry(eldest:MutableMap.MutableEntry<String,Pair<String,Long>>?)=size>64
 }
 private fun digest191(address:String)=java.security.MessageDigest.getInstance("SHA-256").digest(address.toByteArray()).hex13()
 internal fun format191(address:String):String?=synchronized(formats191){
    formats191[digest191(address)]?.takeIf{System.nanoTime()-it.second in 0..1800000000000L}?.first
 }
 internal fun checkMedia(address:String,level:Int=0,pinned:String?=null):Boolean {
    val origin=pinned?:Direct20.info(address)?.let{URL(address).host}
    var c=request(address,range=true,host=origin)
    try{
       if(c.responseCode in listOf(400,416)){
           c.disconnect()
           c=request(address,host=origin)
       }
       if(c.responseCode !in 200..299)return false
       val data=c.inputStream.use{input->
           val b=ByteArray(4096)
           var count=0
           while(count<b.size){
               val n=input.read(b,count,b.size-count)
               if(n<=0)break
               count+=n
               if(count>=512&&b[0].toInt() !in listOf(35,60,10,13,32))break
           }
           b.copyOf(count)
       }
       if(!mediaSignature(data,c.contentType.orEmpty()))return false
       val text=String(data,Charsets.UTF_8).removePrefix("\uFEFF").trimStart()
       val mime=when{
           text.startsWith("#EXTM3U")->"application/x-mpegURL"
           text.startsWith("<")->"application/dash+xml"
           else->null
       }
       if(level==0&&text.startsWith("#EXTM3U")&&text.contains("#EXT-X-STREAM-INF")){
           val variants=variants191(c.url,text)
           if(variants.none{url->valid(url)&&runCatching{checkMedia(url,1,origin)}.getOrDefault(false)})return false
       }
       if(origin!=null&&level==1){
           if(!text.startsWith("#EXTM3U")||"#EXTINF" !in text)return false
           val path=text.lineSequence().map{it.trim()}.firstOrNull{it.isNotBlank()&&!it.startsWith("#")}?:return false
           val segment=URL(c.url,path)
           if(segment.host!=origin||!checkMedia(segment.toString(),2,origin))return false
       }
       if(level==2&&mime!=null)return false
       if(level==0)synchronized(formats191){
           val key=digest191(address)
           if(mime!=null)formats191[key]=mime to System.nanoTime() else formats191.remove(key)
       }
       return true
    }finally{c.disconnect()}
 }
 suspend fun orderedStreams(context:Context,entry:CinemaEntry,onReady:(String)->Unit={}):List<String> = supervisorScope{
    val net=Routes20.network(context)
    val urls=Direct20.forMovie(entry).streams.filter(::valid).distinct().take(24)
        .sortedByDescending{Routes20.rank(net,Routes20.host(it))}
    val commons=urls.all{it.startsWith("https://upload.wikimedia.org/")}
    val results=mutableListOf<String>()
    for(group in urls.chunked(if(commons)1 else 5)){
        val found=group.map{url->async(Dispatchers.IO){
           val original=runCatching{checkMedia(MediaServers.authenticated(context,url))}.getOrDefault(false)
           ensureActive()
           val link=if(original)url else runCatching{Direct20.refresh(url)?.takeIf{checkMedia(it)}}.getOrNull()
           ensureActive()
           if(link!=null)withContext(Dispatchers.Main.immediate){onReady(link)}
           else if(Direct20.info(url)!=null)Routes20.event(net,Routes20.host(url),false)
           link
        }}.awaitAll().filterNotNull()
        results+=found
        ensureActive()
        if(commons&&results.size>=2)break
    }
    results.distinct()
 }
}
internal fun variants191(base:URL,master:String):List<String>{
    var expect=false
    val links=linkedSetOf<String>()
    for(raw in master.lineSequence()){
        val line=raw.trim()
        when{
            line.startsWith("#EXT-X-STREAM-INF:")->expect=true
            line.startsWith("#")||line.isBlank()->continue
            expect->{
                expect=false
                val url=runCatching{URL(base,line).toURI()}.getOrNull()?:continue
                if(url.scheme=="https"&&url.userInfo==null&&!url.host.isNullOrBlank()&&url.fragment==null)links+=url.toASCIIString()
                if(links.size==3)break
            }
        }
    }
    return links.toList()
}
internal fun mediaSignature(bytes:ByteArray,mime:String):Boolean {
    if(bytes.size<8)return false
    val txt=String(bytes,Charsets.ISO_8859_1).removePrefix("\u00ef\u00bb\u00bf").trimStart()
    if(listOf("text/html","application/json").any{mime.contains(it,true)})return false
    if(txt.startsWith("#EXTM3U"))return "#EXT-X-STREAM-INF:" in txt||"#EXT-X-TARGETDURATION:" in txt
    if(txt.startsWith("<"))return (txt.startsWith("<?xml")||txt.startsWith("<MPD"))&&Regex("""<MPD[ >\s]""").containsMatchIn(txt)
    val atom=String(bytes,4,4,Charsets.ISO_8859_1)
    if(atom in listOf("ftyp","styp","moov","mdat","free","wide","moof"))return true
    if(bytes.take(4).map{it.toInt() and 255}==listOf(26,69,223,163))return true
    return txt.startsWith("OggS")||txt.startsWith("RIFF")&&"AVI " in txt.take(16)||
        bytes.size>188&&bytes[0].toInt()==71&&bytes[188].toInt()==71
}
