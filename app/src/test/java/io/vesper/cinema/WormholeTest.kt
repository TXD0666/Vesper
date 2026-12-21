package io.vesper.cinema
import org.junit.Test
import org.junit.Assert.*
class WormholeTest{
    @Test fun duration(){
        assertEquals(169,minutes15("2 ч 49 мин"))
        assertEquals(110,minutes15("110 мин"))
        assertEquals(0,minutes15(""))
    }
    @Test fun memory(){
        assertEquals(0L,rewind15(280000,5))
        assertEquals(60000L,rewind15(960000,15))
        assertEquals(0L,rewind15(300000,-1))
    }
    @Test fun archive(){
        val seen=mutableSetOf<Int>()
        repeat(32){val n=next15(seen,19);if(it<8)assertEquals(2,n/8);assertTrue(seen.add(n))}
        assertEquals(32,seen.size)
        assertTrue(next15(seen,0) in 24..31)
    }
    @Test fun scope(){
        val s=profile15("[Interface]\r\nExcludedApplications=org.example\nIncludedApplications = com.test\n[Peer]\nAllowedIPs=0.0.0.0/0","io.vesper.cinema.tv")
        assertFalse(s.contains("example"))
        assertFalse(s.contains("com.test"))
        assertTrue(s.contains("IncludedApplications = io.vesper.cinema.tv"))
        assertTrue(s.contains("AllowedIPs=0.0.0.0/0"))
        assertTrue(runCatching{profile15("[Interface]\n[Interface]","a")}.isFailure)
    }
    @Test fun health(){
        val p=WebProvider.LORD
        try{
            Playback15.event(p,false,10)
            assertEquals(-1,Playback15.score(p,20))
            Playback15.event(p,true,30)
            assertEquals(3,Playback15.score(p,40))
            assertEquals(0,Playback15.score(p,901000))
        }finally{Playback15.clear()}
    }
    @Test fun night(){
        assertTrue(midnight15(CinemaEntry("d","D",genre="Драма, Триллер")))
        assertFalse(midnight15(CinemaEntry("r","R",genre="Комедия")))
    }
}
