package io.vesper.cinema
import java.net.*
import java.nio.ByteBuffer
import java.util.concurrent.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import androidx.media3.datasource.DataSpec

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35])
@androidx.media3.common.util.UnstableApi
class StreamCheck{
    @Test fun seekAndResume(){
        val video=ByteArray(351333){((it*7+502)%251).toByte()}
        val key="9f".repeat(16)
        val worker=Executors.newSingleThreadExecutor()
        try{
            ServerSocket(0,1,InetAddress.getLoopbackAddress()).use{server->
                server.soTimeout=7500
                val result=worker.submit<Long>{
                    server.accept().use{s->
                        s.soTimeout=7500
                        val tx=RelayWire.connect(s.getInputStream(),s.getOutputStream(),key,true,"file")
                        var time=-1L
                        while(time<0){
                            val (tag,row)=tx.read()
                            when(tag){
                                11->{
                                    val i=ByteBuffer.wrap(row).long.toInt()
                                    val size=minOf(BLOCK14,video.size-i)
                                    tx.write(12,ByteBuffer.allocate(8+size).putLong((video.size-i).toLong()).put(video,i,size).array())
                                }
                                13->time=ByteBuffer.wrap(row).long
                                else->error("unexpected request")
                            }
                        }
                        time
                    }
                }
                Socket(InetAddress.getLoopbackAddress(),server.localPort).use{s->
                    s.soTimeout=7500
                    val rx=RelayWire.connect(s.getInputStream(),s.getOutputStream(),key,false,"file")
                    val session=FileSession(s,rx,Film(title="Тест",url="https://relay.invalid/film.mp4"))
                    try{
                        for(start in listOf(0,310000,1000)){
                            val src=RemoteFile(session)
                            val size=src.open(DataSpec.Builder().setUri(session.film.url).setPosition(start.toLong()).build())
                            assertEquals((video.size-start).toLong(),size)
                            val output=java.io.ByteArrayOutputStream()
                            val buffer=ByteArray(17771)
                            while(true){
                                val n=src.read(buffer,0,buffer.size)
                                if(n<0)break
                                output.write(buffer,0,n)
                            }
                            src.close()
                            assertArrayEquals(video.copyOfRange(start,video.size),output.toByteArray())
                        }
                        session.save(42000L,100000L)
                        assertEquals(42000L,result.get(7,TimeUnit.SECONDS))
                    }finally{session.close()}
                }
            }
        }finally{worker.shutdownNow()}
    }
}
