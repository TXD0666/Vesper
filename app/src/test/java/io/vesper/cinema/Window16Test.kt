package io.vesper.cinema
import org.junit.Assert.*
import org.junit.Test

class Window16Test {
    @Test fun compact(){
        for(w in listOf(Window16(392,849,1f),Window16(599,1000,1f),Window16(850,390,1f))){
            assertFalse(w.tablet);assertFalse(w.split);assertEquals(3,w.posters)
        }
    }
    @Test fun portrait(){
        val w=Window16(800,1280,1f)
        assertTrue(w.tablet);assertFalse(w.split);assertEquals(2,w.modes);assertEquals(4,w.posters)
    }
    @Test fun landscape(){
        val w=Window16(1280,800,1f)
        assertTrue(w.split);assertEquals(4,w.modes);assertEquals(7,w.posters)
        assertEquals(2,Window16(1024,768,1.4f).modes)
        assertFalse(w.copy(scale=1.6f).split)
    }
}
