package io.vesper.cinema
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ServersTest {
 @Test fun jellyfin(){
    val s=NexusSource("Home","https://example.org/jelly/","jellyfin","secret")
    val rows=JSONObject("""{"Items":[{"Id":"ad-123","Name":"Title","ProductionYear":2020},{"Id":"../","Name":"Unexpected"}]}""")
    val entry=MediaServers.parse(s,rows).single()
    assertEquals("2020",entry.year)
    assertEquals("https://example.org/jelly/Videos/ad-123/stream?static=true",entry.streams.single())
 }
 @Test fun plex(){
    val s=NexusSource("Home","https://example.org","plex","secret")
    val rows=JSONObject("""{"MediaContainer":{"Metadata":[{"ratingKey":"7","title":"Title","Media":[{"Part":[{"key":"/library/parts/123/456/file.mp4"}]}]}]}}""")
    assertEquals("https://example.org/library/parts/123/456/file.mp4",MediaServers.parse(s,rows).single().streams.single())
    val unsafe=JSONObject(rows.toString().replace("/library/parts/","https://other.invalid/"))
    assertTrue(MediaServers.parse(s,unsafe).isEmpty())
 }
}
