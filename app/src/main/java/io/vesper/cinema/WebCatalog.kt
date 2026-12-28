package io.vesper.cinema
import java.net.URI
import java.net.URLEncoder
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.withPermit

internal enum class WebProvider(val label:String,val domain:String,val key:String,val selector:String,val additional:Boolean=false){
    PRO("HDRezka.pro","go.hdrezka.pro","pro",".pmovie__player"),
    LORD("LordFilm","lordfilm.org","lord","#page__player"),
    LA("KinoGo LA","kinogo.la","la","#preroll"),
    MEDIA("KinoGo Media","kinogo.media","media",".fplayer"),
    KRAD("КиноКрад","kinokrad.cc","krad",".boxfilm",true),
    GID("ГидОнлайн","gidonline.eu","gid",".player-drop",true),
    LU("KinoGo LU","kinogo.lu","lu",".pmovie__player",true),
    SE("KinoGo SE","kinogo.se","se",".video-container",true),
    ONLINE("KinoGo Online","kinogo.online","online",".js-player-container",true),
    ORG("KinoGo ORG","kinogo.org","org",".js-player-container",true);
    val eclipse get()=this==LORD||this==LA||this==SE
    val base get()="https://"+domain
    private val itemPattern by lazy{
        val folder=if(this==ONLINE)"(?:(?:filmy|serialy|multfilmy|anime|multserialy)/)?" else ""
        Regex(Regex.escape(base)+"/"+folder+"""[0-9]{1,10}-[a-zA-Z0-9_-]{1,215}\.html""")
    }
    fun pageAllowed(url:String)=url.startsWith(base+"/")&&itemPattern.matches(url)
    fun searchUrl(term:String)=if(this==LA)base+"/search/"+URLEncoder.encode(term.trim(),"UTF-8").replace("+","%20")+"/" else base+"/index.php?do=search&subaction=search&story="+URLEncoder.encode(term.trim(),"UTF-8").replace("+","%20")
}
internal data class WebHit(val provider:WebProvider,val name:String,val year:String,val series:Boolean,
                           val page:String,val poster:String="",val plot:String=""){
    fun asEntry()=CinemaEntry("web-"+provider.key+"-"+page.substringAfterLast('/').substringBefore('-'),name,
        year=year,kind=if(series)"Сериал" else "Фильм",source=provider.label,overview=plot,poster=poster,page=page)
}
internal data class WebOption(val hit:WebHit,val voices:List<String>,val playerCount:Int,
                             val original:String="",val runtime:Int=0,val plot:String="",val kp:String="",val imdbScore:String=""){
    fun labeled(voice:String):Boolean{
        if(voice=="Авто")return false
        return voices.any{tag->
            val t=cleanTitle(tag)
            when(voice){
                "Дубляж"->"дублир" in t||"дубляж" in t||"дубл" in t
                "Оригинал"->"original" in t||"оригинал" in t
                "Red Head Sound"->"redheadsound" in t||t=="rhs"
                else->t.startsWith(cleanTitle(voice))&&"укр" !in t
            }
        }
    }
}
internal data class CheckResult(val provider:WebProvider,val status:String,val option:WebOption?=null,
                              val elapsed:Long=0,val timestamp:Long=System.currentTimeMillis())
internal val voiceLabels=listOf("Авто","Red Head Sound","HDRezka Studio","Дубляж","Оригинал","LostFilm","JASKIER","Кубик в кубе","TVShows")
internal fun orderWeb(choices:List<WebOption>,voice:String,preferred:String)=choices.distinctBy{it.hit.page}
    .sortedWith(compareByDescending<WebOption>{it.playerCount>0}
        .thenByDescending{it.hit.provider.key==preferred}.thenByDescending{Playback15.score(it.hit.provider)}.thenBy{Pulse.cost(it.hit.provider)/1200}.thenByDescending{it.hit.provider.eclipse}.thenByDescending{it.labeled(voice)}.thenByDescending{it.voices.isNotEmpty()})

