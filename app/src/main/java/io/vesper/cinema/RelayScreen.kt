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
        var sound:AudioTrack?=null
        try{
            val (type,p)=wire.read()
            require(type==0&&p.size==1)
            val h=listOf(540,720,1080)[p[0].toInt()]
            main.post{if(active===session)launch?.invoke()}
            val surface=session.surface.poll(7,TimeUnit.SECONDS)?:return
            s.soTimeout=90000
            val d=MediaCodec.createDecoderByType("video/avc")
            decoder=d
            d.configure(MediaFormat.createVideoFormat("video/avc",h*16/9,h),surface,null,0)
            d.start()
            val info=MediaCodec.BufferInfo()
            val start=System.nanoTime()
            fun drain(){
                while(true){
                    val index=d.dequeueOutputBuffer(info,0)
                    if(index==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED)continue
                    if(index<0)return
                    d.releaseOutputBuffer(index,true)
                }
            }
            var lastPts=0L
            var muted=false
            while(active===session&&!s.isClosed&&key==Link.master){
                val (kind,bytes)=wire.read()
                when(kind){
                    1,2->{
                        drain()
                        var i=d.dequeueInputBuffer(12000)
                        if(i<0){drain();i=d.dequeueInputBuffer(18000)}
                        if(i>=0){
                            val b=d.getInputBuffer(i)?:break
                            b.clear();b.put(bytes)
                            lastPts=maxOf(lastPts+1,(System.nanoTime()-start)/1000)
                            d.queueInputBuffer(i,0,bytes.size,lastPts,if(kind==1)MediaCodec.BUFFER_FLAG_CODEC_CONFIG else 0)
                        }
                    }
                    3->if(!muted)try{
                        if(sound==null){
                            val n=AudioTrack.getMinBufferSize(48000,AudioFormat.CHANNEL_OUT_STEREO,AudioFormat.ENCODING_PCM_16BIT)
                            sound=AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
                                .setAudioFormat(AudioFormat.Builder().setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).setSampleRate(48000).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                                .setBufferSizeInBytes(maxOf(19200,n)).build()
                            sound.play()
                        }
                        sound.write(bytes,0,bytes.size,AudioTrack.WRITE_NON_BLOCKING)
                    }catch(_:Exception){muted=true}
                }
                drain()
            }
        }finally{
            active=null;main.post{session.end?.invoke()}
            runCatching{decoder?.release()};runCatching{sound?.release()}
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
        Mirror.toast(this,"RELAY   ·   OK пауза   ·   ← → 10 с   ·   Назад завершить")
    }
    override fun surfaceCreated(h:SurfaceHolder){running?.surface?.offer(h.surface)}
    override fun surfaceChanged(h:SurfaceHolder,f:Int,w:Int,y:Int){}
    override fun surfaceDestroyed(h:SurfaceHolder){running?.client?.close()}
    override fun dispatchKeyEvent(e:KeyEvent):Boolean{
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
