package io.vesper.cinema
import org.junit.Test
import org.junit.Assert.*
import org.junit.Assume
import java.io.File
import kotlinx.coroutines.*

class NexusTest{
    private val movie=RebornIndex.featured.first()
    private val pro=WebProvider.PRO
    private val lord=WebProvider.LORD
    private val hit=WebHit(pro,movie.title,movie.year,false,pro.base+"/23-film.html")
    private val other=hit.copy(provider=lord,page=lord.base+"/33-film.html")
    private val html="""<meta property="og:title" content="Интерстеллар"><div class="pmovie__year"><span>2014</span></div>
        <select><option>Red Head Sound</option></select>
        <div>Озвучка:</div> HDRezka Studio, Eng.Original</li><div class="pmovie__player tabs-block">
        <iframe src="//a.test/embed/movie/2"></iframe>
        <iframe src="//a.test/embed/movie/2"></iframe>
        <iframe src="//b.test/trailer/3"></iframe>
        <iframe src="javascript:alert(0)"></iframe>"""
    @Test fun exactIdentity(){
        assertTrue(WebCatalog.matches(movie,hit))
        assertFalse(WebCatalog.matches(movie,hit.copy(year="2013")))
        assertFalse(WebCatalog.matches(movie,hit.copy(series=true)))
        assertFalse(WebCatalog.matches(movie,hit.copy(name="Интерстеллар 2")))
        assertNull(WebCatalog.parsePage(hit,html.replace("2014","2012")))
        assertNull(WebCatalog.parsePage(hit,html.replace("Интерстеллар","Солярис")))
    }
    @Test fun hostileLinks(){
        assertTrue(pro.pageAllowed(hit.page))
        for(url in listOf("https://go.hdrezka.pro.evil.example/1-film.html","http://go.hdrezka.pro/2-hello.html",
                "https://go.hdrezka.pro@attacker.com/1-film.html",hit.page+"?redirect=x",hit.page+"#page",
                pro.base+"/1-../foo.html",pro.base+"/1-%0afilm.html","intent://launch"))assertFalse(pro.pageAllowed(url))
        assertFalse(lord.pageAllowed(hit.page))
    }
    @Test fun labelsOnly(){
        val parsed=WebCatalog.parsePage(hit,html)!!
        assertEquals(1,parsed.playerCount)
        assertFalse(parsed.labeled("Red Head Sound"))
        assertTrue(parsed.labeled("HDRezka Studio"))
        assertTrue(parsed.labeled("Оригинал"))
        assertFalse(parsed.hit.asEntry().hasOption)
        assertEquals(0,WebCatalog.parsePage(hit,html.replace("/movie/","/trailer/"))!!.playerCount)
    }
    @Test fun ordering(){
        val a=WebOption(hit,listOf("HDRezka Studio"),1)
        val b=WebOption(other,listOf("Red Head Sound"),2)
        assertEquals(b,orderWeb(listOf(a,b),"Red Head Sound","").first())
        assertEquals(a,orderWeb(listOf(a,b),"Red Head Sound","pro").first())
        assertEquals(b,orderWeb(listOf(a,b),"Авто","").first())
        assertEquals(a,orderWeb(listOf(b,a),"Авто","pro").first())
        assertEquals(2,orderWeb(listOf(a,b,a),"Авто","").size)
    }
}
class WebSnapshotsTest {
    private val names=listOf("Интерстеллар","Дюна","Начало","Форсаж","Мальчишник в Вегасе","Во все тяжкие")
    private fun data(name:String)=File(System.getenv("VESPER_WEB_FIXTURES"),name).readText()
    @org.junit.Before fun configured(){Assume.assumeTrue(System.getenv("VESPER_WEB_FIXTURES")!=null)}
    @Test fun proFilms(){
        for((i,title) in names.withIndex()){
            val e=RebornIndex.featured.first{it.title==title}
            val row=WebCatalog.parseSearch(WebProvider.PRO,data("r"+i)).single{WebCatalog.matches(e,it)}
            val info=WebCatalog.parsePage(row,data("d"+i))!!
            assertEquals(e.original,info.original)
            assertTrue(info.voices.isNotEmpty())
            assertEquals(1,info.playerCount)
            assertTrue(row.poster.startsWith("https://"))
        }
    }
    @Test fun lordFilms(){
        for((i,title) in names.withIndex()){
            val e=RebornIndex.featured.first{it.title==title}
            val row=WebCatalog.parseSearch(WebProvider.LORD,data("l"+i)).firstOrNull{WebCatalog.matches(e,it)}
            if(i==2){
                assertNull(row)
                val refined=WebCatalog.parseSearch(WebProvider.LORD,data("ll4")).first{WebCatalog.matches(e,it)}
                assertTrue(WebCatalog.parsePage(refined,data("pp4"))!!.playerCount>0)
                continue
            }
            val info=WebCatalog.parsePage(row!!,data("p"+i))!!
            assertTrue(info.playerCount>0)
            assertFalse(info.labeled("Red Head Sound"))
        }
    }
    @Test fun rhsSpecific(){
        for(i in listOf(0,1,4)){
            val page=data("vv"+i)
            val row=WebCatalog.parseSearch(WebProvider.PRO,data("v"+i)).first{page.contains(it.page)}
            assertTrue(WebCatalog.parsePage(row,page)!!.labeled("Red Head Sound"))
        }
    }
}
class OnlineNexusTest{
    @org.junit.Before fun configured(){Assume.assumeTrue(System.getenv("VESPER_LIVE_TESTS")=="1")}
    @Test fun liveShelter(){
        runBlocking{
            val film=Atlas.localized(CinemaEntry("test","Shelter",year="2026",runtime="107 мин"))
            val results=WebProvider.entries.map{async{WebCatalog.find(it,film,true)}}.awaitAll()
            val found=results.mapNotNull{it.option}
            println("Shelter (2026) "+results.joinToString { it.status })
            assertTrue(results.joinToString{it.status},found.any{it.playerCount>0})
            for(option in found){
                assertEquals(film.year,option.hit.year)
                assertFalse(option.original.equals("Refuge",ignoreCase=true))
                assertTrue(WebCatalog.originalAgrees(film,option))
            }
        }
    }
    @Test fun liveSearchAndPlayers(){
        runBlocking{
            val film=RebornIndex.featured.first()
            val results=WebProvider.entries.map{async{WebCatalog.find(it,film,true)}}.awaitAll()
            results.forEach{assertTrue(it.status,(it.option?.playerCount?:0)>0)}
        }
    }
    @Test fun liveFilmSet(){
        val films=listOf("Дюна","Начало","Форсаж","Мальчишник в Вегасе","Во все тяжкие")
        runBlocking{
            for(pair in films.chunked(2)){
                val results=pair.map{title->async{
                    val movie=RebornIndex.featured.first{it.title==title}
                    title to WebCatalog.find(WebProvider.LORD,movie,true)
                }}.awaitAll()
                for((title,r) in results)assertTrue(title+" "+r.status,(r.option?.playerCount?:0)>0)
            }
        }
    }
    @Test fun translatedLookup(){
        val film=RebornIndex.featured.first().copy(title="Interstellar",original="")
        val received=mutableListOf<CheckResult>()
        runBlocking{WebCatalog.inspect(film,WebProvider.entries.toList(),false){received+=it}}
        assertEquals(WebProvider.entries.size,received.size)
        assertTrue(received.all{it.option?.hit?.name=="Интерстеллар"})
        received.clear()
        runBlocking{WebCatalog.inspect(film,emptyList(),false){received+=it}}
        assertTrue(received.isEmpty())
    }
    @Test fun liveDub(){
        val film=RebornIndex.featured.first{it.title=="Оппенгеймер"}
        val result=runBlocking{WebCatalog.find(WebProvider.PRO,film,true)}
        assertTrue(result.status,result.option?.labeled("Red Head Sound")==true)
    }
}
class WebProgressTest {
    private val a=PlaybackSample(1200,6640000,true,false,1,1)
    @Test fun bufferingPauseAndSeek(){
        val clock=WebProgress()
        assertFalse(clock.advance(a,1000))
        assertTrue(clock.advance(a.copy(position=2200),2000))
        assertFalse(clock.advance(a.copy(position=2200),3000))
        assertFalse(clock.advance(a.copy(position=400000),4000))
        assertFalse(clock.advance(a.copy(position=401000,playing=false),5000))
        assertFalse(clock.advance(a.copy(position=402000),6000))
        assertFalse(clock.advance(a.copy(episode=2,position=403000),7000))
        assertEquals(1000L,clock.watched)
        clock.reset()
        assertFalse(clock.advance(a,9000))
    }
    @Test fun invalidSignals(){
        for(d in listOf(-1L,0L,30000L,900000L,86400000L))assertNull(PlaybackSample.read(org.json.JSONObject().put("position",500).put("duration",d)))
        assertNull(PlaybackSample.read(org.json.JSONObject().put("position",2000000).put("duration",1000000)))
        val valid=PlaybackSample.read(org.json.JSONObject().put("position",3460).put("duration",1000000).put("season",1).put("episode",2))!!
        assertEquals("  ·  S1 E2",valid.episodeLabel)
    }
    @Test fun libraryRoundTrip(){
        val web=Film(title="Кино",url=WebProvider.LORD.base+"/5-film.html",webSeason=3,webEpisode=2)
        assertEquals(web,Film.from(web.json()))
        assertTrue(web.entry().streams.isEmpty())
        assertEquals(0,Film.from(web.json().also{it.remove("webSeason")}).webSeason)
    }
}
