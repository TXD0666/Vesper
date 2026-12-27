package io.vesper.cinema
import org.junit.Test
import org.junit.Assert.*
class OnlineTest {
 @org.junit.Before fun configured(){org.junit.Assume.assumeTrue(System.getenv("VESPER_LIVE_TESTS")=="1")}
 @Test fun search(){
    val row=PublicCinema.catalog("Начало").first{it.year=="2010"&&it.original=="Inception"}
    val e=PublicCinema.profile(row)!!
    assertTrue(e.people.contains("Christopher Nolan"))
    assertTrue(e.trailer.isNotBlank())
 }
 @Test fun studio(){
    val e=PublicCinema.studio(Premiere.mos.first())!!
    assertTrue(e.places.any{it.name=="VK Видео"})
    assertTrue(e.places.any{it.name=="RUTUBE"})
    assertTrue(e.places.none{it.url==e.trailer})
 }
 @Test fun rhs(){
    assertTrue(PublicCinema.voice(false).count{it.places.isNotEmpty()}>=5)
 }
 @Test fun archive(){
    val e=PublicCinema.archive(Premiere.archive.first())
    assertNotNull(e)
 }
}
