package io.vesper.cinema
import org.junit.*
import org.junit.Assert.*
import org.json.*
import java.io.File

class HorizonTest {
    private val movie=CinemaEntry("i","Убежище","Shelter","2026")
    @Test fun exactIdentity(){
        assertEquals("Убежище",Atlas.localized(movie.copy(title="Shelter")).title)
        assertEquals("Shelter",Atlas.localized(movie.copy(title="Shelter",year="2023")).title)
        for(p in listOf(WebProvider.LA,WebProvider.MEDIA)){
            assertTrue(p.pageAllowed(p.base+"/2-shelter.html"))
            assertFalse(p.pageAllowed(p.base+".other.com/2-shelter.html"))
            assertFalse(p.pageAllowed(p.base+"/2-shelter.html?next=abc"))
        }
    }
    @Test fun sameYearIsNotEnough(){
        val p=WebProvider.PRO
        val wrong=WebHit(p,"Убежище","2026",false,p.base+"/124956-ubezishhe-refuge-2026.html")
        val right=wrong.copy(page=p.base+"/123588-ubezishhe-shelter-2026.html")
        assertEquals(right,WebCatalog.select(movie,listOf(wrong,right)))
        assertFalse(WebCatalog.originalAgrees(movie,WebOption(wrong,emptyList(),1,"Refuge")))
        assertTrue(WebCatalog.originalAgrees(movie,WebOption(right,emptyList(),1,"Shelter")))
    }
    @Test fun noTrailer(){
        val hit=WebHit(WebProvider.LA,"Убежище","2026",false,"https://kinogo.la/2-shelter.html")
        val page="""<h1>Убежище (2026)</h1>/xfsearch/year/2026/<div id="preroll"><iframe data-src="//example.com/embed/trailer/1"></iframe></div>"""
        assertEquals(0,WebCatalog.parsePage(hit,page)!!.playerCount)
        assertEquals(1,WebCatalog.parsePage(hit,page.replace("trailer","movie"))!!.playerCount)
        assertNull(WebCatalog.parsePage(hit.copy(year="2014"),page))
        assertNull(WebCatalog.parsePage(hit.copy(series=true),page))
    }
    @Test fun mediaHasExactNumbers(){
        val p=WebProvider.MEDIA
        val body="""<a class="short-title" href="https://kinogo.media/2-shelter.html">Убежище</a><span>Год выхода:</span> 2026"""
        val h=WebCatalog.parseSearch(p,body).single()
        val page="""<title>Убежище (2026) смотреть онлайн фильм</title><h1>Убежище (2026)</h1><span>Год выхода:</span> 2026
        <span>Продолжительность:</span> <span>1 час 47 минут</span></div>
        <div class="frate frate-kp" data-text="КиноПоиск"><span>7.44</span>
        <div class="fplayer tabs-box"><iframe src="https://example.com/movie/2"></iframe>"""
        val option=WebCatalog.parsePage(h,page)!!
        assertEquals(107,option.runtime)
        assertEquals("7.44",option.kp)
        assertEquals(1,option.playerCount)
        assertNull(WebCatalog.parsePage(h,page.replace("онлайн фильм","онлайн сериал")))
    }
    @Test fun posterAndLandscapeShareTheDraw(){
        val poster=movie.copy(poster="poster.jpg")
        val wide=movie.copy(title="Кино",backdrop="wide.jpg",runtime="104 мин")
        val short=movie.copy(title="Лента",backdrop="short.jpg",runtime="3 мин")
        assertEquals(listOf(poster,wide),homeCandidates(listOf(poster,short,wide,movie)))
        assertEquals(poster,drawNext(homeCandidates(listOf(poster,wide)),listOf(wide.drawKey),""))
        assertEquals(listOf(short),homeCandidates(listOf(short)))
    }
    @Test fun noRepeats(){
        val data=(0..155).map{movie.copy(id="$it",title="Название $it")}
        val seen=mutableListOf<String>()
        repeat(data.size){
            val next=drawNext(data+data[0].copy(id="extra"),seen,seen.firstOrNull().orEmpty())!!
            assertFalse(next.drawKey in seen)
            seen.add(0,next.drawKey)
        }
        assertNotEquals(seen[0],drawNext(data,seen,seen[0])!!.drawKey)
        assertNull(drawNext(emptyList(),seen,""))
        assertEquals(movie,drawNext(listOf(movie),seen,movie.drawKey))
    }
    @Test fun bundledCharts(){
        val root=JSONObject(File("src/main/assets/charts.json").readText())
        for(chart in Chart.entries){
            val rows=Charts.decode(chart,root.getJSONArray(chart.key))
            assertEquals(chart.limit,rows.size)
            assertEquals((1..chart.limit).toList(),rows.map{it.number})
            assertTrue(rows.all{(it.movie.kind=="Сериал")==(chart==Chart.TV)})
        }
    }
}
class HorizonCoverageTest{
    @Test fun dataset(){
        val folder=System.getenv("HORIZON_DATA")?:return
        val input=File(folder,"batch")
        val items=JSONArray(File(input,"list").readText())
        val result=JSONArray()
        repeat(items.length()){i->
            val row=items.getJSONArray(i)
            val e=Atlas.localized(CinemaEntry("x",row.getString(0),year=row.getString(1),kind=if(i==2||i in 10..19)"Сериал" else "Фильм"))
            val report=JSONObject().put("id",i).put("name",e.title).put("year",e.year)
            for(p in WebProvider.entries){
                val file=File(input,p.domain+i)
                if(!file.exists())continue
                val hits=WebCatalog.parseSearch(p,file.readText()).map{if(p==WebProvider.MEDIA)it.copy(series=e.kind=="Сериал")else it}
                val hit=WebCatalog.select(e,hits)?:continue
                val page=File(input,p.domain+i+"p")
                val opt=if(page.exists())WebCatalog.parsePage(hit,page.readText())else null
                report.put(p.domain,opt!=null&&opt.playerCount>0&&WebCatalog.originalAgrees(e,opt))
            }
            result.put(report)
        }
        File(folder,"coverage.json").writeText(result.toString())
        for(c in Chart.entries){
            val data=File(folder,c.key+"1")
            val rows=Charts.decode(c,JSONArray(Charts.parsePage(data.readText())))
            assertEquals(if(c==Chart.IMDB)250 else 100,rows.size)
        }
    }
}
