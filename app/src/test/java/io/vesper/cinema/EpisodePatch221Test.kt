package io.vesper.cinema

import org.junit.Assert.*
import org.junit.Test
import org.junit.Assume
import kotlinx.coroutines.*

class EpisodePatch221Test {
    private val first=Part22(1,1)
    private val second=Part22(1,2)
    private val frame=CinemaState(pos=560,duration=3317400,playing=true,ready=true,width=864,height=486)
    private val pages=listOf(WebProvider.LORD,WebProvider.MEDIA,WebProvider.SE,WebProvider.LA).map{it.base+"/123-orbit.html"}

    @Test fun rememberPadded480OnlyWithMatchingWidthAndSelection(){
        val q=ControlList("Качество",listOf("720p","480p"),1)
        val actual=frame.copy(menus=listOf(q))
        assertEquals(1,actual.confirmed192(q))
        assertEquals(-1,frame.confirmed192(q))
        assertEquals(-1,actual.copy(width=1280).confirmed192(q))
        assertEquals(-1,actual.copy(height=530).confirmed192(q))
        val other=q.copy(current=0)
        assertEquals(-1,actual.copy(menus=listOf(other)).confirmed192(other))
        assertEquals(-1,actual.copy(menus=listOf(other)).confirmed192(q))
    }
    @Test fun neverOpenSiteAsBackup(){
        val prefs=NexusPrefs()
        assertEquals(2,backup221(pages,pages[0],setOf(pages[0]),prefs))
        assertEquals(3,backup221(pages,pages[2],setOf(pages[0]),prefs))
        assertNull(backup221(pages,pages[3],setOf(pages[0],pages[2]),prefs))
        assertNull(backup221(pages,pages[0],emptySet(),prefs.copy(fallback=false)))
        assertNull(backup221(pages,pages[0],emptySet(),prefs.copy(enabled=listOf(WebProvider.MEDIA,WebProvider.LORD))))
        assertNull(backup221(listOf("https://example.org/1-x.html"),pages[0],emptySet(),prefs))
    }
    @Test fun advancingExactEpisode(){
        val proof=EpisodeProof221(second)
        assertFalse(proof.accept(first,frame))
        assertFalse(proof.accept(null,frame))
        assertFalse(proof.accept(second,frame))
        assertFalse(proof.accept(second,frame))
        assertTrue(proof.accept(second,frame.copy(pos=1100)))
    }
    @Test fun stalePlaybackAndSeekingCannotConfirm(){
        for(bad in listOf(frame.copy(width=0),frame.copy(height=0),frame.copy(seeking=true),
            frame.copy(ready=false),frame.copy(error=2),frame.copy(playing=false),
            frame.copy(ended=true),frame.copy(pos=frame.duration-250))){
            val p=EpisodeProof221(second)
            assertFalse(p.accept(second,bad))
            assertFalse(p.accept(second,frame.copy(pos=950)))
        }
        val p=EpisodeProof221(second)
        assertFalse(p.accept(second,frame))
        assertFalse(p.accept(second,frame.copy(pos=82000L)))
        assertFalse(p.accept(second,frame.copy(pos=82500L,duration=3697200)))
    }
    @Test fun creditsRemainManual(){
        assertEquals("Пропустить титры",skipTitle222("credits"))
        assertEquals("Пропустить повтор",skipTitle222("recap"))
        assertEquals("Пропустить интро",skipTitle222("intro"))
        assertEquals("",skipTitle222("unknown"))
        assertFalse(autoIntro221(true,"credits",true,false))
        assertFalse(autoIntro221(false,"credits",true,false))
    }
    @Test fun introCheck(){
        val sent=IntroCheck221(51000,700,2f)
        assertEquals(JumpStatus221.WAIT,sent.read(53000,1700))
        assertEquals(JumpStatus221.UNCHANGED,sent.read(59000,4700))
        assertEquals(JumpStatus221.MOVED,sent.read(109000,1200))
        assertFalse(autoIntro221(false,"intro",true,false))
        assertFalse(autoIntro221(true,"recap",true,false))
        assertFalse(autoIntro221(true,"intro",false,false))
        assertFalse(autoIntro221(true,"intro",true,true))
        assertTrue(autoIntro221(true,"intro",true,false))
    }
    @Test fun fromEndingToNextSeason(){
        val last=Grid22(Part22(1,10),mapOf(1 to (1..10).toList()),true)
        val rows=listOf(Chapter22(Part22(2,1)))
        val end=frame.copy(pos=frame.duration-450)
        assertEquals(End22.ADVANCE,endAction22(end,false,true))
        assertEquals(End22.PAUSE,endAction22(end,true,true))
        assertEquals(End22.WAIT,endAction22(end,false,false))
        assertEquals(Part22(2,1),last.step(true,rows))
        assertEquals(Part22(2,1),last.copy(groups=last.groups+(2 to emptyList())).step(true))
    }
    @Test fun liveGameOfThrones(){
        Assume.assumeTrue(System.getenv("VESPER_LIVE_TESTS")=="1")
        val show=CinemaEntry("cin-tt0944947","Игра престолов","Game of Thrones","2011","Сериал",imdb="tt0944947")
        val rows=Directory22.load(show)
        println("EP221 catalogue "+rows.size+" episodes / "+rows.distinctBy{it.part.season}.size+" seasons")
        assertTrue(rows.any{it.part==Part22(8,6)})
        runBlocking{
            val results=WebProvider.entries.filter{it.eclipse}.map{async{WebCatalog.find(it,show,true)}}.awaitAll()
            println("EP221 sources "+results.joinToString{it.provider.label+" "+it.status})
            assertTrue(results.any{it.option?.hit?.series==true})
            assertTrue(results.all{it.option==null||it.option.hit.series})
        }
    }
}
