package io.vesper.cinema
import android.app.*
import android.content.*
import android.net.Uri
import android.os.*
import androidx.media3.common.C
import androidx.media3.datasource.*
import java.io.*
import java.net.*
import java.nio.ByteBuffer
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import org.json.JSONObject

internal const val FILE14="VESPER FILE/1"
internal const val BLOCK14=98304
internal fun canSendFile(url:String)=url.startsWith("content://")||url.startsWith("https://")&&
    url.substringBefore('?').substringBefore('#').lowercase().let{it.endsWith(".mp4")||it.endsWith(".m4v")||it.endsWith(".webm")||it.endsWith(".mkv")}

/** The receiver can request offsets of a single user-selected file, never a URL or path. */
internal class FileSession(val socket:Socket,val wire:RelayWire,val film:Film){
    val done=CountDownLatch(1)
    private val feedback=java.util.concurrent.Executors.newSingleThreadExecutor()
    fun close(){if(!feedback.isShutdown){feedback.execute{runCatching{socket.close()};done.countDown()};feedback.shutdown()}}
    fun save(position:Long,duration:Long){
        if(!feedback.isShutdown)runCatching{feedback.execute{
            runCatching{wire.write(13,ByteBuffer.allocate(16).putLong(position).putLong(duration).array())}
        }}
    }
}
internal object FileReceiver{
    @Volatile var launch:((String)->Unit)?=null
    @Volatile var session:FileSession?=null
    fun accept(client:Socket,src:InputStream,key:String){
        if(key.isBlank()||launch==null||session!=null)return
        val wire=RelayWire.connect(src,client.getOutputStream(),key,false,"file")
        val (tag,header)=wire.read()
        require(tag==10&&header.size<2048&&key==Link.master)
        val info=JSONObject(String(header))
        val film=Film(title=info.getString("name").take(140),url="https://relay.invalid/film.mp4",
            position=info.optLong("position").coerceIn(0,86400000L))
        val live=FileSession(client,wire,film)
        synchronized(this){if(session!=null)return;session=live}
        try{
            client.soTimeout=24000;client.tcpNoDelay=true
            Handler(Looper.getMainLooper()).post{
                if(session===live&&launch!=null)launch?.invoke(film.id)else live.close()
            }
            val end=SystemClock.elapsedRealtime()+6*3600000L
            while(SystemClock.elapsedRealtime()<end&&!live.done.await(12,TimeUnit.SECONDS)){
                if(key!=Link.master)break
                wire.write(15,byteArrayOf())
            }
        }finally{session=null;live.close()}
    }
}
@androidx.media3.common.util.UnstableApi
internal class RemoteFile(val session:FileSession):BaseDataSource(true){
    private var offset=0L
    private var remaining=-1L
    private var block=ByteArray(0)
    private var at=0
    private var opened:DataSpec?=null
    private fun fetch(){
        try{
            session.wire.write(11,ByteBuffer.allocate(8).putLong(offset).array())
            val (tag,bytes)=session.wire.read()
            require(tag==12&&bytes.size in 8..BLOCK14+8)
            val available=ByteBuffer.wrap(bytes).long
            if(remaining<0&&available>=0)remaining=available
            block=bytes.copyOfRange(8,bytes.size);at=0
        }catch(e:Exception){throw IOException("Телефон отключился",e)}
    }
    override fun open(dataSpec:DataSpec):Long{
        transferInitializing(dataSpec)
        remaining=dataSpec.length
        offset=dataSpec.position
        fetch()
        opened=dataSpec
        transferStarted(dataSpec)
        return remaining
    }
    override fun getUri():Uri?=opened?.uri
    override fun read(buffer:ByteArray,off:Int,length:Int):Int{
        if(length==0)return 0
        if(remaining==0L)return C.RESULT_END_OF_INPUT
        if(at==block.size)fetch()
        if(block.isEmpty())return C.RESULT_END_OF_INPUT
        val count=minOf(length,block.size-at,if(remaining<0)length else remaining.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
        block.copyInto(buffer,off,at,at+count)
        offset+=count;at+=count
        if(remaining>0)remaining-=count
        bytesTransferred(count)
        return count
    }
    override fun close(){if(opened!=null){opened=null;transferEnded()};block=ByteArray(0);at=0}
}

@androidx.media3.common.util.UnstableApi
class FileRelayService:Service(){
    @Volatile private var sock:Socket?=null
    override fun onBind(i:Intent?)=null
    @Suppress("DEPRECATION")
    override fun onStartCommand(i:Intent?,flags:Int,id:Int):Int{
        if(i==null||i.action=="end"){stopSelf();return START_NOT_STICKY}
        if(sock!=null){Mirror.toast(this,"Уже идёт передача файла");return START_NOT_STICKY}
        val film=i.getStringExtra("film")?.let{Library(this).get(it)}
        val pair=Link.paired(this)
        if(film==null||!canSendFile(film.url)||!safeLink(pair)){stopSelf();return START_NOT_STICKY}
        val mgr=getSystemService(NotificationManager::class.java)
        val note=if(Build.VERSION.SDK_INT>=26){
            mgr.createNotificationChannel(NotificationChannel("file14","Передача файла",NotificationManager.IMPORTANCE_LOW))
            Notification.Builder(this,"file14")
        }else Notification.Builder(this)
        val end=PendingIntent.getService(this,15,Intent(this,FileRelayService::class.java).setAction("end"),PendingIntent.FLAG_IMMUTABLE)
        startForeground(15,note.setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("RELAY   /   "+film.title)
            .setContentText("Нажми для остановки передачи").setContentIntent(end).setOngoing(true).build())
        val s=Socket()
        sock=s
        sending=true
        thread(name="RELAY File"){
            try{
                val v=pair.split(':')
                s.soTimeout=9000;s.tcpNoDelay=true
                s.connect(InetSocketAddress(v[0],v[1].toInt()),4500)
                s.getOutputStream().write((FILE14+"\r\n").toByteArray())
                val wire=RelayWire.connect(s.getInputStream(),s.getOutputStream(),v[2],true,"file")
                val meta=JSONObject().put("name",film.title.take(130)).put("position",i.getLongExtra("pos",0))
                wire.write(10,meta.toString().toByteArray())
                serveFile(s,wire,film)
            }catch(_:Exception){if(sock===s)Mirror.toast(this,"Передача завершена. Для повтора открой VESPER на ТВ.")}
            finally{s.close();stopSelf()}
        }
        return START_NOT_STICKY
    }
    private fun serveFile(s:Socket,wire:RelayWire,film:Film){
        val url=Uri.parse(MediaServers.authenticated(this,film.url))
        val source=DefaultDataSource.Factory(this).createDataSource()
        var pos=-1L
        var end=-1L
        val buf=ByteArray(BLOCK14)
        try{
            while(!s.isClosed){
                val (type,p)=wire.read()
                val packet=ByteBuffer.wrap(p)
                when(type){
                    11->{
                        val start=packet.long
                        require(start in 0..1_099_511_627_776L)
                        var len=0
                        var retry=0
                        while(true){
                            try{
                                if(pos!=start){
                                    if(pos>=0)source.close()
                                    val n=source.open(DataSpec.Builder().setUri(url).setPosition(start).build())
                                    pos=start;end=if(n<0)-1L else start+n
                                }
                                len=0
                                while(len<buf.size){
                                    val n=source.read(buf,len,buf.size-len)
                                    if(n<=0){
                                        if(end>start+len)throw EOFException()
                                        break
                                    }
                                    len+=n
                                }
                                break
                            }catch(problem:IOException){
                                // Never send a partial block or advance the TV offset twice.
                                if(s.isClosed||url.scheme!="https"||retry++>=2)throw problem
                                runCatching{source.close()}
                                pos=-1
                                Thread.sleep(250L*retry)
                            }
                        }
                        wire.write(12,ByteBuffer.allocate(8+len).putLong(if(end<0)-1L else end-start).put(buf,0,len).array())
                        if(s.soTimeout!=600000){s.soTimeout=600000;Mirror.toast(this,"Видео передано. Экран телефона можно выключить.")}
                        pos+=len
                    }
                    13->{
                        val t=packet.long;val d=packet.long
                        if(d in 1..86400000L&&t in 0..d)Library(this).updateProgress(film.id,t,d)
                    }
                    15->Unit
                    else->break
                }
            }
        }finally{source.close()}
    }
    override fun onDestroy(){val s=sock;sock=null;s?.close();sending=false;super.onDestroy()}
    companion object{@Volatile var sending=false}
}
