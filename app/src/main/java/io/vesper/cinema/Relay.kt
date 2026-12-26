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
        val sizes=arrayOf("480p   ·   Экономия","720p   ·   Баланс","1080p   ·   Детали","Авто   ·   По качеству связи")
        val pref=a.getSharedPreferences("core13",0)
        val box=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL;setPadding(42,8,42,4)}
        box.addView(TextView(a).apply{text="На ТВ открой VESPER и оставь LINK включённым. Выбери только VESPER в системном окне, если доступно. При показе всего экрана видны и уведомления. Защищённое видео может быть чёрным."})
        val audio=CheckBox(a).apply{isChecked=sound;isEnabled=sound;text=if(sound)"Звук приложения · без микрофона" else "Звук доступен с Android 10"}
        box.addView(audio)
        val size=Spinner(a).apply{adapter=ArrayAdapter(a,android.R.layout.simple_spinner_dropdown_item,sizes);setSelection(pref.getInt("mirror",3).coerceIn(0,3))}
        box.addView(size)
        val info=TextView(a).apply{text="При слабом Wi-Fi звук и картинка могут расходиться. В режиме «Авто» проверим связь и подстроим битрейт. Для настройки задержки открой CONNECT."}
        box.addView(info)
        box.addView(Button(a).apply{
            text="Проверить и подобрать качество"
            setOnClickListener{
                isEnabled=false;info.text="Проверяем связь…"
                val pair=Link.paired(a)
                thread{
                    val test=runCatching{probe18(pair)}.getOrNull()
                    a.runOnUiThread{
                        if(isAttachedToWindow){
                            isEnabled=true
                            info.text=test?.description()?:"Нет ответа. Проверь LINK и версию на ТВ."
                            if(test!=null)size.setSelection(test.tier)
                        }
                    }
                }
            }
        })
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
            val initial=Socket()
            socket=initial
            thread(name="Relay encoder"){
                var activeSocket=initial
                try{
                    val peer=runCatching{send14(pair,org.json.JSONObject().put("op","state"))}.getOrNull()
                    val modern=(peer?.optInt("code")?:0)>=19
                    val timed=modern&&peer?.optInt("relayClock")==1
                    val pref=getSharedPreferences("core13",0)
                    val mode=pref.getInt("mirror",3)
                    val level=if(mode==3)runCatching{probe18(pair).tier}.getOrDefault(1) else mode.coerceIn(0,2)
                    val parts=pair.split(':')
                    // Only reconnect during initial setup. Closing the TV or revoking capture ends this session.
                    for(attempt in 0..2){
                        if(socket!==activeSocket||activeSocket.isClosed||Link.paired(this)!=pair)return@thread
                        try{
                            activeSocket.tcpNoDelay=true;activeSocket.soTimeout=7500
                            activeSocket.connect(InetSocketAddress(parts[0],parts[1].toInt()),3200)
                            break
                        }catch(ex:IOException){
                            if(attempt==2||socket!==activeSocket)throw ex
                            activeSocket.close()
                            Thread.sleep(400L*(attempt+1))
                            synchronized(this@RelayService){
                                if(socket!==activeSocket)return@thread
                                activeSocket=Socket()
                                socket=activeSocket
                            }
                        }
                    }
                    val conn=activeSocket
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
                    transmit(mp,channel,conn,modern,level,mode==3,timed)
                }catch(_:Exception){if(socket===activeSocket)Mirror.toast(this,"Показ завершён. Проверь LINK, доступ к локальной сети и настройку разрешения.")}
                finally{activeSocket.close();stopSelf()}
            }
        }catch(_:Exception){Mirror.toast(this,"Не удалось получить разрешение на показ");stopSelf()}
        return START_NOT_STICKY
    }
    @android.annotation.TargetApi(29)
    @android.annotation.SuppressLint("MissingPermission")
    private fun audio(mp:MediaProjection,channel:RelayWire,s:Socket,epoch:Long?){
        val cfg=AudioPlaybackCaptureConfiguration.Builder(mp).addMatchingUid(applicationInfo.uid).build()
        val fmt=AudioFormat.Builder().setSampleRate(48000).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_IN_STEREO).build()
        val rec=AudioRecord.Builder().setAudioPlaybackCaptureConfig(cfg).setAudioFormat(fmt).setBufferSizeInBytes(48000).build()
        try{
            rec.startRecording()
            val block=ByteArray(3840)
            val clock=PcmClock21()
            while(!s.isClosed){
                val n=rec.read(block,0,block.size)
                if(n<=0)break
                val bytes=block.copyOf(n)
                channel.write(3,if(epoch==null)bytes else RelayTiming201.pack(clock.frame(n,SystemClock.elapsedRealtime()-epoch),bytes))
            }
        }finally{rec.release()}
    }
    private fun transmit(mp:MediaProjection,wire:RelayWire,s:Socket,modern:Boolean,preset:Int,auto:Boolean,timed:Boolean){
        val p=getSharedPreferences("core13",0)
        val h=listOf(if(modern)480 else 540,720,1080)[preset];val w=if(h==480)848 else h*16/9
        val shift=p.getInt("shift18",0).coerceIn(-2000,2000)
        val maxRate=listOf(2000000,4200000,7500000)[preset]
        var rate=maxRate
        var sample=SystemClock.elapsedRealtime()
        var slow=0
        val fmt=MediaFormat.createVideoFormat("video/avc",w,h).apply{
            setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE,rate)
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
            val mode=java.nio.ByteBuffer.allocate(3).put(preset.toByte()).putShort(shift.toShort()).array()
            wire.write(0,when{timed->mode+byteArrayOf(1);modern->mode;else->byteArrayOf(preset.toByte())})
            val epoch=SystemClock.elapsedRealtime()
            val clock=PresentationClock21()
            Mirror.toast(this,"RELAY   ·   ${h}p"+if(auto)"   ·   Авто" else "")
            if(Build.VERSION.SDK_INT>=29&&p.getBoolean("sound14",false)&&checkSelfPermission(RECORD_AUDIO)==PERMISSION_GRANTED){
                thread(name="Relay audio"){try{audio(mp,wire,s,if(timed)epoch else null)}catch(_:Exception){if(!s.isClosed)Mirror.toast(this,"Звук на ТВ недоступен")}}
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
                        val before=SystemClock.elapsedRealtime()
                        val bytes=ByteArray(info.size).also{b.get(it)}
                        val stamp=clock.frame(info.presentationTimeUs,before-epoch)
                        wire.write(2,if(timed)RelayTiming201.pack(stamp,bytes) else bytes)
                        if(auto){
                            val now=SystemClock.elapsedRealtime()
                            if(now-before>65||before-epoch-stamp>140)slow++
                            if(now-sample>=4000){
                                val next=rate18(rate,maxRate,slow)
                                if(next!=rate)runCatching{
                                    encoder.setParameters(Bundle().apply{putInt(MediaCodec.PARAMETER_KEY_VIDEO_BITRATE,next)})
                                    rate=next
                                }
                                slow=0;sample=now
                            }
                        }
                    }
                }finally{encoder.releaseOutputBuffer(i,false)}
            }
        }finally{vd?.release();surface?.release();encoder.release()}
    }
    override fun onDestroy(){
        Mirror.live=false
        val s=synchronized(this){socket.also{socket=null}};runCatching{s?.close()}
        projection?.stop();projection=null
        super.onDestroy()
    }
}

internal fun rate18(current:Int,max:Int,slow:Int)=when{
    slow>=3->(current*3/4).coerceAtLeast(850000)
    slow==0->(current+350000).coerceAtMost(max)
    else->current
}

internal fun renderFrame20(ptsUs:Long,nowUs:Long)=ptsUs<=0||nowUs-ptsUs<=180000L
