package io.vesper.cinema
import org.junit.Test
import org.junit.Assert.*
import java.io.File
import org.json.JSONObject
class SnapshotTest {
 @org.junit.Before fun configured(){org.junit.Assume.assumeTrue(System.getenv("VESPER_SNAPSHOTS")!=null)}
 fun data(s:String)=File(System.getenv("VESPER_SNAPSHOTS"),s).readText()
 
 @Test fun mos(){
    val entries=PublicCinema.parseStudio(data("ms"))
    assertEquals("Солярис",entries.first().title)
    val ids=listOf("mos1","mb","mc","ma","mg","me","mf1","md","mi","mh","mj")
    ids.forEachIndexed{i,id->
        val e=PublicCinema.parseMovie(Premiere.mos[i],data(id))!!
        println(id+" "+e.places.map{it.name})
        assertTrue(e.places.isNotEmpty())
        if(id=="mos1")assertEquals(4,e.places.size)
    }
 }
 @Test fun red(){
    for(s in listOf("free","free2")){
       val items=PublicCinema.parseVoice(data(s),s=="free2")
       println(s+" "+items.size)
       assertTrue(items.size>5)
    }
 }
 @Test fun archive(){
    val e=PublicCinema.parseArchive(Premiere.archive.first(),"TheGeneral1926",JSONObject(data("ia3")))
    assertTrue(e!!.streams.isNotEmpty())
 }
}
