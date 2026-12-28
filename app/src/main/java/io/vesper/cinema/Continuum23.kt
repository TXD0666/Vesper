package io.vesper.cinema

import android.app.Activity
import android.app.ActivityManager
import android.app.Application
import android.content.*
import android.os.*
import android.view.*
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import kotlin.math.*

// Zero releases the window preference to Android. Never change resolution or force a mode ID.
internal fun preferred23(rates:List<Float>,active:Boolean,saver:Boolean,fps:Float=0f):Float{
    val modes=rates.filter{it.isFinite()&&it>=23f}
    if(saver)return modes.filter{it in 48f..60.1f}.maxOrNull()?:0f
    if(active)return modes.maxOrNull()?.takeIf{it>60.1f}?:0f
    if(fps !in 20f..120f)return 0f
    return modes.filter{it>=47f&&it+0.12f>=fps&&abs(it/fps-(it/fps).roundToInt())<.009f}.minOrNull()?:0f
}

// Estimate source cadence from decoded frame counters, never from the monitor refresh rate.
internal class Cadence23 {
    private var start=0L
    private var frames=-1
    private var lastPos=0L
    private var candidate=0
    private var stable=0
    fun sample(s:CinemaState):Float{
        if(!s.playing||s.seeking||s.error!=0||s.frames<0||s.ended||!s.ready){
            frames=-1;stable=0;candidate=0;return 0f
        }
        if(frames<0||s.frames<frames||s.pos-lastPos !in 0L..3000L){
            start=s.pos;frames=s.frames;candidate=0;stable=0
        }
        lastPos=s.pos
        if(s.pos-start>=3000){
            val rate=(s.frames-frames)*1000.0/(s.pos-start)
            val nearest=common.minByOrNull{abs(it-rate)}?:0
            val n=if(abs(nearest-rate)<.48)nearest else 0
            stable=if(n==candidate)n else 0
            candidate=n;start=s.pos;frames=s.frames
        }
        return stable*s.rate
    }
    companion object{private val common=intArrayOf(24,25,30,48,50,60)}
}

class VesperApp:Application(),ImageLoaderFactory,Application.ActivityLifecycleCallbacks{
    override fun newImageLoader():ImageLoader{
        val small=Continuum23.lowRam
        return ImageLoader.Builder(this)
            .memoryCache{MemoryCache.Builder(this).maxSizePercent(if(small).10 else .17).build()}
            .diskCache{DiskCache.Builder().directory(cacheDir.resolve("image_cache"))
                .maxSizeBytes((if(small)48L else 128L)*1024*1024).build()}
            .build()
    }
    override fun onCreate(){
        super.onCreate()
        Continuum23.lowRam=getSystemService(ActivityManager::class.java).isLowRamDevice
        registerActivityLifecycleCallbacks(this)
        ContextCompat.registerReceiver(this,object:BroadcastReceiver(){
            override fun onReceive(c:Context,i:Intent){Continuum23.settings()}
        },IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),ContextCompat.RECEIVER_NOT_EXPORTED)
    }
    override fun onActivityResumed(a:Activity)=Continuum23.start(a)
    override fun onActivityPaused(a:Activity)=Continuum23.stop(a)
    override fun onActivityDestroyed(a:Activity)=Continuum23.stop(a)
    override fun onActivityCreated(a:Activity,b:Bundle?)=Unit
    override fun onActivityStarted(a:Activity)=Unit
    override fun onActivityStopped(a:Activity)=Unit
    override fun onActivitySaveInstanceState(a:Activity,b:Bundle)=Unit
}

