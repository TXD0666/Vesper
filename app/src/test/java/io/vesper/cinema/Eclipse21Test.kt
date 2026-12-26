package io.vesper.cinema

import org.junit.Assert.*
import org.junit.Test

class Eclipse21Test {
    private val levels=ControlList("Качество",listOf("480p","720p","1080p"),2)
    private val frame=CinemaState(7500L,6022000L,true,listOf(levels, ControlList("Звук",listOf("Дубляж"),0)),530,ready=true,width=1272,buffer=2)
    private val change=Quality191("1080p",500)
    @Test fun earlySelectionShortBuffer(){
        assertFalse(change.received(frame))
        assertNull(change.reselect21(frame,3400,false))
        val retry=change.reselect21(frame,4500,false)!!
        assertEquals(7500L,retry.pos)
        assertEquals("Дубляж",retry.voice)
        assertTrue(change.reselect21(frame.copy(playing=false),4900,false)!!.paused)
        assertNull(change.reselect21(frame.copy(qualityApi=true),4900,false))
        assertNotNull(change.reselect21(frame.copy(qualityApi=true),9000,false))
        assertNotNull(change.reselect21(frame.copy(buffer=33),2500,false))
    }
    @Test fun noRetryForEpisodesOrCorrectVideo(){
        assertNull(change.reselect21(frame,5500,true))
        assertNull(change.reselect21(frame.copy(width=1920,height=800),5500,false))
        assertNull(change.reselect21(frame.copy(pos=frame.duration-1),5500,false))
        assertNull(change.reselect21(frame.copy(seeking=true),5500,false))
        assertNull(change.reselect21(frame.copy(error=2),5500,false))
        assertNull(change.reselect21(frame,30000,false))
        assertNull(Quality191("Авто",500).reselect21(frame,5000,false))
        assertNull(change.reselect21(frame.copy(menus=listOf(levels.copy(titles=listOf("1080p"),current=0))),5000,false))
    }
    @Test fun measurements(){
        for((i,dim) in listOf(864 to 360,1272 to 530,1920 to 800).withIndex()){
            val s=frame.copy(width=dim.first,height=dim.second,menus=listOf(levels.copy(current=i)))
            assertEquals(i,s.confirmed192(s.menus.first()))
            for(j in levels.titles.indices)assertEquals(i==j,Quality191(levels.titles[j],0).received(s))
        }
    }
    @Test fun navigation(){
        val keys=DeckKeys21()
        var name=""
        fun key(code:Int,repeated:Boolean=false)=keys.key(code,repeated){name=it}
        assertFalse(key(22))
        assertTrue(key(20))
        repeat(3){assertTrue(key(22))}
        assertTrue(key(23,true))
        assertEquals("",name)
        assertTrue(key(23))
        assertEquals("Качество",name)
        assertFalse(key(21))
        key(20)
        repeat(12){key(22)}
        assertEquals(tvActions21.lastIndex,keys.selected)
        key(4)
        assertEquals(-1,keys.selected)
    }
    @Test fun localEvidence(){
        val p=WebProvider.SE
        val movie=WebOption(WebHit(p,"Фильм","2014",false,p.base+"/123-film.html"),emptyList(),1)
        val page=movie.hit.page
        val net="test21"
        Routes20.observed(net,page,true,100)
        assertEquals(true,Routes20.played(net,page,500))
        assertNull(Routes20.played("wifi",page,500))
        assertNull(Routes20.played(net,page.replace("123","124"),500))
        assertNull(Routes20.played(net,page,900200))
        assertTrue(Routes20.priority(net,movie,"",500)>5)
        Routes20.observed(net,page,false,2000)
        assertTrue(Routes20.priority(net,movie,p.key,2500)<0)
        assertNull(Routes20.played(net,page,124000))
    }
    @Test fun jitterDoesNotRedateVideo(){
        val clock=PresentationClock21()
        assertEquals(250L,clock.frame(10000000L,250L))
        assertEquals(290L,clock.frame(10040000L,430L))
        assertEquals(330L,clock.frame(10080000L,431L))
        assertEquals(450L,clock.frame(8000000L,450L))
        assertEquals(2000L,clock.frame(8040000L,2000L))
    }
    @Test fun audioHandlesPartialBlocks(){
        val clock=PcmClock21()
        assertEquals(80L,clock.frame(3840,100))
        assertEquals(100L,clock.frame(1920,200))
        assertEquals(110L,clock.frame(1920,201))
        assertEquals(120L,clock.frame(3840,207))
        assertEquals(620L,clock.frame(3840,640))
    }
    @Test fun cleanPicks(){
        val sample=CinemaEntry("21","Пример",year="2014",genre="Драма",rating="7.5")
        val rules=Taste191(date="2026-03-01")
        assertTrue(rules.accepts(sample))
        for(tag in listOf("non-fiction","concert film","animated series","docu-series","reality tv","детский мультсериал"))
            assertFalse(tag,rules.accepts(sample.copy(genre="Драма, "+tag)))
    }
    @Test fun localIdIsNotImdb(){
        val d=Russian191("tt1\t2020\t0\tHome\tДом".reader().buffered())
        assertEquals("Дом",d.translate(CinemaEntry("cin-55","Home",year="2020")).title)
        assertEquals("Home",d.translate(CinemaEntry("cin-tt2","Home",year="2020")).title)
    }
}
