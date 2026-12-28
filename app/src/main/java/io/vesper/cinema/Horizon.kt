package io.vesper.cinema
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlinx.coroutines.*

internal enum class Chart(val key:String,val path:String,val limit:Int,val label:String){
    IMDB("moviesimdb","movies/imdb",250,"IMDb 250"),
    MOVIES("movies","movies",1000,"Фильмы"),
    TV("series","series",300,"Сериалы");
    val credit get()=if(this==IMDB)"IMDb по данным Киноафиши" else "Киноафиша"
    val url get()="https://www.kinoafisha.info/rating/$path/"
}
internal data class ChartRow(val number:Int,val movie:CinemaEntry)
internal data class ChartBook(val lists:Map<Chart,List<ChartRow>>,val stamps:Map<Chart,Long> = emptyMap()){
    val catalog by lazy{mergeCatalog(lists.values.flatten().map{it.movie})}
}
internal object Charts{
    @Volatile private var lookup=emptyMap<String,CinemaEntry>()
    fun bilingual(e:CinemaEntry):CinemaEntry{
        val hit=lookup[e.drawKey]
        return Russian191.local(if(hit==null)e else e.enrich(hit))
    }
    private fun loadNames(ctx:Context){
        val names=JSONArray(ctx.assets.open("names.json").bufferedReader().use{it.readText()})
        lookup=buildMap{
            for(i in 0 until names.length()){
                val a=names.getJSONArray(i)
                val id=a.getString(4)
                val length=a.getInt(5)
                val e=CinemaEntry("alias-$i",a.getString(0),a.getString(1),a.getString(2),if(a.getBoolean(3))"Сериал" else "Фильм",
                    imdb=id,runtime=if(length>0)"$length мин" else "",
                    backdrop=if(id.isEmpty())"" else "https://images.metahub.space/background/medium/$id/img")
                put(e.drawKey,e)
                put(e.copy(title=e.original).drawKey,e)
            }
        }
    }
    fun decode(c:Chart,a:JSONArray):List<ChartRow> =(0 until a.length()).mapNotNull{index->
        val r=a.getJSONArray(index)
        val code=r.getString(0)
        val name=r.getString(1)
        val year=r.getString(2)
        val score=r.getString(3)
        val genres=r.getString(4).split(',').joinToString{canonicalGenre(it)}
        val img=r.getString(5)
        val number=r.getString(6).toIntOrNull()?:return@mapNotNull null
        if(number !in 1..c.limit||year.length!=4||year.toIntOrNull()==null||name.isBlank()||
            !code.matches(Regex("[a-zA-Z0-9_-]+"))||(score.toDoubleOrNull()?:0.0) !in .1..10.0)return@mapNotNull null
        val tv=c==Chart.TV
        val group=if(tv)"series" else "movies"
        val poster=if(img.startsWith("k/")&&!img.contains(".."))"https://static.kinoafisha.info/$img" else ""
        val page=if(code.startsWith("rank-"))c.url else "https://www.kinoafisha.info/$group/$code/"
        ChartRow(number,CinemaEntry("ka-$group-$code",name,year=year,
            kind=if(tv)"Сериал" else if(genres.contains("Мультфильм"))"Мультфильм" else "Фильм",
            poster=poster,rating=score,genre=genres,source=c.credit,page=page))
    }.distinctBy{it.movie.id}.sortedBy{it.number}
    fun parsePage(html:String):List<JSONArray>{
        val chunks=html.split("movieList_item movieItem ").drop(1).take(250)
        return chunks.mapNotNull{block->
            val s=block.take(4200)
            fun field(re:String)=Regex(re).find(s)?.groupValues?.get(1)?.trim()?.replace("&amp;","&")?.replace("&quot;","\"").orEmpty()
            val name=field("""movieItem_title"[^>]*>([^<]+)<""")
            val year=field("""movieItem_year">[^0-9]*(\d{4})""")
            val score=field("""(?:movieItem_itemRating[^>]*|data-Rating-numRating)>([\d.]+)<""")
            val rank=field("""movieItem_position[^>]*>(\d+)<""")
            val code=field("""movieItem_title" href="https://www.kinoafisha.info/[^/]+/([A-Za-z0-9_-]+)/""").ifBlank{"rank-$rank"}
            if(name.isEmpty()||rank.isEmpty()||score.isEmpty()||year.isEmpty())return@mapNotNull null
            JSONArray(listOf(code,name,year,score,field("""movieItem_genres">([^<]+)<"""),
                field("""src="https://static.kinoafisha.info/([^"]+)""""),rank))
        }
    }
    private fun file(ctx:Context,c:Chart)=File(ctx.filesDir,"chart12-"+c.key)
    private fun valid(c:Chart,rows:List<ChartRow>)=rows.size==c.limit&&rows.withIndex().all{it.index+1==it.value.number}
    private var warm23:java.lang.ref.SoftReference<ChartBook>?=null
    private var signature23=""
    @Synchronized fun load(ctx:Context):ChartBook{
        val signature=ctx.filesDir.path+Chart.entries.joinToString{file(ctx,it).lastModified().toString()}
        if(signature==signature23)warm23?.get()?.let{return it}
        loadNames(ctx)
        Russian191.load(ctx)
        val bundled=JSONObject(ctx.assets.open("charts.json").bufferedReader().use{it.readText()})
        val stamps=mutableMapOf<Chart,Long>()
        val lists=Chart.entries.associateWith{c->
            val f=file(ctx,c)
            val disk=if(f.isFile)runCatching{decode(c,JSONArray(f.readText())).takeIf{valid(c,it)}}.getOrNull()else null
            if(disk!=null){stamps[c]=f.lastModified();disk}else decode(c,bundled.getJSONArray(c.key))
        }
        return ChartBook(lists,stamps).also{signature23=signature;warm23=java.lang.ref.SoftReference(it)}
    }
    suspend fun refresh(ctx:Context,c:Chart,book:ChartBook):ChartBook=withContext(Dispatchers.IO){
        val a=JSONArray()
        val pages=if(c==Chart.IMDB)1 else c.limit/100
        for(i in 1..pages){
            ensureActive()
            val url=c.url+if(i==1)"" else "page-$i/"
            parsePage(CinemaCatalog.publicPage(url,"www.kinoafisha.info")).forEach{a.put(it)}
        }
        val rows=decode(c,a)
        require(valid(c,rows))
        val f=file(ctx,c)
        val temp=File.createTempFile("chart",null,ctx.filesDir)
        try{
            temp.writeText(a.toString())
            ensureActive()
            check(temp.renameTo(f))
        }finally{temp.delete()}
        ChartBook(book.lists+(c to rows),book.stamps+(c to f.lastModified()))
    }
}

// One identity across providers, even when enrichment changes an item's local id.
internal val CinemaEntry.drawKey get()=cleanTitle(title)+"|"+year+"|"+(kind=="Сериал")
internal fun homeCandidates(all:List<CinemaEntry>):List<CinemaEntry>{
    val illustrated=all.filter{it.poster.isNotBlank()||it.backdrop.isNotBlank()}
    return illustrated.filterNot{it.lengthMin in 1..39}.ifEmpty{illustrated}.ifEmpty{all}
}
internal fun drawNext(candidates:List<CinemaEntry>,seen:List<String>,skip:String):CinemaEntry?{
    val pool=candidates.distinctBy{it.drawKey}
    val rest=pool.filterNot{it.drawKey==skip}.ifEmpty{pool}
    val positions=seen.withIndex().associate{it.value to it.index}
    val unused=rest.filter{it.drawKey !in positions}
    if(unused.isNotEmpty())return unused.random()
    // Start the next cycle from a random member of the oldest part of the collection.
    return rest.sortedByDescending{positions[it.drawKey]?:-1}.take(maxOf(1,rest.size/3)).randomOrNull()
}
internal class InfinityDeck(context:Context){
    private val p=context.getSharedPreferences("rolls",0)
    private val recent=p.getString("horizon","").orEmpty().lines().filter{it.isNotBlank()}.toMutableList()
    fun choose(pool:List<CinemaEntry>,skip:String="",ordered:Boolean=false):CinemaEntry?{
        if(pool.isEmpty())return null
        val used=recent.toHashSet()
        val last=skip.ifBlank{recent.firstOrNull().orEmpty()}
        val remaining=pool.filterNot{it.drawKey==last}
        if(remaining.isNotEmpty()&&remaining.all{it.drawKey in used}){
            val finished=pool.mapTo(hashSetOf()){it.drawKey}
            recent.removeAll(finished)
        }
        val shown=recent.toHashSet()
        val preferred=if(ordered)remaining.firstOrNull{it.drawKey !in shown} else null
        val result=preferred?:drawNext(pool,recent,last)?:return null
        val key=result.drawKey
        recent.remove(key);recent.add(0,key)
        if(recent.size>4096)recent.removeAt(recent.lastIndex)
        p.edit().putString("horizon",recent.joinToString("\n")).apply()
        return result
    }
    fun clear(){recent.clear();p.edit().remove("horizon").apply()}
}
