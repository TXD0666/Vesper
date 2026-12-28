package io.vesper.cinema
import org.junit.Assert.*
import org.junit.Test

class Continuum23Test{
    @Test fun fullNotes(){
        val text="## О выпуске\r\n"+"- **экран**\n".repeat(150)+"[Конец](https://github.com/TXD0666/Vesper/releases)"
        val formatted=notes23(text)
        assertTrue(formatted.startsWith("О выпуске\n•  экран"))
        assertTrue(formatted.endsWith("Конец"))
        assertEquals(150,formatted.count{it=='•'})
    }
    @Test fun resumedSpeedUsesOnlyNewBytes(){
        val m=TransferMeter23(0,600000)
        assertNull(m.sample(600000,1000000,0)!!.seconds)
        assertNull(m.sample(620000,1000000,200))
        val next=m.sample(700000,1000000,500)!!
        assertEquals(200000L,next.speed)
        assertEquals(2L,next.seconds)
        assertEquals(.7f,next.ratio,.001f)
        assertEquals("Проверяем файл…",m.sample(1000000,1000000,600)!!.label())
    }
    @Test fun respectsHardwareAndPower(){
        for(hz in listOf(90f,120f,144f,165f)){
            val modes=listOf(60f,hz,Float.NaN)
            assertEquals(hz,preferred23(modes,true,false),0f)
            assertEquals(60f,preferred23(modes,true,true),0f)
            assertEquals(0f,preferred23(modes,false,false),0f)
        }
        assertEquals(0f,preferred23(listOf(60f),true,false),0f)
        assertEquals(120f,preferred23(listOf(60f,120f),false,false,23.976f),0f)
        assertEquals(0f,preferred23(listOf(60f,90f),false,false,24f),0f)
    }
    @Test fun waitsForStableCadenceAndResetsAfterSeek(){
        val c=Cadence23()
        fun sample(i:Int)=CinemaState(pos=i*500L,playing=true,ready=true,frames=i*12)
        for(i in 0..11)assertEquals(0f,c.sample(sample(i)),0f)
        assertEquals(24f,c.sample(sample(12)),0f)
        assertEquals(0f,c.sample(sample(13).copy(seeking=true)),0f)
        assertEquals(0f,c.sample(sample(14)),0f)
    }
    @Test fun localProbePauseExpires(){
        val h=ProbeHistory23()
        val p=WebProvider.LORD
        val e=CheckResult(p,"HTTP 403")
        h.record("a",e,0)
        assertFalse(h.paused("a",p,1))
        h.record("a",e,200)
        assertTrue(h.paused("a",p,300))
        assertFalse(h.paused("b",p,300))
        assertFalse(h.paused("a",p,60200))
        h.record("a",CheckResult(p,"Другой год"),400)
        assertFalse(h.paused("a",p,500))
    }
    @Test fun prefetchIsBounded(){
        assertEquals(listOf(3,4,5),upcoming23(2,7))
        assertEquals(listOf(1,0),upcoming23(2,7,true))
        assertTrue(upcoming23(6,7).isEmpty())
    }
    @Test fun bufferLimits(){
        for(low in listOf(true,false))for(metered in listOf(true,false))
            for(local in listOf(true,false))for(kbps in listOf(0,3000,5000,35000)){
                val profile=buffer23(local,metered,kbps,low)
                assertTrue(profile.start in 1..profile.resume&&profile.resume<=profile.min&&profile.min<=profile.max)
                if(low)assertTrue(profile.max<=30000)
            }
    }
}
