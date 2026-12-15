package io.vesper.cinema
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.util.Locale
import kotlinx.coroutines.*

data class CinemaEntry(val id:String,val title:String,val original:String="",val year:String="",val kind:String="Фильм",val overview:String="",val poster:String="",val backdrop:String="",val rating:String="",val source:String="",val page:String="",val streams:List<String> = emptyList())
data class SearchBatch(val entries:List<CinemaEntry>,val failures:List<String> = emptyList())
object CinemaCatalog {
 private const val base="https://storage.googleapis.com/gtv-videos-bucket/sample/"
 private const val attribution="Blender Foundation · открытый фильм"
 val openFilms=listOf(
 CinemaEntry("open-bbb","Большой Бак Банни","Big Buck Bunny","2008","Мультфильм","Открытый анимационный короткометражный фильм Blender Foundation.",poster=base+"images/BigBuckBunny.jpg",source=attribution,page="https://peach.blender.org/",streams=listOf("https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",base+"BigBuckBunny.mp4","https://download.blender.org/demo/movies/BBB/bbb_sunflower_1080p_30fps_normal.mp4")),
 CinemaEntry("open-sintel","Синтел","Sintel","2010","Мультфильм","История девушки, отправившейся на поиски дракона.",poster=base+"images/Sintel.jpg",source=attribution,page="https://durian.blender.org/",streams=listOf(base+"Sintel.mp4")),
 CinemaEntry("open-tears","Слёзы стали","Tears of Steel","2012","Фильм","Научно-фантастический короткометражный фильм.",poster=base+"images/TearsOfSteel.jpg",source=attribution,page="https://mango.blender.org/",streams=listOf(base+"TearsOfSteel.mp4","https://download.blender.org/demo/movies/ToS/tears_of_steel_720p.mov")),
 CinemaEntry("open-elephants","Мечты слонов","Elephants Dream","2006","Мультфильм","Первый открытый анимационный фильм Blender Foundation.",poster=base+"images/ElephantsDream.jpg",source=attribution,page="https://orange.blender.org/",streams=listOf(base+"ElephantsDream.mp4")))
 fun token(c:Context)=c.getSharedPreferences("nocturne_settings",Context.MODE_PRIVATE).getString("tmdb","").orEmpty()
 fun setToken(c:Context,t:String){c.getSharedPreferences("nocturne_settings",Context.MODE_PRIVATE).edit().putString("tmdb",t.trim()).apply()}
 private fun enc(s:String)=URLEncoder.encode(s,"UTF-8")
 private fun clean(s:String)=s.replace(Regex("<[^>]+>")," ").replace("&amp;","&").replace(Regex("\\s+")," ").trim()
 private fun norm(s:String)=s.lowercase(Locale.ROOT).replace('ё','е').replace(Regex("[^\\p{L}\\p{N}]"),"")
 private fun JSONObject.str(k:String)=optString(k).let{if(it=="null")"" else it}
 private fun date(s:String)=s.take(4)
 private fun valid(s:String)=Obsidian.classify(s)==1
 private fun request(url:String,token:String="",range:Boolean=false):HttpURLConnection {
  require(valid(url)){"HTTPS required"}
  var current=url
  repeat(5){
   val c=(URL(current).openConnection() as HttpURLConnection).apply{instanceFollowRedirects=false;connectTimeout=6500;readTimeout=8000;setRequestProperty("User-Agent","VESPER/0.4 (https://github.com/TXD0666/Vesper)");setRequestProperty("Accept-Encoding","identity");if(range)setRequestProperty("Range","bytes=0-0");if(token.isNotBlank()&&URL(current).host=="api.themoviedb.org")setRequestProperty("Authorization","Bearer "+token)}
   try{val code=c.responseCode
    if(code in 300..399&&code!=304){val next=c.getHeaderField("Location")?:error("Redirect without location");current=URL(URL(current),next).toString();c.disconnect();require(valid(current)){"HTTPS redirect required"}}
    else return c
   }catch(e:Exception){c.disconnect();throw e}
  }
  error("Redirect limit")
 }
 private fun json(url:String,token:String=""):String{
 val c=request(url,token)
 try{require(c.responseCode in 200..299){"HTTP "+c.responseCode};val out=java.io.ByteArrayOutputStream();c.inputStream.use{input->val b=ByteArray(8192);while(true){val n=input.read(b);if(n<0)break;require(out.size()+n<4_000_000){"Response too large"};out.write(b,0,n)}};return out.toString("UTF-8")}finally{c.disconnect()}
 }
 private fun tmdbEntry(o:JSONObject):CinemaEntry? {
 val type=o.str("media_type").ifBlank{if(o.has("title"))"movie" else "tv"};if(type!="movie"&&type!="tv")return null
 val id=o.optInt("id");if(id<=0||o.optBoolean("adult"))return null
 val title=o.str(if(type=="movie")"title" else "name");if(title.isBlank())return null
 val orig=o.str(if(type=="movie")"original_title" else "original_name")
 val poster=o.str("poster_path");val back=o.str("backdrop_path")
 return CinemaEntry("tmdb-"+type+"-"+id,title,orig,date(o.str(if(type=="movie")"release_date" else "first_air_date")),if(type=="movie")"Фильм" else "Сериал",o.str("overview"),if(poster.startsWith("/"))"https://image.tmdb.org/t/p/w500"+poster else "",if(back.startsWith("/"))"https://image.tmdb.org/t/p/w780"+back else "",o.optDouble("vote_average",0.0).takeIf{it>0}?.let{String.format(Locale.US,"%.1f",it)}?:"","TMDB · метаданные","https://www.themoviedb.org/"+type+"/"+id)
 }
 private fun tmdb(q:String,t:String):List<CinemaEntry>{
 val url=if(q.isBlank())"https://api.themoviedb.org/3/trending/all/week?language=ru-RU" else "https://api.themoviedb.org/3/search/multi?language=ru-RU&include_adult=false&query="+enc(q)
 val a=JSONObject(json(url,t)).getJSONArray("results");return (0 until minOf(a.length(),40)).mapNotNull{a.optJSONObject(it)?.let(::tmdbEntry)}
 }
 private fun tvmaze(q:String):List<CinemaEntry>{
 val a=JSONArray(json(if(q.isBlank())"https://api.tvmaze.com/shows?page=0" else "https://api.tvmaze.com/search/shows?q="+enc(q)))
 return (0 until minOf(a.length(),20)).mapNotNull{i->val row=a.optJSONObject(i)?:return@mapNotNull null;val o=if(q.isBlank())row else row.optJSONObject("show")?:return@mapNotNull null;val title=o.str("name");if(title.isBlank())return@mapNotNull null
 CinemaEntry("tvmaze-"+o.optInt("id"),title,title,date(o.str("premiered")),"Сериал",clean(o.str("summary")),o.optJSONObject("image")?.str("medium").orEmpty(),rating=o.optJSONObject("rating")?.str("average").orEmpty(),source="TVmaze · CC BY-SA",page=o.str("url"))}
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
 private fun custom(s:Pair<String,String>):List<CinemaEntry>{
 val raw=json(s.second).trim();val a=if(raw.startsWith("["))JSONArray(raw)else JSONObject(raw).getJSONArray("videos")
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
 return if(found.isEmpty())metadata else metadata.copy(streams=found.flatMap{it.streams}.distinct().take(5),source=metadata.source+" · "+found.joinToString{it.source}.take(140))
 }
 suspend fun search(c:Context,q:String):SearchBatch=supervisorScope{
 val token=token(c);val calls=mutableListOf<Pair<String,suspend ()->List<CinemaEntry>>>()
 if(token.isNotBlank())calls.add("TMDB" to {tmdb(q,token)})
 calls.add("TVmaze" to {tvmaze(q)})
 if(q.isNotBlank()){calls.add("Wikidata" to {wikidata(q)});if(token.isBlank()){val translated=RebornIndex.find(q).firstOrNull{RebornIndex.rank(it,q)>=86}?.original?:q;calls.add("Apple" to {apple(translated)})}}
 NexusStore.all(c).filter{it.kind=="catalog"||it.kind=="m3u"}.take(8).forEach{s->calls.add(s.name to {if(s.kind=="m3u")NexusStore.playlist(s.url,json(s.url),s.name) else custom(s.name to s.url)})}
 val results=calls.map{(name,call)->async(Dispatchers.IO){try{Triple(name,call(),false)}catch(e:CancellationException){throw e}catch(e:Exception){Triple(name,emptyList<CinemaEntry>(),true)}}}.awaitAll()
 val available=openFilms+results.flatMap{it.second}.filter{it.streams.isNotEmpty()}
 val fresh=results.flatMap{it.second}.filter{it.streams.isEmpty()||matches(it,q)}
 val cached=if(results.any{it.third}||fresh.isEmpty())CatalogVault.read(c,q,token.isNotBlank()) else emptyList()
 val remote=fresh+cached
 val local=RebornIndex.find(q)
 val combined=(remote+local+openFilms.filter{matches(it,q)}).map{connect(it,available)}
 val ordered=if(q.isBlank())combined else combined.sortedWith(compareByDescending<CinemaEntry>{RebornIndex.rank(it,q)}.thenByDescending{it.poster.isNotBlank()})
 val merged=mutableListOf<CinemaEntry>()
 for(e in ordered){
 val names=listOf(e.title,e.original).map(::norm).filter{it.isNotBlank()}.toSet()
 val i=merged.indexOfFirst{other->other.id==e.id||(e.year.isNotBlank()&&other.year==e.year&&((e.kind=="Сериал")== (other.kind=="Сериал"))&&listOf(other.title,other.original).map(::norm).any{it in names})}
 if(i<0)merged.add(e)else{
 val old=merged[i];val best=if(e.id.startsWith("tmdb-")&&!old.id.startsWith("tmdb-")||e.poster.isNotBlank()&&old.poster.isBlank())e else old
 val other=if(best===old)e else old
 merged[i]=best.copy(title=if(best.title.any{it in 'А'..'я'})best.title else other.title.takeIf{t->t.any{it in 'А'..'я'}}?:best.title,poster=best.poster.ifBlank{other.poster},backdrop=best.backdrop.ifBlank{other.backdrop},overview=best.overview.ifBlank{other.overview},streams=(old.streams+e.streams).distinct().take(5))
 }}
 if(fresh.isNotEmpty())withContext(Dispatchers.IO){CatalogVault.save(c,q,token.isNotBlank(),merged.take(40))}
 SearchBatch(merged.take(90),results.filter{it.third}.map{it.first})
 }
 suspend fun orderedStreams(entry:CinemaEntry):List<String> = supervisorScope{
 val urls=entry.streams.filter(::valid).distinct().take(5)
 val checked=urls.map{url->async(Dispatchers.IO){val good=runCatching{val c=request(url,range=true);try{c.responseCode in 200..299 && !c.contentType.orEmpty().contains("text/html",true)}finally{c.disconnect()}}.getOrDefault(false);url to good}}.awaitAll()
 checked.sortedByDescending{it.second}.map{it.first}
 }
}
