package io.vesper.cinema
import org.json.JSONObject
import org.junit.Test
import org.junit.Assert.*

class PublicCinemaTest {
    private val movie=CinemaEntry("mos-test","Солярис",year="1972",page="https://www.mosfilm.ru/cinema/films/solyaris/")
    private val head="""<h1>Солярис</h1>Дата выхода:</span><span>1972</span>"""
    @Test fun noTrailerAsMovie(){
        val html=head+"""<div id="modal-trailer-1"><iframe data-src="https://www.youtube.com/embed/01234567890"></iframe></div>"""
        val info=PublicCinema.parseMovie(movie,html)!!
        assertFalse(info.hasOption)
        assertTrue(info.trailer.endsWith("01234567890"))
    }
    @Test fun restrictVideoHosts(){
        val html=head+"""<div id="modal-movie-1"><div data-tab-src="https://vk.com/video_ext.php?oid=-55&amp;id=120"></div><div data-tab-src="https://evil.invalid/embed/01234567890"></div>"""
        assertEquals(listOf(movie.page,"https://vk.com/video-55_120"),PublicCinema.parseMovie(movie,html)!!.places.map{it.url})
        assertNull(PublicCinema.parseMovie(movie.copy(year="2002"),html))
    }
    private val item="""{"metadata":{"title":"Solaris","year":1972,"mediatype":"movies","identifier":"movie","licenseurl":"https://creativecommons.org/publicdomain/mark/1.0/"},"files":[{"name":"Movie Trailer.mp4","length":6100},{"name":"clip.mp4","length":120},{"name":"Movie Film.mp4","length":6100}]}"""
    private fun archive(raw:String)=PublicCinema.parseArchive(movie.copy(original="Solaris"),"movie",JSONObject(raw))
    @Test fun openFeatureOnly(){
        assertEquals(listOf("https://archive.org/download/movie/Movie%20Film.mp4"),archive(item)!!.streams)
        assertNull(archive(item.replace("1972","2002")))
        assertNull(archive(item.replace("creativecommons.org","example.org")))
        assertNull(archive(item.replace("6100","180")))
    }
    @Test fun mergeKeepsOriginalId(){
        val merged=movie.enrich(movie.copy(id="other",places=listOf(Destination("Studio",movie.page))))
        assertTrue(merged.hasOption)
        assertEquals("mos-test",merged.id)
        assertFalse(sameWork(movie,merged.copy(id="x",year="2002")))
    }
    @Test fun seeds(){
        assertEquals(60,Premiere.all.distinctBy{it.id}.size)
        assertEquals(49,Premiere.all.count{it.streams.isNotEmpty()})
        assertTrue(Premiere.all.flatMap{it.streams}.all{it.startsWith("https://")})
    }
}