internal object WebCatalog {
    // A watch action can win the race with a slower site. Keep later matches available
    // to the running player, without forwarding a query or a page to another service.
    private val reserves=object:LinkedHashMap<List<String>,MutableMap<WebProvider,CheckResult>>(12,.75f,true){
        override fun removeEldestEntry(eldest:MutableMap.MutableEntry<List<String>,MutableMap<WebProvider,CheckResult>>?)=size>24
    }
    private fun identity(e:CinemaEntry)=listOf(e.id,cleanTitle(e.title),e.year,e.kind)
    private fun record(e:CinemaEntry,row:CheckResult)=synchronized(reserves){
        val entries=reserves.getOrPut(identity(e)){mutableMapOf()}
        if(row.option==null)entries.remove(row.provider) else entries[row.provider]=row
    }
    internal fun lateOptions(e:CinemaEntry,opts:NexusPrefs,now:Long=System.currentTimeMillis()):List<WebOption>{
        val available=synchronized(reserves){reserves[identity(e)]?.values?.toList().orEmpty()}
        return orderWeb(available.filter{it.provider in opts.enabled&&now-it.timestamp in 0..180000}
            .mapNotNull{it.option},opts.voice,opts.preferred)
    }
    private val slots=kotlinx.coroutines.sync.Semaphore(5)
    private val spaces=Regex("""\s+""")
    private val tags=Regex("""<[^>]{0,1024}>""")
    private fun plain(str:String)=str.replace(tags," ").replace("&quot;","\"").replace("&#039;","'")
        .replace("&#39;","'").replace("&amp;","&").replace("&nbsp;"," ").replace('\u00a0',' ')
        .replace('«','"').replace('»','"').replace(spaces," ").trim()
    private fun String.field(pattern:String)=Regex(pattern,setOf(RegexOption.DOT_MATCHES_ALL,RegexOption.IGNORE_CASE))
        .find(this)?.groupValues?.get(1)?.trim().orEmpty()
    private fun String.attr(key:String)=field("""(?:^|\s)$key\s*=\s*["']([^"'<>]{1,500})["']""")
    private fun WebProvider.path(s:String)=if(s.startsWith("/")&&!s.startsWith("//"))base+s else s
    private fun WebProvider.poster(s:String):String{
        val value=s.field("""<img[^>]*?\s(?:data-)?src="(/uploads/posts/[^"<>]+)"""")
        return if(value.matches(Regex("""/uploads/posts/[\w./-]+\.(?:jpg|jpeg|png|webp)"""))&&!value.contains(".."))base+value else ""
    }
    fun parseSearch(p:WebProvider,s:String):List<WebHit>{
        if(p.additional)return SitePages201.search(p,s)
        if(p==WebProvider.LA||p==WebProvider.MEDIA)return KinoPages.list(p,s)
        if(p==WebProvider.PRO)return s.split("<a class=\"poster grid-item").drop(1).take(48).mapNotNull{block->
            val part=block.substringBefore("</a>").take(10000)
            val page=p.path(part.substringBefore('>').attr("href"))
            val title=plain(part.field("""<h3[^>]*poster__title[^>]*>(.*?)</h3>"""))
            val year=part.field("""poster__subtitle[^>]*>\s*<li>(\d{4})</li>""")
            val series=Regex("""poster__label[^>]*>[^<]{0,45}(сезон|сери[яи])""",RegexOption.IGNORE_CASE).containsMatchIn(part)
            if(!p.pageAllowed(page)||title.isBlank()||year.isBlank())return@mapNotNull null
            WebHit(p,title,year,series,page,p.poster(part),plain(part.field("""itemprop="description"[^>]*>(.*?)</div>""")).take(600))
        }.distinctBy{it.page}
        val anchors=Regex("""<a\s+class="item__title[^"]*"[^>]*>""")
        return anchors.findAll(s).take(48).mapNotNull{a->
            val page=p.path(a.value.attr("href"))
            if(!p.pageAllowed(page))return@mapNotNull null
            val after=s.substring(a.range.last+1,minOf(s.length,a.range.last+850))
            val title=plain(after.substringBefore("</a>"))
            val date=after.field("""item__year[^>]*>(.*?)</div>""")
            val year=date.field("""\b(\d{4})\b""").ifBlank{page.field("""-((?:19|20)\d{2})(?:v\d+)?\.html$""")}
            val series="сезон" in date||"-serial-" in page
            val before=s.substring(maxOf(0,a.range.first-1400),a.range.first).substringAfterLast("<img ")
            if(title.isBlank()||year.isBlank())return@mapNotNull null
            WebHit(p,title,year,series,page,p.poster("<img "+before))
        }.distinctBy{it.page}.toList()
    }
    private fun aliases(e:CinemaEntry)=listOf(e.title,e.original).map(::cleanTitle).filter{it.isNotBlank()}
    fun matches(e:CinemaEntry,h:WebHit)=e.year.isNotBlank()&&e.year==h.year&&(e.kind=="Сериал")==h.series&&cleanTitle(h.name) in aliases(e)
    // A festival premiere and the theatrical release can straddle New Year.
    // Only try this after the exact year failed, then require independent evidence on the detail page.
    internal fun adjacent191(e:CinemaEntry,h:WebHit):Boolean{
        val y=e.year.toIntOrNull()?:return false
        val z=h.year.toIntOrNull()?:return false
        return kotlin.math.abs(y-z)==1&&!h.series&&e.kind=="Фильм"&&e.lengthMin>=40&&
            e.title.russian()&&cleanTitle(e.title)==cleanTitle(h.name)&&
            !e.original.russian()&&cleanTitle(e.original).length>=4
    }
    internal fun verifyAdjacent191(e:CinemaEntry,option:WebOption)=adjacent191(e,option.hit)&&
        cleanTitle(e.original)==cleanTitle(option.original)&&kotlin.math.abs(e.lengthMin-option.runtime)<=4
    // Separate festival / regional releases with a known theatrical cut.
    private fun kingsman(e:CinemaEntry)=e.year in listOf("2014","2015")&&e.kind=="Фильм"&&
        (e.imdb.isBlank()||e.imdb=="tt2802144")&&
        cleanTitle(e.title)=="kingsmanсекретнаяслужба"&&
        (e.original.isBlank()||cleanTitle(e.original)=="kingsmanthesecretservice")&&
        (e.lengthMin==0||e.lengthMin in 126..134)
    internal fun releaseIdentity201(e:CinemaEntry)=if(kingsman(e))
        e.copy(original="Kingsman: The Secret Service",runtime="130 мин") else e
    internal fun verifyAdjacent201(e:CinemaEntry,option:WebOption)=verifyAdjacent191(e,option)||
        (kingsman(e)&&adjacent191(e,option.hit)&&option.hit.year=="2015"&&option.original.isBlank()&&
         option.runtime in 128..131&&option.hit.provider in listOf(WebProvider.GID,WebProvider.LORD))
    // A season page can list an active year instead of the premiere.
    // Accept only a unique bilingual match, checked against an independent episode catalogue.
    internal fun seasonCandidate22(e:CinemaEntry,h:WebHit):Boolean{
        if(h.provider!=WebProvider.SE||!h.series||e.kind!="Сериал"||!e.title.russian()||
            cleanTitle(e.title)!=cleanTitle(h.name)||e.original.russian()||cleanTitle(e.original).length<4)return false
        val first=e.year.toIntOrNull()?:return false
        val later=h.year.toIntOrNull()?:return false
        return later>first
    }
    internal fun seasonVerified22(e:CinemaEntry,o:WebOption,html:String,rows:List<Chapter22>):Boolean{
        if(!seasonCandidate22(e,o.hit)||cleanTitle(e.original)!=cleanTitle(o.original)||rows.isEmpty())return false
        val first=rows.minByOrNull{it.part}?:return false
        if(first.part!=Part22(1,1)||first.date.take(4)!=e.year||rows.none{it.date.take(4)==o.hit.year})return false
        val facts=html.substringAfter("<h1","").take(11000).substringBefore("class=\"related")
        val match=Regex("""(?i)Добавлено:\s*</b>\s*(\d{1,3})\s+сезон\s+(\d{1,4})\s+серия\s*<""").find(facts)?:return false
        val last=Part22(match.groupValues[1].toInt(),match.groupValues[2].toInt())
        return last.season>1&&rows.maxOf{it.part}==last
    }
    fun select(e:CinemaEntry,hits:List<WebHit>):WebHit?{
        val exact=hits.filter{matches(e,it)}
        val name=cleanTitle(e.original)
        if(exact.size<2||name.isBlank())return exact.firstOrNull()
        return exact.firstOrNull{cleanTitle(it.page.substringAfterLast('/').substringBeforeLast('-')).endsWith(name)}
            ?:exact.firstOrNull()
    }
    fun originalAgrees(e:CinemaEntry,option:WebOption):Boolean{
        fun norm(s:String)=cleanTitle(s.lowercase().removePrefix("the ").removePrefix("a ").replace("&","and"))
        val a=norm(e.original)
        val b=norm(option.original)
        if(a.isEmpty()||b.isEmpty()||e.original.russian()||option.original.russian())return true
        // Localized and transliterated titles may vary. Reject conflicting Latin originals.
        if(!a.any{it in 'a'..'z'}||!b.any{it in 'a'..'z'})return true
        return a==b||minOf(a.length,b.length)>=5&&(a.startsWith(b)||b.startsWith(a))
    }
    fun parsePage(hit:WebHit,html:String):WebOption?{
        if(!hit.provider.pageAllowed(hit.page))return null
        if(hit.provider.additional)return SitePages201.detail(hit,html)
        if(hit.provider in listOf(WebProvider.LA,WebProvider.MEDIA))return KinoPages.page(hit,html)
        val pro=hit.provider==WebProvider.PRO
        val title=if(pro)html.field("""property="og:title"\s+content="([^"]+)"""")
            else html.field("""<h1[^>]*>(.*?)<small""").replace(Regex("""\s+(?:(?:\d+-)?\d+\s+сезон|\(\d{4}\))\s*$"""),"")
        val facts=html.field("""class="pmovie__year"[^>]*>(.*?)</div>""")
        val year=if(pro)facts.field("""<span>(\d{4})</span>""") else html.field("""itemprop="copyrightYear">(\d{4})<""")
        if(cleanTitle(plain(title))!=cleanTitle(hit.name)||year!=hit.year)return null
        val serial=if(pro)html.contains("/serialy/genre-serialy-")||html.field("""<h1[^>]*>(.*?)</h1>""").contains("сезон",true)
            else html.field("""<h1[^>]*>(.*?)</h1>""").contains("сериал",true)
        if(serial!=hit.series)return null
        val original=plain(html.field("""itemprop="alternateName"[^>]*>(.*?)</div>"""))
        val story=plain(html.field("""<div[^>]*itemprop="description"[^>]*>(.*?)</div>""")).take(1400)
        val mins=if(!pro)Regex("""Продолжительность:</span>\s*(\d{1,2}):(\d{2}):\d{2}""").find(html)?.let{it.groupValues[1].toInt()*60+it.groupValues[2].toInt()}?:0 else facts.field("""<span>(\d{1,3})\s+мин""").toIntOrNull()?:0
        // Parse title-specific credits only. The global voice filter is unrelated.
        val voices=if(pro)plain(html.field("""<div>\s*Озвучка:\s*</div>\s*([^<]{1,1300})</li>"""))
            .split(',').map{it.trim()}.filter{it.length in 2..70}.distinct().take(24) else emptyList()
        val region=if(pro)html.substringAfter("class=\"pmovie__player tabs-block","").substringBefore("pmovie__player-bottom")
            else html.substringAfter("id=\"page__player\"","").substringBefore("id=\"trailer-block\"").substringBefore("page__player-bottom")
        val providers=Regex("""<iframe[^>]{1,4096}>""").findAll(region.take(32000)).mapNotNull{
            val src=it.value.attr("src").ifBlank{it.value.attr("data-src")}
            val address=if(src.startsWith("//"))"https:"+src else src
            val uri=runCatching{URI(address)}.getOrNull()?:return@mapNotNull null
            if(uri.scheme!="https"||uri.userInfo!=null||uri.host==null||"trailer" in address.lowercase()||it.value.contains("трейлер",true))null else uri.host
        }.distinct().count()
        return WebOption(hit,voices,providers,original,mins,story)
    }
    private data class Cached(val saved:Long,val rows:List<WebHit>)
    private val cache=LinkedHashMap<String,Cached>(40,.75f,true)
    fun clear(){synchronized(reserves){reserves.clear()};synchronized(cache){cache.clear()};synchronized(saved){saved.clear()}}
    fun search(provider:WebProvider,q:String,fresh:Boolean=false):List<WebHit>{
        if(q.trim().length !in 2..120)return emptyList()
        val url=provider.searchUrl(q)
        if(!fresh)synchronized(cache){cache[url]?.let{if(System.currentTimeMillis()-it.saved in 0..300000)return it.rows}}
        val body=CinemaCatalog.publicPage(url,provider.domain)
        val rows=parseSearch(provider,body)
        if(rows.isEmpty()&&!body.contains("Поиск по сайту")&&!body.contains("dle-content"))error("unrecognized")
        synchronized(cache){
            if(cache.size>=120)cache.remove(cache.keys.first())
            cache[url]=Cached(System.currentTimeMillis(),rows)
        }
        return rows
    }
    suspend fun inspect(e:CinemaEntry,enabled:List<WebProvider>,fresh:Boolean,
                        net:String="offline",preferred:String="",report:(CheckResult)->Unit)=coroutineScope{
        val localized=Atlas.localized(e)
        val now=probeClock23()
        val order=enabled.distinct().sortedWith(compareByDescending<WebProvider>{it.key==preferred}
            .thenByDescending{Routes20.rank(net,it.domain,now)}.thenByDescending{it.eclipse}
            .thenBy{history23.cost(net,it,now)})
        val cold=if(fresh)emptySet() else order.filter{p->p.key!=preferred&&
            (history23.paused(net,p,now)||Routes20.rank(net,p.domain,now)<=-3)}.toSet()
        val rows=order.associateWith{p->
            async{
                if(p in cold&&cold.size<order.size)CheckResult(p,"Пауза после ошибок · обнови вручную")
                else slots.withPermit{find(p,localized,fresh)}
            }
        }
        // Both bilingual directories run independently. A failed provider never blocks a known RU title.
        rows.forEach{(provider,job)->launch{
            var row=job.await()
            if(!localized.title.russian()&&row.option==null&&provider in listOf(WebProvider.LORD,WebProvider.MEDIA)
                &&row.status in listOf("Нет точного совпадения","Каталог не распознан")){
                val translated=listOfNotNull(rows[WebProvider.LA],rows[WebProvider.PRO]).firstNotNullOfOrNull{
                    it.await().option?.takeIf{opt->opt.hit.name.russian()&&cleanTitle(opt.original) in aliases(localized)}
                }
                if(translated!=null){
                    val retry=slots.withPermit{find(provider,localized.copy(title=translated.hit.name,original=e.original.ifBlank{e.title}),fresh)}
                    row=retry.copy(elapsed=retry.elapsed+row.elapsed)
                }
            }
            ensureActive()
            if(!row.status.startsWith("Пауза")&&System.currentTimeMillis()-row.timestamp<3000)
                history23.record(net,row,probeClock23())
            record(e,row)
            report(row)
        }}
        Unit
    }
    private val saved=object:LinkedHashMap<String,CheckResult>(120,.75f,true){
        override fun removeEldestEntry(eldest:MutableMap.MutableEntry<String,CheckResult>?)=size>120
    }
    suspend fun find(provider:WebProvider,e:CinemaEntry,fresh:Boolean=false):CheckResult{
        val key=listOf(provider.key,e.year,e.kind,e.title,e.original,e.page,e.runtime).joinToString("|")
        if(!fresh)synchronized(saved){saved[key]?.let{
            if(System.currentTimeMillis()-it.timestamp in 0..180000)return it
        }}
        val film=releaseIdentity201(e)
        val attempt=lookup(provider,film,fresh)
        val result=if(attempt.elapsed<4200&&(attempt.status.startsWith("Таймаут")||
            attempt.status.startsWith("Соединение прервано")||attempt.status in listOf("HTTP 502","HTTP 503","HTTP 504"))){
            delay(220)
            currentCoroutineContext().ensureActive()
            val second=lookup(provider,film,false)
            second.copy(elapsed=attempt.elapsed+220+second.elapsed)
        }else attempt
        Pulse.observe(result)
        if(result.option!=null)synchronized(saved){saved[key]=result}
        else synchronized(saved){saved.remove(key)}
        return result
    }
    private suspend fun lookup(provider:WebProvider,e:CinemaEntry,fresh:Boolean=false):CheckResult=withContext(Dispatchers.IO){
        val start=System.nanoTime()
        fun result(msg:String,option:WebOption?=null)=CheckResult(provider,msg,option,(System.nanoTime()-start)/1000000)
        try{
            if(e.year.isBlank())return@withContext result("Не указан год")
            var candidate:WebHit?=null
            val near=linkedMapOf<String,WebHit>()
            if(provider.pageAllowed(e.page))candidate=WebHit(provider,e.title,e.year,e.kind=="Сериал",e.page,e.poster)
            val terms=when(provider){
                WebProvider.PRO->listOf(e.original,e.title)
                WebProvider.LA->listOf(e.title,e.original)
                WebProvider.MEDIA->listOf(e.title,e.original)
                WebProvider.LORD->listOf(e.title,e.title+" "+e.year,e.original)
                WebProvider.KRAD,WebProvider.GID->listOf(e.title,e.title+" "+e.year)
                WebProvider.SE->listOf(e.title,e.original)
                else->listOf(e.title)
            }
                .filter{it.isNotBlank()}.distinctBy(::cleanTitle)
            for(term in terms){
                if(candidate!=null||near.size==1&&kingsman(e))break
                if((System.nanoTime()-start)/1000000>7500)return@withContext result("Таймаут подключения")
                ensureActive()
                val rows=try{search(provider,term,fresh).map{if(provider==WebProvider.MEDIA)it.copy(series=e.kind=="Сериал")else it}}catch(ex:IllegalStateException){
                    if(ex.message=="unrecognized"&&term!=terms.last())continue else throw ex
                }
                candidate=select(e,rows)
                if(candidate==null)rows.filter{adjacent191(e,it)||seasonCandidate22(e,it)}.forEach{near[it.page]=it}
                if(candidate==null&&provider in listOf(WebProvider.PRO,WebProvider.LA)&&!term.russian()){
                    val yearMatches=rows.filter{it.year==e.year&&it.series==(e.kind=="Сериал")}
                    candidate=yearMatches.firstOrNull{
                        cleanTitle(it.page.substringAfterLast('/').substringBeforeLast('-')).endsWith(cleanTitle(term))
                    }?:yearMatches.singleOrNull()
                }
            }
            ensureActive()
            val hit=candidate?:near.values.singleOrNull()?:return@withContext result("Нет точного совпадения")
            val html=CinemaCatalog.publicPage(hit.page,provider.domain)
            val option=parsePage(hit,html)
                ?:return@withContext result("Карточка не совпала")
            val adjacent=hit.year!=e.year&&(verifyAdjacent201(e,option)||
                (seasonCandidate22(e,hit)&&seasonVerified22(e,option,html,Directory22.load(e))))
            if(hit.year!=e.year&&!adjacent)return@withContext result("Другой год выпуска")
            if(!originalAgrees(e,option)||(!adjacent&&!matches(e,hit)&&cleanTitle(option.original) !in aliases(e)))return@withContext result("Другое название")
            val mins=e.lengthMin.takeIf{it>0}
            if(!hit.series&&mins!=null&&mins>20&&option.runtime>0&&kotlin.math.abs(option.runtime-mins)>maxOf(12,mins/5))
                return@withContext result("Не совпала длительность")
            if(option.playerCount==0)result("Только описание") else result("Найден веб-плеер",option)
        }catch(x:CancellationException){throw x}
        catch(x:Exception){result(when{
            x is java.net.SocketTimeoutException->netReason(x)
            x.message?.startsWith("HTTP ")==true->x.message.orEmpty().take(8)
            x.message=="unrecognized"->"Каталог не распознан"
            else->netReason(x)
        })}
    }
}

// Never reorder existing indices during playback. A late reply cannot re-enable a disabled site.
internal fun appendPages201(pages:List<String>,options:List<WebOption>,enabled:List<WebProvider>):List<String>{
    val present=enabled.filter{p->pages.any(p::pageAllowed)}.toMutableSet()
    return pages+options.mapNotNull{option->
        val p=option.hit.provider
        option.hit.page.takeIf{option.playerCount>0&&p in enabled&&p.pageAllowed(it)&&present.add(p)}
    }
}
internal fun nextIndex201(pages:List<String>,index:Int,attempted:Set<String>):Int?=
    (1 until pages.size).map{(index+it)%pages.size}.firstOrNull{pages[it] !in attempted}
