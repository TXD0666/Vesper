package io.vesper.cinema
import org.junit.Assert.*
import org.junit.Test

class DiscoveryTest {
 @Test fun episodes(){
   assertTrue(episodeAfter("Show S01E01.mp4","Show s01e02"))
   assertFalse(episodeAfter("Show S01E01","Show S02E02"))
   assertFalse(episodeAfter("Show S01E01","Other S01E02"))
 }
 @Test fun titleYear(){
   assertEquals(Discovery("Дюна","2021",null),Discovery.parse(" Дюна 2021 "))
   assertEquals("2001: A Space Odyssey",Discovery.parse("2001: A Space Odyssey").text)
 }
 @Test fun genre(){
   assertEquals(Discovery("ДРАМА","2024",18),Discovery.parse("ДРАМА 2024"))
   assertEquals("",Discovery.parse("2024").text)
 }
 @Test fun history(){
   assertEquals(listOf("Дюна","Семь"),recentQueries(listOf("дюна","Семь")," Дюна "))
   assertEquals(12,recentQueries((100..150).map{it.toString()},"abc").size)
 }
 @Test fun progress(){
   assertFalse(resumeEligible(0,1000))
   assertFalse(resumeEligible(990,1000))
   assertTrue(resumeEligible(510,1000))
   assertTrue(resumeEligible(5,0))
 }
 @Test fun match(){
   val e=CinemaEntry("a","Ёлки",year="2010")
   val provider=e.copy(id="b",title="елки",streams=listOf("https://example.org/a"))
   assertEquals(provider.streams,CinemaCatalog.connect(e,listOf(provider)).streams)
   assertTrue(CinemaCatalog.connect(e,listOf(provider.copy(year="2011"))).streams.isEmpty())
   assertTrue(CinemaCatalog.connect(e,listOf(provider.copy(kind="Сериал"))).streams.isEmpty())
 }
}
