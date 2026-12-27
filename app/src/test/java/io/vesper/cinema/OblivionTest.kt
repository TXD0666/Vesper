package io.vesper.cinema

import org.json.JSONObject
import org.junit.Test
import org.junit.Assert.*
import java.util.TimeZone

class OblivionTest {
    private val first=RebornIndex.featured.first()
    private val sample=Session("abc","film","Фильм","BEER",1000,"2026-03-20","22:23")
    @Test fun categoriesContainMovies(){
        for(m in Mood.entries){
            val list=(Premiere.all+RebornIndex.featured).filter(m::accepts)
            assertTrue(m.title,list.size>=3)
            assertFalse(m.accepts(first.copy(kind="Сериал")))
        }
        assertTrue(Mood.OBLIVION.accepts(first))
        assertFalse(Mood.VODKA.accepts(first))
    }
    @Test fun lastChoiceIsAvoided(){
        val e=RebornIndex.featured.take(4)
        val seen=e.drop(1).take(2).map{it.id}
        assertEquals(e.last(),choices(e,seen,e.first().id).first())
        assertEquals(e[2],choices(e.take(3),seen,e.first().id).first())
        assertEquals(e.first(),choices(e.take(1),seen,e.first().id).single())
    }
    @Test fun filmMergesAcrossLanguages(){
        val a=first.copy(id="other",title="Interstellar",popularity=4.2,overview="A".repeat(900))
        val rows=mergeCatalog(listOf(first,a,a.copy(id="series",kind="Сериал")))
        assertEquals(2,rows.size)
        assertTrue(rows.first().overview.russian())
        assertEquals(4.2,rows.first().popularity,.01)
        assertEquals("Интерстеллар",Atlas.localized(a).title)
        assertEquals("Фантастика, Комедия",ruGenres("Sci-Fi, Comedy"))
    }
    @Test fun freshAndOld(){
        val a=first.copy(id="a",released="2014-11-06",popularity=.3)
        val b=first.copy(id="b",released="2014-03-14",popularity=.6)
        val rows=listOf(a,b,first.copy(id="c",year=""))
        assertEquals(b,ShelfFilter().apply(rows,emptySet()).first())
        assertEquals(a,ShelfFilter(sort="Сначала новые").apply(rows,emptySet()).first())
        assertEquals(b,ShelfFilter(sort="Сначала старые").apply(rows,emptySet()).first())
        assertEquals(listOf(a),ShelfFilter(from="2014",to="2014",genre="Фантастика",unwatched=true).apply(rows,setOf("b")))
        assertTrue(ShelfFilter(playable=true).apply(rows,emptySet()).isEmpty())
    }
    @Test fun realTime(){
        val clock=WatchClock()
        assertEquals(0L,clock.update(true,900))
        assertEquals(10L,clock.update(true,910))
        assertEquals(100L,clock.update(false,1000))
        assertEquals(100L,clock.update(false,4000))
        assertEquals(100L,clock.update(true,9000))
        assertEquals(230L,clock.update(false,9130))
    }
    @Test fun afterMidnight(){
        val zone=TimeZone.getTimeZone("GMT+03:00")
        assertEquals("1969-12-31",eveningDate(0,zone))
        assertEquals("03:00",clockAt(0,zone))
        assertEquals("1969-12-31",eveningDate(10799999,zone))
        assertEquals("1970-01-01",eveningDate(10800000,zone))
    }
    @Test fun punchlines(){
        val second=sample.copy(filmId="b",mood="VODKA")
        val third=sample.copy(filmId="c",mood="OBLIVION",position=900,duration=1000)
        assertTrue("культурно" in commentary(sample,emptyList()))
        assertTrue("свидетелей" in commentary(second,listOf(sample)))
        assertTrue("астрал" in commentary(third,listOf(sample,second)))
        assertTrue("уже видели" in commentary(third,listOf(third)))
        assertEquals(90,third.progress)
        assertEquals(100,third.copy(finished=true).progress)
        assertEquals(third,Session.from(JSONObject(third.toJson())))
    }
    @Test fun rejectWebPages(){
        assertFalse(mediaSignature("<!doctype html><title>Login</title>".toByteArray(),"video/mp4"))
        assertFalse(mediaSignature("a".repeat(120).toByteArray(),"video/mp4"))
        assertFalse(mediaSignature("#EXTM3U\n#EXTINF:90,Test".toByteArray(),""))
        assertTrue(mediaSignature("#EXTM3U\n#EXT-X-TARGETDURATION:5".toByteArray(),""))
        assertTrue(mediaSignature("0000ftypisom".toByteArray(),"application/octet-stream"))
        assertTrue(mediaSignature(byteArrayOf(26,69,-33,-93,0,0,0,0),"video/webm"))
        assertTrue(mediaSignature("<?xml version='1.0'?><MPD type='static'>".toByteArray(),""))
    }
    @Test fun onlyOfficialFrames(){
        assertTrue(officialEmbed("https://vk.com/video_ext.php?oid=-55&id=120"))
        assertTrue(officialEmbed("https://rutube.ru/play/embed/1a7baf7b3eb80925774b0174b1e2c0f9/"))
        assertTrue(officialEmbed("https://www.youtube.com/embed/A-Wr3eyEoLo"))
        assertFalse(officialEmbed("https://vk.com.evil.example/video_ext.php?oid=-55&id=120"))
        assertFalse(officialEmbed("https://vk.com/video_ext.php?oid=-55&id=120&other=1"))
    }
    @Test fun russianPlot(){
        val o=JSONObject("""{"type":"standard","title":"Интерстеллар","extract":"Фильм 2014 года","content_urls":{"desktop":{"page":"https://ru.wikipedia.org/wiki/Interstellar"}}}""")
        assertNotNull(Atlas.parseWiki(first,o))
        assertNull(Atlas.parseWiki(first.copy(year="2015"),o))
        assertNull(Atlas.parseWiki(first.copy(kind="Сериал"),o))
        assertNull(Atlas.parseWiki(first.copy(title="Звезда"),o))
    }
}
