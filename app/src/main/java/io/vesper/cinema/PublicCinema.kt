package io.vesper.cinema

import org.json.JSONObject
import org.json.JSONArray
import java.net.URLEncoder
import java.util.Locale

data class Destination(val name:String,val url:String,val embed:String="")
val CinemaEntry.hasOption get()=streams.isNotEmpty()||places.isNotEmpty()
internal fun cleanTitle(s:String)=s.lowercase(Locale.ROOT).replace('ё','е').filter{it.isLetterOrDigit()}
internal fun sameWork(a:CinemaEntry,b:CinemaEntry):Boolean {
    if(a.id==b.id)return true
    if(a.imdb.isNotBlank()&&b.imdb.isNotBlank())return a.imdb==b.imdb&&(a.kind=="Сериал")== (b.kind=="Сериал")
    if(a.year.isBlank()||a.year!=b.year||(a.kind=="Сериал")!=(b.kind=="Сериал"))return false
    val keys=listOf(a.title,a.original).map(::cleanTitle).filter{it.isNotBlank()}
    return listOf(b.title,b.original).any{cleanTitle(it) in keys}
}
private fun useStory(a:String,b:String)=b.isNotBlank()&&(
    a.isBlank()||b.russian()&&!a.russian()||a.russian()==b.russian()&&a.length<85&&b.length>a.length)
internal fun CinemaEntry.enrich(extra:CinemaEntry)=copy(
    title=if(!title.any{it in 'А'..'я'}&&extra.title.any{it in 'А'..'я'})extra.title else title,
    original=original.ifBlank{extra.original},poster=if((!title.russian()||poster.contains("metahub.space/"))&&extra.title.russian()&&
        extra.poster.startsWith("https://")&&!extra.poster.contains("metahub.space/"))extra.poster else poster.ifBlank{extra.poster},
    backdrop=backdrop.ifBlank{extra.backdrop},rating=rating.ifBlank{extra.rating},
    overview=if(useStory(overview,extra.overview))extra.overview else overview,
    streams=(streams+extra.streams).distinct().take(24),places=(places+extra.places).distinctBy{it.url},
    people=people.ifBlank{extra.people},runtime=runtime.ifBlank{extra.runtime},
    country=country.ifBlank{extra.country},
    genre=(genre.split(',','·','/')+extra.genre.split(',','·','/')).map{it.trim()}
        .filter{it.isNotBlank()&&it!="null"}.distinctBy{it.lowercase()}.joinToString(", "),trailer=trailer.ifBlank{extra.trailer},
    votes=maxOf(votes,extra.votes),popularity=maxOf(popularity,extra.popularity),released=released.ifBlank{extra.released},
    infoUrl=if(useStory(overview,extra.overview))extra.infoUrl else infoUrl,
    imdb=imdb.ifBlank{extra.imdb},page=page.ifBlank{extra.page}
)

