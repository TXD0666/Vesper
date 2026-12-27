package io.vesper.cinema

import org.junit.Test
import org.junit.Assert.*

class OnlineOblivionTest {
    @org.junit.Before fun configured(){org.junit.Assume.assumeTrue(System.getenv("VESPER_LIVE_TESTS")=="1")}
    @Test fun paged(){
        val first=PublicCinema.browse("movie","Comedy",0)
        val next=PublicCinema.browse("movie","Comedy",50)
        assertTrue(first.any{it.genre.contains("Комедия")&&it.popularity>0})
        assertTrue(next.any{movie->first.none{it.id==movie.id}})
    }
    @Test fun russian(){
        val copy=RebornIndex.featured.first().copy(overview="")
        val entry=Atlas.wiki(copy)!!
        assertTrue(entry.overview.russian())
        assertTrue(entry.infoUrl.startsWith("https://ru.wikipedia.org/wiki/"))
    }
    @Test fun pages(){
        assertTrue(PublicCinema.voice(false).size>20)
        assertTrue(PublicCinema.voice(true).size>20)
        assertTrue(PublicCinema.studioList().any{it.genre.isNotBlank()})
        assertTrue(PublicCinema.studio(Premiere.mos.first())!!.places.any{officialEmbed(it.embed)})
    }
    @Test fun actualMedia(){
        assertTrue(Premiere.all.none{it.id.startsWith("open-")})
        assertFalse(CinemaCatalog.checkMedia("https://www.mosfilm.ru/cinema/films/"))
    }
}