@Suppress("DEPRECATION")
internal object Continuum23:ViewTreeObserver.OnDrawListener{
    private var host:Activity?=null
    private val main=Handler(Looper.getMainLooper())
    private var rates=emptyList<Float>()
    private var seamless=emptyList<Float>()
    private var auto=true
    private var before=0f
    private var active=false
    private var saver=false
    private var video=0f
    private var lastInput=0L
    private var heldUntil=0L
    var lowRam=false
    var reduced by mutableStateOf(false)
        private set
    var moving by mutableStateOf(false)
        private set
    private var tick=0L
    private var sum=0L
    private var count=0
    private var missed=0
    private var fps=0
    private var ms=0f
    private var hz=60f
    private var lastFrame=0L
    private val rest=Runnable{
        active=false;moving=false;applyPreference()
    }
    private val restore=Runnable{reduced=lowRam||saver}
    private fun display(a:Activity)=a.window.decorView.display?:a.windowManager.defaultDisplay
    fun start(a:Activity){
        host?.let{stop(it)}
        host=a
        before=a.window.attributes.preferredRefreshRate
        val d=display(a)
        val mode=d.mode
        rates=d.supportedModes.filter{it.physicalWidth==mode.physicalWidth&&it.physicalHeight==mode.physicalHeight}.map{it.refreshRate}
        seamless=if(Build.VERSION.SDK_INT>=31)mode.alternativeRefreshRates.toList()+d.refreshRate else emptyList()
        hz=d.refreshRate
        tick=0L;count=0;sum=0;missed=0;fps=0;ms=0f;lastInput=0L;lastFrame=0
        a.window.decorView.viewTreeObserver.addOnDrawListener(this)
        settings()
        pulse(a)
    }
    fun settings(){
        val a=host?:return
        auto=a.getSharedPreferences("trinity",0).getBoolean("smooth23",true)
        saver=a.getSystemService(PowerManager::class.java).isPowerSaveMode
        reduced=lowRam||saver||SystemClock.uptimeMillis()<heldUntil
        applyPreference()
    }
    fun stop(a:Activity){
        if(a!==host)return
        a.window.decorView.viewTreeObserver.let{if(it.isAlive)it.removeOnDrawListener(this)}
        main.removeCallbacks(rest);main.removeCallbacks(restore)
        update(a,before)
        host=null;active=false;moving=false;video=0f;heldUntil=0L
    }
    fun pulse(a:Activity){
        if(host!==a)return
        val now=SystemClock.uptimeMillis()
        if(active&&now-lastInput<160L)return
        lastInput=now
        if(!active){active=true;moving=true;applyPreference()}
        main.removeCallbacks(rest);main.postDelayed(rest,2000)
    }
    fun video(a:Activity,rate:Float){
        if(host!==a||video==rate)return
        video=rate
        if(!active)applyPreference()
    }
    private fun update(a:Activity,value:Float){
        val params=a.window.attributes
        if(params.preferredRefreshRate==value)return
        params.preferredRefreshRate=value
        a.window.attributes=params
    }
    private fun applyPreference(){
        val a=host?:return
        val value=if(!auto)before else preferred23(if(active||saver)rates else seamless,active,saver,video)
        update(a,if(value==0f)before else value)
        hz=display(a).refreshRate.coerceAtLeast(24f)
    }
    override fun onDraw(){
        // Observe frames already being drawn. No permanent frame callback when the screen is static.
        val now=System.nanoTime()
        val diff=now-tick
        tick=now
        if(!active||diff !in 2000000L..90000000L){sum=0;count=0;missed=0;return}
        sum+=diff;count++
        if(diff>1.75e9/hz)missed++
        if(count>=24||sum>=500000000L){
            fps=(count*1e9/sum).roundToInt()
            ms=sum/1000000f/count
            lastFrame=SystemClock.uptimeMillis()
            if(missed*3>=count&&count>=8&&!reduced){
                heldUntil=lastFrame+6000
                main.post{if(host!=null&&heldUntil>SystemClock.uptimeMillis()){
                    reduced=true;main.removeCallbacks(restore);main.postAtTime(restore,heldUntil)
                }}
            }
            hz=host?.let{display(it).refreshRate.coerceAtLeast(24f)}?:60f
            count=0;sum=0;missed=0
        }
    }
    fun stats(c:Context):String{
        val heap=Runtime.getRuntime()
        val used=(heap.totalMemory()-heap.freeMemory())/1048576
        val displayRate=host?.let{display(it).refreshRate.roundToInt()}?:0
        val frames=if(fps>0&&SystemClock.uptimeMillis()-lastFrame<12000)"$fps FPS  ·  %.1f мс".format(ms) else "Прокрути экран для замера"
        return "Экран $displayRate Гц  ·  до ${rates.maxOrNull()?.roundToInt()?:displayRate} Гц\n$frames\nПамять JVM $used МБ  ·  "+if(reduced)"Лёгкие эффекты" else "Обычные эффекты"
    }
}
