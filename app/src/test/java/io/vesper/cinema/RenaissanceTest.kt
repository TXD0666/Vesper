package io.vesper.cinema
import org.junit.Test
import org.junit.Assert.*
import org.json.*

class RenaissanceTest {
    private val entries=(1..60).map{CinemaEntry("e$it","Movie $it",year="2022",poster="p$it",
        genre=if(it<=30)"Драма" else "Боевик",rating="7.5")}
    private fun oracle(day:Int=1,less:List<CinemaEntry> = emptyList(),stars:Int=5) =
        oracle19(entries,entries,emptyList(),emptyList(),emptyList(),emptyList(),less,
            {if(it==entries.first().stamp)stars else -1},day)

    @Test fun repeatableAndFresh(){
        assertEquals(oracle(),oracle())
        assertNotEquals(oracle().feed,oracle(2).feed)
        assertTrue(oracle().feed.none{it==entries.first()})
        assertEquals(59,oracle().feed.distinctBy{it.stamp}.size)
        assertEquals(2,oracle().feed.take(10).count{it.genre=="Боевик"})
        assertTrue(oracle().reason.contains("Movie 1"))
        assertTrue(oracle().discover.none{it in oracle().feed.take(10)})
    }
    @Test fun dislikeBeatsHistory(){
        val o=oracle(less=listOf(entries.first()))
        assertFalse(oracle(less=listOf(entries[41])).feed.contains(entries[41]))
        assertTrue(o.feed.take(4).all{it.genre=="Боевик"})
        assertFalse(oracle(stars=1).feed.contains(entries.first()))
    }
    @Test fun coldStartAndFuture(){
        val rows=entries.take(1)+entries[0].copy(id="dupe")+entries[1].copy(released="2999-01-01")
        val o=oracle19(rows,rows,emptyList(),emptyList(),emptyList(),emptyList(),emptyList(),{-1},3)
        assertEquals(entries.take(1),o.feed)
        assertTrue(o.reason.contains("рейтингу"))
        assertTrue(o.genres.isEmpty())
    }
    @Test fun finishedByCatalogId(){
        val f=Film("film","title","",catalogId=entries.first().id,lastPlayed=1)
        val session=Session("uid","film","title","",1,"2026-03-01","21:00",finished=true)
        val o=oracle19(entries,entries,listOf(f),listOf(session),emptyList(),emptyList(),emptyList(),{-1},3)
        assertEquals("Драма" to 100,o.genres.first())
        assertFalse(entries.first() in o.feed)
    }
    @Test fun hiddenSignals(){
        assertNull(secret19("42 дня"))
        assertNotNull(secret19("  rei "))
        assertTrue(clock19(java.util.Calendar.getInstance().apply{set(2026,1,1,4,4)})!!.contains("Сон"))
    }
    @Test fun core20(){
        val apk=JSONObject().put("name","VESPER-0.19.0-20.apk").put("id",170).put("digest","sha256:"+"a".repeat(64))
        val data=JSONArray().put(JSONObject().put("assets",JSONArray().put(apk)))
        assertEquals(20,parseReleases(data,false,19)?.code)
        assertNull(parseReleases(data,false,20))
    }
}
