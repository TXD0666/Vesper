package io.vesper.cinema
import android.app.Activity
import android.os.*
import android.content.*
import android.media.*
import android.view.*
import android.widget.*
import java.io.*
import java.net.Socket
import java.util.concurrent.*
import kotlin.concurrent.thread

internal class Incoming(val client:Socket,val wire:RelayWire){
    val surface=ArrayBlockingQueue<Surface>(1)
    var end:(()->Unit)?=null
    @Volatile var stats="Собираем статистику…"
    @Volatile var reset=false
}
internal object ScreenServer{
    @Volatile var launch:(()->Unit)?=null
    @Volatile var active:Incoming?=null
    fun accept(s:Socket,input:InputStream,key:String){
        if(key.isBlank()||launch==null||active!=null)return
        val wire=RelayWire.connect(input,s.getOutputStream(),key,false)
        val session=Incoming(s,wire)
        synchronized(this){if(active!=null||key!=Link.master)return;active=session}
        val main=Handler(Looper.getMainLooper())
        var decoder:MediaCodec?=null
        val packets=ArrayBlockingQueue<Chunk18>(90)
        val audio=ArrayBlockingQueue<Chunk18>(150)
        var reader:Thread?=null
        var speaker:Thread?=null
        try{
            val (type,p)=wire.read()
            val timed=p.size==4&&p[3].toInt()==1
            require(type==0&&(p.size==1||p.size==3||timed)&&p[0].toInt() in 0..2)
            val timing=RelayTiming201()
            val shift=if(p.size>=3)java.nio.ByteBuffer.wrap(p).getShort(1).toInt().coerceIn(-2000,2000) else 0
            val h=listOf(if(p.size>=3)480 else 540,720,1080)[p[0].toInt()]
            val vDelay=(if(timed)180L else 65L)+maxOf(0,-shift)
            val aDelay=(if(timed)155L else 40L)+maxOf(0,shift)
            main.post{if(active===session)launch?.invoke()}
            val surface=session.surface.poll(7,TimeUnit.SECONDS)?:return
            s.soTimeout=90000
            val d=MediaCodec.createDecoderByType("video/avc")
            decoder=d
            d.configure(MediaFormat.createVideoFormat("video/avc",if(h==480)848 else h*16/9,h),surface,null,0)
            d.start()
            val info=MediaCodec.BufferInfo()
            val start=System.nanoTime()
            fun drain(){
                while(true){
                    val index=d.dequeueOutputBuffer(info,0)
                    if(index==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED)continue
                    if(index<0)return
                    // Decode reference frames in order, but skip displaying stale ones after congestion.
                    d.releaseOutputBuffer(index,renderFrame20(info.presentationTimeUs,(System.nanoTime()-start)/1000))
                }
            }
            var lastPts=0L
            reader=thread(name="Relay network"){
                var since=SystemClock.elapsedRealtime();var count=0;var total=0
                try{
                    while(active===session&&!s.isClosed&&key==Link.master){
                        val (kind,packet)=wire.read()
                        val now=SystemClock.elapsedRealtime()
                        val (at,bytes)=if(timed&&kind in 2..3){
                            val (stamp,data)=RelayTiming201.unpack(packet)
                            timing.due(stamp,now) to data
                        }else now to packet
                        total+=bytes.size
                        if(kind==2)count++
                        if(now-since>=2000){
                            session.stats="${h}p   ·   %.1f Мбит/с   ·   %d кадр/с   ·   звук %d мс".format(total*0.008/(now-since),count*1000/(now-since),shift)
                            since=now;count=0;total=0
                        }
                        when(kind){
                            1,2->{require(bytes.size<=2_500_000);packets.put(Chunk18(kind,bytes,at+vDelay))}
                            3->{
                                require(bytes.size in 4..16384&&bytes.size%4==0)
                                val chunk=Chunk18(kind,bytes,at+aDelay)
                                if(!audio.offer(chunk)){
                                    audio.poll()
                                    audio.offer(chunk)
                                    session.reset=true
                                }
                            }
                        }
                    }
                }catch(_:Exception){}finally{runCatching{s.close()}}
            }
            speaker=thread(name="Relay PCM"){audio18(audio,session)}
            while(active===session&&!s.isClosed&&key==Link.master){
                drain()
                val packet=packets.peek()
                if(packet==null||packet.at>SystemClock.elapsedRealtime()){Thread.sleep(4);continue}
                val (kind,bytes)=packets.take()
                when(kind){
                    1,2->{
                        drain()
                        var i=d.dequeueInputBuffer(12000)
                        val deadline=SystemClock.elapsedRealtime()+500
                        while(i<0&&active===session&&!s.isClosed&&SystemClock.elapsedRealtime()<deadline){
                            drain()
                            i=d.dequeueInputBuffer(12000)
                        }
                        if(i<0)break
                        if(i>=0){
                            val b=d.getInputBuffer(i)?:break
                            b.clear();b.put(bytes)
                            lastPts=maxOf(lastPts+1,(System.nanoTime()-start)/1000+(packet.at-SystemClock.elapsedRealtime())*1000)
                            d.queueInputBuffer(i,0,bytes.size,lastPts,if(kind==1)MediaCodec.BUFFER_FLAG_CODEC_CONFIG else 0)
                        }
                    }
                }
                drain()
            }
        }finally{
            active=null;runCatching{s.close()};reader?.interrupt();speaker?.interrupt()
            main.post{session.end?.invoke()}
            runCatching{decoder?.release()}
        }
    }
}
class RelayScreen:Activity(),SurfaceHolder.Callback{
    private var running:Incoming?=null
    private val controls=Executors.newSingleThreadExecutor()
    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        val live=ScreenServer.active
        if(live==null){finish();return}
        running=live;live.end={finish()}
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.systemUiVisibility=5894
        val display=SurfaceView(this)
        display.holder.addCallback(this)
        val metrics=android.util.DisplayMetrics()
        windowManager.defaultDisplay.getRealMetrics(metrics)
        val w=minOf(metrics.widthPixels,metrics.heightPixels*16/9)
        setContentView(FrameLayout(this).apply{
            setBackgroundColor(android.graphics.Color.BLACK)
            addView(display,FrameLayout.LayoutParams(w,w*9/16,Gravity.CENTER))
        })
        Mirror.toast(this,"OK пауза   ·   ← → 10 с   ·   Меню статистика   ·   ▶▶ синхронизация")
    }
    override fun surfaceCreated(h:SurfaceHolder){running?.surface?.offer(h.surface)}
    override fun surfaceChanged(h:SurfaceHolder,f:Int,w:Int,y:Int){}
    override fun surfaceDestroyed(h:SurfaceHolder){running?.client?.close()}
    override fun dispatchKeyEvent(e:KeyEvent):Boolean{
        if(e.keyCode==KeyEvent.KEYCODE_MENU||e.keyCode==KeyEvent.KEYCODE_MEDIA_FAST_FORWARD){
            if(e.action==0&&e.repeatCount==0){
                if(e.keyCode==KeyEvent.KEYCODE_MENU)Mirror.toast(this,running?.stats.orEmpty())
                else{running?.reset=true;Mirror.toast(this,"Обновляем звуковой буфер")}
            }
            return true
        }
        val command=when(e.keyCode){
            23,66,85->"toggle";21->"left";22->"right";19->"audio";20->"quality"
            else->return super.dispatchKeyEvent(e)
        }
        if(e.action==0&&e.repeatCount==0)controls.execute{runCatching{running?.wire?.write(4,command.toByteArray())}}
        return true
    }
    override fun onStop(){running?.client?.close();super.onStop();finish()}
    override fun onDestroy(){running?.end=null;controls.shutdownNow();super.onDestroy()}
}

