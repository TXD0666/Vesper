package io.vesper.cinema

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume
import org.junit.Test

class StabilityTest {
    private val film=CinemaEntry("k","Kingsman: Секретная служба","Kingsman: The Secret Service","2014",runtime="130 мин")
    @Test fun publicVoiceCatalog(){
        val obj=org.json.JSONObject("""{"items":[
            {"type":"movie","title":"Пример","slug":"local-abc","poster":"/_covers/abc.webp","genres":["драма"],"year":2015,"is_for_subscribers":true},
            {"type":"movie","title":"Повтор","slug":"local-abc","year":2015},
            {"type":"movie","title":"Неверный адрес","slug":"../bad","year":2015},
            {"type":"series","title":"Сериал","slug":"serie","poster":"//elsewhere.org/image.jpg","year":"2019"}]}""")
        val film=PublicCinema.parseVoiceCatalog(obj,false).single()
        assertTrue(film.places.single().name.contains("подписка"))
        assertTrue(film.streams.isEmpty())
        assertEquals("https://redheadsound.studio/video/local-abc",film.page)
        assertTrue(film.poster.endsWith("/_covers/abc.webp"))
        assertEquals("драма",film.genre)
        assertTrue(PublicCinema.parseVoiceCatalog(obj,true).single().poster.isEmpty())
    }
    @Test fun providerBoundaries(){
        val all=WebProvider.entries
        assertTrue(all.size>=10)
        assertEquals(all.size,all.distinctBy{it.domain}.size)
        assertEquals(all.size,all.distinctBy{it.key}.size)
        for(p in all){
            val url=p.base+"/123-interstellar-2014.html"
            assertTrue(p.pageAllowed(url))
            for(other in all-p)assertFalse(other.pageAllowed(url))
            for(bad in listOf(url+"?a",url+"#test",url.replace("https:","http:"),url.replace("/123","@example.org/123"),
                url.replace("/123","/../123"),url.replace("/123","/filmy//123"),p.searchUrl("title")))assertFalse(p.pageAllowed(bad))
        }
    }
    @Test fun releaseYear(){
        val p=WebProvider.LORD
        val h=WebHit(p,film.title,"2015",false,p.base+"/123-test.html")
        val o=WebOption(h,emptyList(),1,runtime=128)
        assertTrue(WebCatalog.verifyAdjacent201(film,o))
        assertFalse(WebCatalog.verifyAdjacent201(film,o.copy(original="Unrelated")))
        assertFalse(WebCatalog.verifyAdjacent201(film,o.copy(runtime=78)))
        assertFalse(WebCatalog.verifyAdjacent201(film,o.copy(hit=h.copy(series=true))))
        assertFalse(WebCatalog.verifyAdjacent201(film,o.copy(hit=h.copy(year="2016"))))
        assertFalse(WebCatalog.verifyAdjacent201(film,o.copy(hit=h.copy(name=film.title+" 2"))))
    }
    @Test fun sitesNeedARealPlayer(){
        for(p in WebProvider.entries.filter{it.additional}){
            val url=p.base+"/123-test.html"
            val raw=when(p){
                WebProvider.GID->"""<div class="mainlink"><a href="$url"><img src="pic"><span>Тест</span></a><div class="mqn">2014</div>"""
                WebProvider.SE->"""<a href="$url"><h2>Тест (2014)</h2></a>"""
                else->"""<h2><a href="$url">Тест (2014)</a></h2>"""
            }
            val hit=WebCatalog.parseSearch(p,raw).single()
            val html="""<h1>Тест (2014)</h1><div class="${p.selector.drop(1)}"><iframe data-src="https://player.example/film"></iframe></div>"""
            assertEquals(1,WebCatalog.parsePage(hit,html)?.playerCount)
            assertNull(WebCatalog.parsePage(hit,html.replace("2014","2015")))
            assertNull(WebCatalog.parsePage(hit,html.replace("Тест","Тест 2")))
            for(bad in listOf("https://www.youtube.com/embed/xyz","https://player.example/trailer","javascript:alert(1)","http://player.example/film"))
                assertEquals(0,WebCatalog.parsePage(hit,html.replace("https://player.example/film",bad))?.playerCount)
        }
    }
    @Test fun bufferedSwitch(){
        val q=ControlList("Качество",listOf("480p","720p","1080p"),2)
        val frame=CinemaState(pos=21453,duration=7000000,playing=true,ready=true,width=1272,height=530,buffer=121,menus=listOf(q))
        val change=Quality191("1080p",0)
        assertFalse(change.received(frame))
        assertEquals(21453L,change.reopen(frame,5000,false)?.pos)
        assertNull(change.reopen(frame,5000,true))
        assertNull(change.reopen(frame.copy(buffer=5),5000,false))
        assertNull(change.reopen(frame.copy(playing=false),5000,false))
        assertNull(change.reopen(frame.copy(seeking=true),5000,false))
        assertNull(change.reopen(frame.copy(menus=listOf(q.copy(current=0))),5000,false))
        assertNull(change.reopen(frame,4000,false))
        assertTrue(change.received(frame.copy(width=1934,height=810)))
        assertNull(change.reopen(frame.copy(width=1934,height=810),5000,false))
    }
    @Test fun latePages(){
        fun option(p:WebProvider)=WebOption(WebHit(p,"Пример","2014",false,p.base+"/23-example.html"),emptyList(),1)
        val pages=listOf(option(WebProvider.LA).hit.page)
        val enlarged=appendPages201(pages,WebProvider.entries.map(::option),WebProvider.entries-WebProvider.GID)
        assertEquals(9,enlarged.size)
        assertEquals(pages.first(),enlarged.first())
        assertFalse(enlarged.any{WebProvider.GID.pageAllowed(it)})
        assertEquals(1,nextIndex201(enlarged,0,pages.toSet()))
        assertEquals(0,nextIndex201(enlarged,8,enlarged.drop(1).toSet()))
        assertNull(nextIndex201(enlarged,8,enlarged.toSet()))
    }
    @Test fun clock(){
        val clock=RelayTiming201()
        assertEquals(8000L,clock.due(120,8000))
        assertEquals(8020L,clock.due(140,8120))
        assertEquals(8040L,clock.due(160,8120))
        assertEquals(8120L,clock.due(240,8120))
        val bytes=byteArrayOf(3,62,7)
        val (t,payload)=RelayTiming201.unpack(RelayTiming201.pack(1234,bytes))
        assertEquals(1234L,t)
        assertArrayEquals(bytes,payload)
        assertTrue(runCatching{RelayTiming201.unpack(byteArrayOf())}.isFailure)
    }
    @Test fun recommendations(){
        val movie=film.copy(genre="Боевик",rating="7.5")
        val rules=Taste191(date="2026-01-01")
        assertTrue(rules.accepts(movie))
        assertFalse(rules.accepts(movie.copy(genre="Comedy|Cartoons")))
        assertFalse(rules.accepts(movie.copy(kind="Документалка")))
        assertFalse(rules.accepts(movie.copy(overview="Семейный показ (0+).")))
        assertTrue(rules.accepts(movie.copy(overview="Версия 16+")))
        assertFalse(rules.accepts(movie.copy(genre="Драма / Для детей")))
    }
    @Test fun catalogueSample(){
        Assume.assumeTrue(System.getenv("VESPER_SAMPLE_201")=="1")
        val sample=listOf(film,
            CinemaEntry("j","Джон Уик","John Wick","2014"),CinemaEntry("fg","Главный герой","Free Guy","2021"),
            CinemaEntry("t","Титаник","Titanic","1997"),CinemaEntry("gl","Гладиатор","Gladiator","2000"),
            CinemaEntry("p","Криминальное чтиво","Pulp Fiction","1994"),CinemaEntry("a","Чужой","Alien","1979"),
            CinemaEntry("v","Время","In Time","2011"),CinemaEntry("i","Железный человек","Iron Man","2008"),
            CinemaEntry("m","Маска","The Mask","1994"))+RebornIndex.featured.filter{it.kind=="Фильм"}
        runBlocking{
            for(e in sample){
                val found=mutableListOf<CheckResult>()
                WebCatalog.inspect(e,WebProvider.entries.toList(),true){found+=it}
                assertEquals(WebProvider.entries.size,found.distinctBy{it.provider}.size)
                println("SAMPLE201|"+e.title+"|"+found.sortedBy{it.provider.ordinal}.joinToString("|"){
                    it.provider.key+"="+(it.option?.hit?.page?:it.status)
                })
            }
        }
    }
}
