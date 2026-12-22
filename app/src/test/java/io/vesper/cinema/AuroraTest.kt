package io.vesper.cinema
import org.junit.*
import org.junit.Assert.*
import org.json.*
import java.net.*
import java.io.*
import java.util.concurrent.*
import javax.net.ssl.*

class AuroraTest{
    @Test fun pulseSeparatesNetworkAndCatalog(){
        val provider=WebProvider.LORD
        for(error in listOf(UnknownHostException(),SSLHandshakeException("bad"),SocketTimeoutException(),EOFException(),SocketException(),IllegalArgumentException("HTTP 403"))){
            val reason=netReason(error)
            assertTrue(reason,connectionIssue(reason))
            assertTrue(pulseSummary(listOf(CheckResult(provider,reason))).contains("сеть"))
        }
        assertEquals("Видео не найдено",pulseSummary(listOf(CheckResult(provider,"Нет точного совпадения"))))
        assertTrue(netReason(IOException(UnknownHostException())).startsWith("DNS"))
        assertTrue(netReason(SSLHandshakeException("https://private")).contains("TLS"))
        assertFalse(netReason(IOException("secret")).contains("secret"))
    }
    @Test fun testChannelRequiresOptInAndHash(){
        val row=JSONObject().put("prerelease",true).put("assets",JSONArray().put(JSONObject()
            .put("name","VESPER-TV-0.3.0-3.apk").put("id",234).put("digest","sha256:"+"b".repeat(64)).put("size",14561234)))
        val data=JSONArray().put(row)
        assertNull(parseReleases(data,true,2))
        assertNull(parseReleases(data,false,1,true))
        assertEquals(14561234L,parseReleases(data,true,2,true)?.bytes)
        assertNull(parseReleases(data,true,3,true))
        row.put("draft",true)
        assertNull(parseReleases(data,true,2,true))
    }
    @Test fun webMenuIsNotAudio(){
        val row=JSONObject().put("duration",1800000).put("position",1000).put("height",720)
            .put("tracks",JSONArray().put(JSONObject().put("key","Качество").put("index",1).put("items",JSONArray(listOf("Авто","720p")))))
        val v=CinemaState.from(row)!!
        assertEquals("Качество",v.menus.single().label)
        assertEquals(720,v.height)
    }
    private fun relay(correct:Boolean,domain:String){
        val key="0123456789abcdef".repeat(2)
        val packet=ByteArray(256000){(it*33).toByte()}
        val executor=Executors.newSingleThreadExecutor()
        try{
            ServerSocket(0,1,InetAddress.getLoopbackAddress()).use{server->
                server.soTimeout=4000
                val result=executor.submit<Boolean>{
                    server.accept().use{s->
                        s.soTimeout=4500
                        val wire=try{RelayWire.connect(s.getInputStream(),s.getOutputStream(),key,false,domain)}
                            catch(e:IllegalArgumentException){return@submit false}
                        repeat(4){
                            val (tag,row)=wire.read()
                            assertEquals(2,tag);assertArrayEquals(packet,row)
                            wire.write(4,"toggle".toByteArray())
                        }
                        true
                    }
                }
                Socket(InetAddress.getLoopbackAddress(),server.localPort).use{s->
                    s.soTimeout=4500
                    val wire=runCatching{RelayWire.connect(s.getInputStream(),s.getOutputStream(),if(correct)key else "f".repeat(32),true,"mirror")}.getOrNull()
                    if(correct&&domain=="mirror"){
                        assertNotNull(wire)
                        repeat(4){
                            wire!!.write(2,packet)
                            val (tag,row)=wire.read();assertEquals(4,tag);assertEquals("toggle",String(row))
                        }
                    }else assertNull(wire)
                    assertEquals(correct&&domain=="mirror",result.get(6,TimeUnit.SECONDS))
                }
            }
        }finally{executor.shutdownNow()}
    }
    @Test fun duplexVideoAndRemote()=relay(true,"mirror")
    @Test fun invalidPairRejected()=relay(false,"mirror")
    @Test fun noCrossProtocolUse()=relay(true,"control")
}
