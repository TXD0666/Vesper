package io.vesper.cinema
import org.junit.Test
import org.junit.Assert.*
import org.json.*

class TrinityTest {
    @Test fun screens(){
        assertTrue(tvLayout("auto",4,false))
        assertTrue(tvLayout("auto",1,true))
        assertFalse(tvLayout("auto",1,false))
        assertTrue(tvLayout("tv",1,false))
        assertFalse(tvLayout("tablet",4,true))
        assertFalse(Window16(1250,800,1f,"phone").tablet)
        assertTrue(Window16(550,750,1f,"tablet").tablet)
        assertFalse(Window16(390,900,1f,"tablet").tablet)
    }
    @Test fun coreUsesOneChannel(){
        fun apk(name:String)=JSONObject().put("name",name).put("id",78).put("digest","sha256:"+"d".repeat(64))
        val data=JSONArray().put(JSONObject().put("assets",JSONArray(listOf(apk("VESPER-TV-0.18.0-20.apk"),apk("VESPER-0.17.0-18.apk")))))
        assertEquals(18,parseReleases(data,false,17)?.code)
        assertNull(parseReleases(data,false,18))
    }
    @Test fun storyOrderAndRemakes(){
        val rows=listOf(CinemaEntry("0","Чужие",year="1986"),CinemaEntry("1","Alien",year="1979"),
            CinemaEntry("2","Прометей",year="2012"),CinemaEntry("3","Дюна",year="1984"),
            CinemaEntry("4","Дюна",year="2021"),CinemaEntry("5","Dune Part Two",year="2024"),
            CinemaEntry("6","Чужой",kind="Сериал"))
        val maps=universes17(rows)
        assertEquals(listOf(1,3,5),maps.getValue("Чужой").map{it.first})
        assertEquals(listOf("4","5"),maps.getValue("Дюна").map{it.second.id})
        assertTrue(universes17(rows.take(1)).isEmpty())
    }
    @Test fun rouletteDoesNotDuplicate(){
        val entries=(0..7).map{CinemaEntry("$it","Фильм $it",year="2020",poster="image")}
        val reel=reel17(entries+entries,entries.last())
        assertEquals(entries.last(),reel.last())
        assertEquals(6,reel.map{it.drawKey}.distinct().size)
        assertEquals(1,reel17(emptyList(),entries.last()).size)
    }
    @Test fun recapIgnoresEmptyPlayback(){
        val s=Session("sample","film","Фильм","BEER",0,"day","02:00",watched=54000,finished=true)
        val facts=recap17(listOf(s,s.copy(time="05:59"),s.copy(time="06:00",evening="d2"),s.copy(watched=0,evening="d3")))
        assertEquals(1,facts.finished)
        assertEquals(2,facts.evenings)
        assertEquals(1,facts.nights)
        assertEquals(108000L,facts.marathon)
        assertEquals(162000L,facts.watched)
        assertEquals(Mood.BEER,facts.mood)
        assertNull(recap17(emptyList()).mood)
    }
}
