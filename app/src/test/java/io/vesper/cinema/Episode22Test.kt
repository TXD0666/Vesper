package io.vesper.cinema
import org.junit.Assert.*
import org.junit.Test
import org.junit.Assume
import org.json.*
import kotlinx.coroutines.*

class Episode22Test{
    private val grid=Grid22(Part22(1,2),mapOf(1 to listOf(1,2,3),2 to listOf(1,2)))
    @Test fun contiguous(){
        assertEquals(Part22(1,1),grid.step(false))
        assertEquals(Part22(1,3),grid.step(true))
        assertEquals(Part22(2,1),grid.copy(now=Part22(1,3)).step(true))
        assertEquals(Part22(1,3),grid.copy(now=Part22(2,1)).step(false))
        assertNull(grid.copy(now=Part22(2,2)).step(true))
        assertNull(grid.copy(now=Part22(1,1)).step(false))
        assertNull(Grid22(Part22(1,1),mapOf(1 to listOf(1,3))).step(true))
        assertNull(Grid22(Part22(1,1),mapOf(1 to listOf(2,3))).step(true))
    }
    @Test fun dynamicSeason(){
        val ordinary=Grid22(Part22(1,7),mapOf(1 to (1..7).toList(),2 to emptyList()))
        assertEquals(Part22(2,1),ordinary.step(true))
        val nested=Grid22(Part22(1,7),mapOf(1 to (1..7).toList()),true)
        assertNull(nested.step(true))
        assertEquals(Part22(2,1),nested.step(true,listOf(Chapter22(Part22(2,1)))))
    }
    @Test fun bounds(){
        val r=JSONObject("""{"grid22":{"1":[3,-2,1,1,4,0,50000],"999999":[55]},"season":1,"episode":3}""")
        assertEquals(listOf(1,3,4),Grid22.from(r)!!.groups[1])
        assertEquals(Part22(1,3),Grid22.from(r)!!.now)
        assertNull(Grid22.from(r.put("season",7))!!.now)
        val short=r.put("duration",500000).put("position",3000)
        assertNotNull(PlaybackSample.read(short))
        assertNull(PlaybackSample.read(short.put("duration",100000)))
        short.remove("grid22")
        assertNull(PlaybackSample.read(short.put("duration",500000)))
    }
    @Test fun viewer(){
        val m=Mark22(Part22(3,5),20000,1300000,500,false)
        val data=JSONArray().put(m.row()).put(m.copy(at=1400000).row()).put(m.copy(part=Part22(0,1)).row())
        val valid=marks22(data,600)
        assertEquals(listOf(m),valid)
        val other=listOf(m.copy(updated=450,at=0),m.copy(part=Part22(3,6)))
        assertEquals(2,mergeMarks22(valid,other).size)
        assertEquals(20000L,mergeMarks22(valid,other).first().resume)
        assertEquals(0L,m.copy(done=true).resume)
        assertEquals(500L,marks22(JSONArray().put(m.copy(updated=10000).row()),500).single().updated)
    }
    @Test fun endPolicy(){
        val f=CinemaState(991000,1000000,true,ready=true)
        assertEquals(End22.COUNTDOWN,endAction22(f,false,true))
        assertEquals(End22.WAIT,endAction22(f.copy(playing=false),false,true))
        assertEquals(End22.WAIT,endAction22(f.copy(seeking=true),false,true))
        assertEquals(End22.WAIT,endAction22(f.copy(error=2),false,true))
        val end=f.copy(pos=999500)
        assertEquals(End22.WAIT,endAction22(end,false,false))
        assertEquals(End22.ADVANCE,endAction22(end,false,true))
        assertEquals(End22.PAUSE,endAction22(end,true,true))
        assertEquals(End22.PAUSE,endAction22(end,true,false))
    }
    @Test fun badge(){
        val q=ControlList("Качество",listOf("1080p","480p"),0)
        val f=CinemaState(ready=true,menus=listOf(q),width=1272,height=530)
        assertEquals("HD",f.badge22())
        assertEquals("FHD",f.copy(width=1920,height=800).badge22())
        assertEquals("SD",f.copy(width=864,height=360).badge22())
        assertEquals("QHD",f.copy(width=2560,height=1440).badge22())
        assertEquals("4K",f.copy(width=3840,height=2160).badge22())
        assertEquals("",f.copy(ready=false).badge22())
        assertEquals("1080p",qualityName22("→ 'n 1080p"))
        assertEquals("Авто",qualityName22("?"))
    }
    @Test fun tvNavigation(){
        val k=DeckKeys21().apply{series=true}
        val hits=mutableListOf<String>()
        for(code in listOf(20,22,23))assertTrue(k.key(code,false){hits.add(it)})
        assertEquals(listOf("Серии"),hits)
        assertFalse(k.key(22,false){})
    }
    @Test fun library(){
        fun local(name:String)=Film(title=name,url="content://example/video")
        val item=local("Night.S01E02.mkv")
        val rows=localSeries22(item,listOf(item,local("NIGHT S02E01.mkv"),local("Other.S01E03"),local("Night.S01E01")))
        assertEquals(3,rows.size)
        assertEquals("NIGHT S02E01.mkv",nextLocal22(item,rows,true)!!.title)
        assertEquals("Night.S01E01",nextLocal22(item,rows,false)!!.title)
        assertNull(nextLocal22(item,rows+rows,false))
        assertNull(localPart22("Example s1e00.mp4"))
    }
    @Test fun metadata(){
        val rows=Directory22.parse(JSONArray("""[{"season":0,"number":1,"released":"2025-03-01"},{"season":1,"number":1,"name":"Pilot","released":"2025-04-04","thumbnail":"https://other.invalid/img"},{"season":1,"number":2,"released":"2025-04-05"},{"season":1,"number":3,"released":"2028-08-08"}]"""),"2025-04-07")
        assertEquals(2,rows.size)
        assertTrue(rows.first().image.isBlank())
        val marks=listOf(Mark22(Part22(1,1),5,900000,100,false))
        assertTrue(recentEpisode22(rows,marks,"2025-04-02"))
        assertFalse(recentEpisode22(rows,marks,"2025-04-08"))
        assertFalse(recentEpisode22(rows,emptyList(),"2025-04-02"))
    }
    @Test fun seasonYearRequiresIndependentEvidence(){
        val e=CinemaEntry("qa","Тихая орбита","Quiet Orbit","2023","Сериал")
        val hit=WebHit(WebProvider.SE,e.title,"2024",true,"https://kinogo.se/1-orbit.html")
        val o=WebOption(hit,emptyList(),1,e.original)
        val html="<h1>Тихая орбита (2 сезон)</h1><b>Добавлено:</b>2 сезон 3 серия</div>"
        val chapters=listOf(Chapter22(Part22(1,1),date="2023-02-11"),Chapter22(Part22(2,3),date="2024-12-15"))
        assertTrue(WebCatalog.seasonVerified22(e,o,html,chapters))
        assertFalse(WebCatalog.seasonVerified22(e,o.copy(original="Quiet Orbit 2"),html,chapters))
        assertFalse(WebCatalog.seasonVerified22(e.copy(kind="Фильм"),o,html,chapters))
        assertFalse(WebCatalog.seasonVerified22(e.copy(year="2019"),o,html,chapters))
        assertFalse(WebCatalog.seasonVerified22(e,o,html.replace("3 серия","7 серия"),chapters))
        assertFalse(WebCatalog.seasonVerified22(e,o,html,emptyList()))
    }
    @Test fun providers(){
        Assume.assumeTrue(System.getenv("VESPER_LIVE_TESTS")=="1")
        val m=CinemaEntry("cin-tt0903747","Во все тяжкие","Breaking Bad","2008","Сериал",imdb="tt0903747")
        val rows=Directory22.load(m)
        println("EP22 catalogue "+rows.size+" episodes / "+rows.distinctBy{it.part.season}.size+" seasons")
        assertTrue(rows.any{it.part==Part22(5,16)})
        runBlocking{
            val results=WebProvider.entries.filter{it.eclipse}.map{async{WebCatalog.find(it,m,true)}}.awaitAll()
            println("EP22 sources "+results.joinToString{it.provider.label+" "+it.status})
            assertTrue(results.any{it.option?.hit?.series==true})
        }
    }
}