private data class Chunk18(val type:Int,val bytes:ByteArray,val at:Long)
private fun audio18(queue:ArrayBlockingQueue<Chunk18>,live:Incoming){
    var sound:AudioTrack?=null
    try{
        while(!live.client.isClosed){
            val chunk=queue.take()
            if(sound==null){
                val n=AudioTrack.getMinBufferSize(48000,AudioFormat.CHANNEL_OUT_STEREO,AudioFormat.ENCODING_PCM_16BIT)
                sound=AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
                    .setAudioFormat(AudioFormat.Builder().setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).setSampleRate(48000).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                    .setBufferSizeInBytes(maxOf(19200,n)).build()
                sound.play()
            }
            val left=chunk.at-SystemClock.elapsedRealtime()
            if(left>0)Thread.sleep(left) else if(left < -250){
                if(!live.reset)live.reset=true
                continue
            }
            if(live.reset){
                live.reset=false;sound.pause();sound.flush();sound.play()
            }
            val data=chunk.bytes
            var pos=0
            while(pos<data.size&&!live.client.isClosed){
                val n=sound.write(data,pos,data.size-pos,AudioTrack.WRITE_BLOCKING)
                if(n<=0)return
                pos+=n
            }
        }
    }catch(_:Exception){}finally{runCatching{sound?.release()}}
}
