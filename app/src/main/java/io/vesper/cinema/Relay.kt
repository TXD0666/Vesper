package io.vesper.cinema
import android.app.*
import android.content.*
import android.hardware.display.DisplayManager
import android.media.*
import android.media.projection.*
import android.os.*
import android.view.*
import android.widget.*
import java.net.*
import java.io.*
import java.util.concurrent.*
import kotlin.concurrent.thread
import android.Manifest.permission.RECORD_AUDIO
import android.content.pm.PackageManager.PERMISSION_GRANTED

internal object Mirror {
    @Volatile var live=false
    var command:((String)->Unit)?=null
    private fun consent(a:Activity){
        val manager=a.getSystemService(MediaProjectionManager::class.java)
        @Suppress("DEPRECATION")
        a.startActivityForResult(manager.createScreenCaptureIntent(),1401)
    }
    fun show(a:Activity){
        if(live){stop(a);return}
        if(!safeLink(Link.paired(a))){toast(a,"Свяжи телефон с ТВ в LINK по личному QR");return}
        val sound=Build.VERSION.SDK_INT>=29
        val sizes=arrayOf("540p   ·   Экономия","720p   ·   Баланс","1080p   ·   Детали")
        val pref=a.getSharedPreferences("core13",0)
        val box=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL;setPadding(42,8,42,4)}
        box.addView(TextView(a).apply{text="На ТВ открой VESPER и оставь LINK включённым. Выбери только VESPER в системном окне, если доступно. При показе всего экрана видны и уведомления. Защищённое видео может быть чёрным."})
        val audio=CheckBox(a).apply{isChecked=sound;isEnabled=sound;text=if(sound)"Звук приложения · без микрофона" else "Звук доступен с Android 10"}
        box.addView(audio)
        val size=Spinner(a).apply{adapter=ArrayAdapter(a,android.R.layout.simple_spinner_dropdown_item,sizes);setSelection(pref.getInt("mirror",1).coerceIn(0,2))}
        box.addView(size)
        val scroll=ScrollView(a).apply{addView(box)}
        AlertDialog.Builder(a).setTitle("RELAY   /   Показ экрана").setView(scroll).setNegativeButton("Отмена",null)
            .setPositiveButton("На телевизор"){_,_->
                pref.edit().putInt("mirror",size.selectedItemPosition).putBoolean("sound14",audio.isChecked).apply()
                if(audio.isChecked&&a.checkSelfPermission(RECORD_AUDIO)!=PERMISSION_GRANTED)a.requestPermissions(arrayOf(RECORD_AUDIO),1402)
                else consent(a)
            }.show()
    }
    fun permission(a:Activity){consent(a)}
    fun grant(a:Activity,result:Int,data:Intent?){
        if(result!=Activity.RESULT_OK||data==null)return
        val service=Intent(a,RelayService::class.java).putExtra("grant",data)
        runCatching{if(Build.VERSION.SDK_INT>=26)a.startForegroundService(service)else a.startService(service)}
            .onFailure{toast(a,"Android не разрешил трансляцию")}
    }
    fun stop(c:Context){c.stopService(Intent(c,RelayService::class.java))}
    fun toast(c:Context,msg:String){Handler(Looper.getMainLooper()).post{Toast.makeText(c,msg,Toast.LENGTH_LONG).show()}}
}
class RelayService:Service(){
    private var projection:MediaProjection?=null
    @Volatile private var socket:Socket?=null
    private val ui=Handler(Looper.getMainLooper())
    override fun onBind(i:Intent?)=null
    @Suppress("DEPRECATION")
    override fun onStartCommand(i:Intent?,flags:Int,id:Int):Int{
        val data=i?.getParcelableExtra<Intent>("grant")
        if(data==null){stopSelf();return START_NOT_STICKY}
        if(Mirror.live)return START_NOT_STICKY
        try{
            val mgr=getSystemService(NotificationManager::class.java)
            val b=if(Build.VERSION.SDK_INT>=26){
                mgr.createNotificationChannel(NotificationChannel("relay14","Трансляция",NotificationManager.IMPORTANCE_LOW))
                Notification.Builder(this,"relay14")
            }else Notification.Builder(this)
            val end=PendingIntent.getService(this,14,Intent(this,RelayService::class.java).setAction("end"),PendingIntent.FLAG_IMMUTABLE)
            startForeground(14,b.setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("VESPER   /   Экран виден на ТВ")
                .setContentText("Нажми, чтобы завершить показ").setContentIntent(end).setOngoing(true).build())
            val mp=getSystemService(MediaProjectionManager::class.java).getMediaProjection(Activity.RESULT_OK,data)?:error("projection")
            projection=mp
            mp.registerCallback(object:MediaProjection.Callback(){override fun onStop(){stopSelf()}},ui)
            val pair=Link.paired(this);require(safeLink(pair))
            Mirror.live=true
            val conn=Socket()
            socket=conn
            thread(name="Relay encoder"){
                try{
                    val parts=pair.split(':')
                    conn.tcpNoDelay=true;conn.soTimeout=7500
                    conn.connect(InetSocketAddress(parts[0],parts[1].toInt()),4500)
                    conn.getOutputStream().write((RelayWire.HELLO+"\r\n").toByteArray())
                    val channel=RelayWire.connect(conn.getInputStream(),conn.getOutputStream(),parts[2],true)
                    conn.soTimeout=0
                    thread(name="TV remote"){
                        try{
                            while(!conn.isClosed){
                                val (type,p)=channel.read()
                                if(type==4&&p.size<18)ui.post{if(socket===conn)Mirror.command?.invoke(String(p))}
                            }
                        }catch(_:Exception){}finally{conn.close()}
                    }
                    transmit(mp,channel,conn)
                }catch(_:Exception){if(socket===conn)Mirror.toast(this,"Показ завершён. Проверь LINK, доступ к локальной сети и настройку разрешения.")}
                finally{conn.close();stopSelf()}
            }
        }catch(_:Exception){Mirror.toast(this,"Не удалось получить разрешение на показ");stopSelf()}
        return START_NOT_STICKY
    }
    @android.annotation.TargetApi(29)
    @android.annotation.SuppressLint("MissingPermission")
    private fun audio(mp:MediaProjection,channel:RelayWire,s:Socket){
        val cfg=AudioPlaybackCaptureConfiguration.Builder(mp).addMatchingUid(applicationInfo.uid).build()
        val fmt=AudioFormat.Builder().setSampleRate(48000).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_IN_STEREO).build()
        val rec=AudioRecord.Builder().setAudioPlaybackCaptureConfig(cfg).setAudioFormat(fmt).setBufferSizeInBytes(48000).build()
        try{
            rec.startRecording()
            val block=ByteArray(3840)
            while(!s.isClosed){
                val n=rec.read(block,0,block.size)
                if(n<=0)break
                channel.write(3,block.copyOf(n))
            }
        }finally{rec.release()}
    }
    private fun transmit(mp:MediaProjection,wire:RelayWire,s:Socket){
        val p=getSharedPreferences("core13",0)
        val preset=p.getInt("mirror",1).coerceIn(0,2)
        val h=listOf(540,720,1080)[preset];val w=h*16/9
        val fmt=MediaFormat.createVideoFormat("video/avc",w,h).apply{
            setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE,listOf(2100000,4200000,7500000)[preset])
            setInteger(MediaFormat.KEY_FRAME_RATE,30);setInteger(MediaFormat.KEY_I_FRAME_INTERVAL,1)
            if(Build.VERSION.SDK_INT>=29)setFloat(MediaFormat.KEY_MAX_FPS_TO_ENCODER,30f)
        }
        val encoder=MediaCodec.createEncoderByType("video/avc")
        var surface:Surface?=null
        var vd:android.hardware.display.VirtualDisplay?=null
        try{
            encoder.configure(fmt,null,null,MediaCodec.CONFIGURE_FLAG_ENCODE)
            surface=encoder.createInputSurface()
            encoder.start()
            vd=mp.createVirtualDisplay("VESPER",w,h,resources.displayMetrics.densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,surface,null,ui)
            wire.write(0,byteArrayOf(preset.toByte()))
            if(Build.VERSION.SDK_INT>=29&&p.getBoolean("sound14",false)&&checkSelfPermission(RECORD_AUDIO)==PERMISSION_GRANTED){
                thread(name="Relay audio"){try{audio(mp,wire,s)}catch(_:Exception){if(!s.isClosed)Mirror.toast(this,"Звук на ТВ недоступен")}}
            }
            val info=MediaCodec.BufferInfo()
            var heartbeat=SystemClock.elapsedRealtime()
            while(!s.isClosed){
                val i=encoder.dequeueOutputBuffer(info,100000)
                if(i==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){
                    val f=encoder.outputFormat
                    val config=ByteArrayOutputStream()
                    for(k in listOf("csd-0","csd-1"))f.getByteBuffer(k)?.duplicate()?.let{b->config.write(ByteArray(b.remaining()).also{b.get(it)})}
                    if(config.size()>0)wire.write(1,config.toByteArray())
                }
                if(SystemClock.elapsedRealtime()-heartbeat>9000){
                    wire.write(5,byteArrayOf());heartbeat=SystemClock.elapsedRealtime()
                }
                if(i<0)continue
                try{
                    if(info.size>0&&info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG==0){
                        val b=encoder.getOutputBuffer(i)?:continue
                        b.position(info.offset)
                        wire.write(2,ByteArray(info.size).also{b.get(it)})
                    }
                }finally{encoder.releaseOutputBuffer(i,false)}
            }
        }finally{vd?.release();surface?.release();encoder.release()}
    }
    override fun onDestroy(){
        Mirror.live=false
        val s=socket;socket=null;runCatching{s?.close()}
        projection?.stop();projection=null
        super.onDestroy()
    }
}