internal object PublicCinema {
    private const val MOS="https://www.mosfilm.ru"
    private const val RHS="https://redheadsound.studio"
    private const val CIN="https://v3-cinemeta.strem.io"
    private fun encode(s:String)=URLEncoder.encode(s,"UTF-8").replace("+","%20")
    private fun get(url:String)=CinemaCatalog.json(url)
    private fun String.capture(regex:String)=Regex(regex,RegexOption.DOT_MATCHES_ALL).find(this)?.groupValues?.get(1).orEmpty().trim()
    private fun plain(html:String)=html.replace(Regex("<[^>]+>"),"").replace("&quot;","\"")
        .replace("&#39;","'").replace("&amp;","&").replace("&nbsp;"," ").replace(Regex("\\s+")," ").trim()
    private fun JSONArray?.rows()=(0 until (this?.length()?:0)).mapNotNull{this?.optJSONObject(it)}
    private fun JSONObject.names(key:String):String{
        val a=optJSONArray(key)?:return ""
        return (0 until minOf(a.length(),6)).map{a.optString(it)}.filter{it.isNotBlank()}.joinToString()
    }
    private fun meta(o:JSONObject):CinemaEntry?{
        val id=o.optString("imdb_id")
        if(!id.matches(Regex("tt[0-9]{6,12}")))return null
        val title=o.optString("name")
        val genres=o.names("genre").ifBlank{o.names("genres")}
        val kind=if(o.optString("type")=="series")"Сериал" else if(genres.contains("Animation"))"Мультфильм" else "Фильм"
        val yt=o.optJSONArray("trailers").rows().firstOrNull{it.optString("type")=="Trailer"}?.optString("source").orEmpty()
        return CinemaEntry("cin-"+id,title,title,o.optString("year").ifBlank{o.optString("releaseInfo")}.take(4),kind,
            o.optString("description"),"https://images.metahub.space/poster/medium/$id/img",
            "https://images.metahub.space/background/medium/$id/img",o.optString("imdbRating").takeIf{it.toDoubleOrNull()!=null}.orEmpty(),
            "Cinemeta","https://www.imdb.com/title/$id/",imdb=id,country=o.optString("country"),genre=(if("Animation" in genres && o.optString("country").contains("Japan"))"Аниме, " else "")+ruGenres(genres),
            released=o.optString("released").take(10).takeIf{it.matches(Regex("""\d{4}-\d{2}-\d{2}"""))}.orEmpty(),
            votes=o.optString("imdbVotes").filter{it.isDigit()}.toIntOrNull()?:o.optInt("vote_count",0),
            popularity=o.optDouble("popularity",0.0).takeIf{it.isFinite()}?:0.0,
            runtime=o.optString("runtime").replace(" min"," мин"),
            people=listOf(o.names("director"),o.names("cast")).filter{it.isNotBlank()}.joinToString("  ·  "),
            trailer=if(yt.matches(Regex("[a-zA-Z0-9_-]{11}")))"https://www.youtube.com/watch?v=$yt" else "")
    }
    fun catalog(q:String,type:String="movie"):List<CinemaEntry>{
        val path=if(q.isBlank())"" else "/search="+encode(q)
        val rows=JSONObject(get("$CIN/catalog/$type/top$path.json")).getJSONArray("metas").rows()
        return rows.mapNotNull(::meta).map(Atlas::localized).take(if(q.isBlank())18 else 15)
    }
    fun browse(type:String,genre:String,skip:Int):List<CinemaEntry>{
        require(type=="movie"||type=="series")
        require(genre.isBlank()||genre in genreNames)
        require(skip in 0..10000)
        val params=listOfNotNull(genre.takeIf{it.isNotBlank()}?.let{"genre="+encode(it)},skip.takeIf{it>0}?.let{"skip="+it}).joinToString("&")
        val path=if(params.isEmpty())"" else "/"+params
        return JSONObject(get("$CIN/catalog/$type/top$path.json")).getJSONArray("metas")
            .rows().mapNotNull(::meta).map(Atlas::localized)
    }
    fun studioList()=parseStudio(get("$MOS/cinema/films/"))
    fun profile(e:CinemaEntry):CinemaEntry?{
        if(!e.imdb.matches(Regex("tt[0-9]{6,12}")))return null
        val type=if(e.kind=="Сериал")"series" else "movie"
        val data=meta(JSONObject(get("$CIN/meta/$type/"+e.imdb+".json")).getJSONObject("meta"))
        return data?.takeIf{it.imdb==e.imdb}?.let(Atlas::localized)
    }
    fun studioSearch(q:String)=parseStudio(get("$MOS/search/?search="+encode(q)))
    fun parseStudio(html:String)=html.split("href=\"/cinema/films/").drop(1).take(30).mapNotNull{block->
        val slug=block.substringBefore("/\"")
        val item=block.substringBefore("</a>")
        val name=plain(item.capture("""card-shiny__title[^>]*>(.*?)</div>"""))
        val year=item.capture("""card-shiny__bottom[^>]*><span>(\d{4})</span>""")
        if(name.isBlank()||year.isBlank()||!slug.matches(Regex("[a-z0-9_-]+")))return@mapNotNull null
        val poster=item.capture("""data-src="(/upload/[^"]+)"""")
        CinemaEntry("mos-$slug",name,year=year,genre=plain(item.capture("""card-shiny__bottom[^>]*><span>\d{4}</span><span>(.*?)</span>""")).replaceFirstChar{it.uppercase()},source="Мосфильм",poster=if(poster.isBlank())"" else MOS+poster,page="$MOS/cinema/films/$slug/")
    }
    fun studio(e:CinemaEntry):CinemaEntry?{
        val match=if(e.page.startsWith("$MOS/cinema/films/"))e else
            Premiere.mos.firstOrNull{sameWork(it,e)}?:studioSearch(e.title).firstOrNull{sameWork(it,e)}?:return null
        return parseMovie(match,get(match.page))
    }
    fun parseMovie(e:CinemaEntry,html:String):CinemaEntry?{
        val title=plain(html.capture("<h1[^>]*>(.*?)</h1>"))
        val year=html.capture("""Дата выхода:</span>\s*<span[^>]*>(\d{4})""")
        if(cleanTitle(title)!=cleanTitle(e.title)||year!=e.year)return null
        val movie=html.substringAfter("id=\"modal-movie-","").substringBefore("class=\"films-slider").substringBefore("id=\"modal-trailer-")
        val links=mutableListOf<Destination>()
        if(movie.isNotEmpty()){
            links.add(Destination("Мосфильм",e.page))
            val block=movie.replace(Regex("""<[^<>]*data-filter-name="thyphlo"[^<>]*>"""),"")
            Regex("""data-tab-src="([^"]+)"""").findAll(block).forEach{
                val src=it.groupValues[1].replace("&amp;","&")
                val rt=src.capture("""^https://rutube\.ru/play/embed/([0-9a-f]{32})/?$""")
                val vk=Regex("""https://vk\.com/video_ext\.php\?oid=(-?\d+)&id=(\d+)""").matchEntire(src)
                val yt=src.capture("""^https://www\.youtube\.com/embed/([\w-]{11})$""")
                when{
                    rt.isNotBlank()->links.add(Destination("RUTUBE","https://rutube.ru/video/$rt/",src))
                    vk!=null->links.add(Destination("VK Видео","https://vk.com/video"+vk.groupValues[1]+"_"+vk.groupValues[2],src))
                    yt.isNotBlank()->links.add(Destination("YouTube","https://www.youtube.com/watch?v=$yt",src))
                }
            }
        }
        val trailer=html.substringAfter("id=\"modal-trailer-","").substringBefore("id=\"modal-movie-")
            .capture("""data-src="https://www\.youtube\.com/embed/([\w-]{11})"""")
        fun field(label:String)=plain(html.capture(label+""":</span>\s*<span[^>]*>(.*?)</div>""")).take(210)
        val image=html.capture("""lead-movie__bg-media"><img[^>]*data-src="(/upload/[^"]+)"""")
        val distinct=links.distinctBy{it.url}
        val numbered=distinct.mapIndexed{i,site->
            if(distinct.count{it.name==site.name}>1)site.copy(name=site.name+" · "+(distinct.take(i).count{it.name==site.name}+1))
            else site
        }
        return e.copy(places=numbered,runtime=field("Длительность"),genre=field("Жанры"),
            people=listOf(field("Режиссёры"),field("Актеры")).filter{it.isNotBlank()}.joinToString(" · "),
            overview=plain(html.capture("""lead-movie__descriptions[^>]*>(.*?)</div>""")).take(1400),
            backdrop=if(image.isBlank())e.backdrop else MOS+image,
            trailer=if(trailer.isBlank())"" else "https://www.youtube.com/watch?v=$trailer")
    }
    private val cache=mutableMapOf<String,Pair<Long,List<CinemaEntry>>>()
    fun voice(series:Boolean):List<CinemaEntry>{
        val path=if(series)"besplatnye-serialy" else "besplatnye-filmy"
        val now=System.currentTimeMillis()
        synchronized(cache){cache[path]?.let{if(now-it.first in 0..1800000)return it.second}}
        val type=if(series)"series" else "movie"
        val found=mutableListOf<CinemaEntry>()
        for(page in 0..2){
            val obj=runCatching{JSONObject(CinemaCatalog.publicPage(
                "$RHS/_mobile/api/videos/types/$type?page=$page&limit=20","redheadsound.studio"
            ))}.getOrNull()?:break
            found+=parseVoiceCatalog(obj,series)
            if(!obj.optBoolean("has_more"))break
        }
        // Some deployments still serve the original HTML catalogue.
        if(found.isEmpty())found+=parseVoice(CinemaCatalog.publicPage("$RHS/$path","redheadsound.studio"),series)
        val rows=found.distinctBy{it.id}
        if(rows.isNotEmpty())synchronized(cache){cache[path]=now to rows}
        return rows
    }
    internal fun parseVoiceCatalog(obj:JSONObject,series:Boolean):List<CinemaEntry>{
        val type=if(series)"series" else "movie"
        return obj.optJSONArray("items").rows().take(20).mapNotNull{row->
            val slug=row.optString("slug").trim()
            val title=row.optString("title").trim().take(180)
            val year=row.optString("year")
            if(row.optString("type")!=type || title.isBlank() || title=="null" ||
                !year.matches(Regex("""(?:19|20)\d{2}""")) || slug=="null" ||
                !slug.matches(Regex("[a-zA-Z0-9_-]{1,120}")))return@mapNotNull null
            val page="$RHS/video/$slug"
            val poster=row.optString("poster").takeIf{
                it.matches(Regex("""/_covers/[a-zA-Z0-9_-]{1,128}\.(?:webp|jpg|png)"""))
            }?.let{RHS+it}.orEmpty()
            val genre=row.optJSONArray("genres")?.let{a->
                (0 until minOf(8,a.length())).map{a.optString(it).trim()}.filter{it.isNotBlank()}.joinToString(", ")
            }.orEmpty()
            val label=if(row.optBoolean("is_for_subscribers"))"Red Head Sound · подписка" else "Red Head Sound"
            CinemaEntry("rhs-$slug",title,year=year,kind=if(series)"Сериал" else "Фильм",poster=poster,
                genre=genre,source="Red Head Sound",page=page,places=listOf(Destination(label,page)))
        }.distinctBy{it.id}
    }
    fun parseVoice(html:String,series:Boolean)=html.split("class=\"move-item\"").drop(1).take(60).mapNotNull{row->
        val slug=row.capture("""href="https://redheadsound\.studio/video/([a-zA-Z0-9_-]+)"""")
        val title=plain(row.capture("""<img[^>]+alt="([^"]+)""""))
        val year=row.capture("""class="year[^>]+>\s*(\d{4})""")
        val poster=row.capture("""src="(https://redheadsound\.studio/storage/[^"]+)"""")
        if(slug.isBlank()||title.isBlank()||year.isBlank())return@mapNotNull null
        val page="$RHS/video/$slug"
        CinemaEntry("rhs-$slug",title,year=year,kind=if(series)"Сериал" else "Фильм",poster=poster,
            source="Red Head Sound",page=page,places=listOf(Destination("Red Head Sound",page)))
    }
    private val idPattern=Regex("[a-zA-Z0-9._-]{2,100}")
    private fun license(s:String)=Regex("""https?://creativecommons\.org/(publicdomain/(mark|zero)/1\.0|licenses/(publicdomain|by(-nc)?(-nd|-sa)?/[1-4]\.0))/?""").matches(s)
    fun archive(e:CinemaEntry):CinemaEntry?{
        if(e.kind=="Сериал"||!e.year.matches(Regex("""\d{4}""")))return null
        val title=e.original.ifBlank{e.title}.replace(Regex("""[^\p{L}\p{N} ]""")," ").trim()
        if(title.length<2)return null
        // A curated item has a stable archive identifier. Search order changes
        // and longer cuts of the same film need not match its running time.
        val known=Premiere.archive.firstOrNull{sameWork(e,it)}?.id?.removePrefix("ia-")
            ?.takeIf{idPattern.matches(it)}
        fun resolve(id:String)=runCatching{
            parseArchive(e,id,JSONObject(CinemaCatalog.publicPage("https://archive.org/metadata/$id","archive.org")))
        }.getOrNull()
        if(known!=null)resolve(known)?.let{return it}
        val q=encode("mediatype:movies AND title:\"$title\" AND year:"+e.year)
        val docs=JSONObject(get("https://archive.org/advancedsearch.php?q=$q&fl%5B%5D=identifier,title,year,licenseurl&rows=10&output=json"))
            .getJSONObject("response").optJSONArray("docs").rows()
        for(id in docs.filter{license(it.optString("licenseurl"))}.map{it.optString("identifier")}
            .filter{it!=known&&idPattern.matches(it)}.distinct().take(2)){
            resolve(id)?.let{return it}
        }
        return null
    }
    fun parseArchive(e:CinemaEntry,id:String,obj:JSONObject):CinemaEntry?{
        val m=obj.optJSONObject("metadata")?:return null
        val name=m.optString("title").replace(Regex("""\s+\(?\d{4}\)?$"""),"").trim()
        if(!idPattern.matches(id)||m.optString("identifier")!=id||m.optString("mediatype")!="movies"||
            m.optBoolean("access-restricted-item")||obj.optBoolean("is_dark")||!license(m.optString("licenseurl"))||
            e.year!=m.optString("year").ifBlank{m.optString("date").take(4)}.ifBlank{m.optString("title").capture("""\s+\(?(\d{4})\)?$""")}||name.isBlank()||
            cleanTitle(name) !in listOf(cleanTitle(e.title),cleanTitle(e.original)))return null
        val duration=e.runtime.substringBefore(" ").toIntOrNull()?.times(60)?:0
        val candidates=obj.optJSONArray("files").rows().filter{file->
            val n=file.optString("name")
            val sec=file.optDouble("length",0.0)
            n.endsWith(".mp4",true)&&!n.contains('/')&&!file.optBoolean("private")&&
            !Regex("trailer|review|sample|preview|teaser|обзор|трейлер",RegexOption.IGNORE_CASE).containsMatchIn(n)&&
            (if(duration>0)sec in (duration*.90)..(duration*1.1) else sec in 3600.0..14400.0)
        }.sortedByDescending{it.optLong("size")}
        if(candidates.isEmpty())return null
        val page="https://archive.org/details/$id"
        return e.copy(streams=candidates.take(2).map{"https://archive.org/download/$id/"+encode(it.getString("name"))},
            places=listOf(Destination("Internet Archive",page)),source="Internet Archive",page=page)
    }

}
