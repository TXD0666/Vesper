package io.vesper.cinema

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
internal fun probeClock23():Long=System.nanoTime()/1_000_000L

internal data class Buffer23(val min:Int,val max:Int,val start:Int,val resume:Int)
internal fun buffer23(local:Boolean,metered:Boolean,kbps:Int,small:Boolean):Buffer23=when{
    local->Buffer23(8000,16000,600,1200)
    kbps in 1..3999->Buffer23(24000,if(small)30000 else 65000,2100,4800)
    metered||small->Buffer23(16000,30000,1400,3200)
    kbps>=20000->Buffer23(15000,60000,850,2100)
    else->Buffer23(18000,55000,1300,3400)
}
internal fun Context.bufferProfile23(url:String):Buffer23{
    val manager=getSystemService(ConnectivityManager::class.java)
    val speed=manager.getNetworkCapabilities(manager.activeNetwork)?.linkDownstreamBandwidthKbps?:0
    return buffer23(url.startsWith("file:")||url.startsWith("content:"),manager.isActiveNetworkMetered,speed,Continuum23.lowRam)
}

// Memory only. A different Android network handle starts with a clean history.
internal class ProbeHistory23{
    private data class Note(val failures:Int,val at:Long,val ms:Long)
    private val map=object:LinkedHashMap<Pair<String,WebProvider>,Note>(48,.75f,true){
        override fun removeEldestEntry(e:MutableMap.MutableEntry<Pair<String,WebProvider>,Note>?)=size>60
    }
    @Synchronized fun record(net:String,result:CheckResult,now:Long){
        if(net=="offline")return
        val key=net to result.provider
        val last=map[key]?.takeIf{now-it.at in 0..180000}
        val failed=connectionIssue(result.status)&&result.option==null
        if(!failed&&result.option==null){map.remove(key);return}
        val ms=if(failed)12000 else result.elapsed.coerceIn(1,12000)
        map[key]=Note(if(failed)(last?.failures?:0)+1 else 0,now,if(last==null)ms else (ms+last.ms)/2)
    }
    @Synchronized fun paused(net:String,p:WebProvider,now:Long):Boolean{
        val d=map[net to p]?:return false
        return d.failures>=2&&now-d.at in 0 until 60000L
    }
    @Synchronized fun cost(net:String,p:WebProvider,now:Long):Long=
        map[net to p]?.takeIf{now-it.at in 0..900000}?.ms?:2400
    @Synchronized fun latency(net:String,now:Long):Long?{
        val samples=map.filter{it.key.first==net&&it.value.failures==0&&now-it.value.at in 0..900000}
            .values.map{it.ms}.sorted()
        return samples.getOrNull(samples.size/2)
    }
}
internal val history23=ProbeHistory23()

// A default network can switch during a film. Never restart a healthy decoder.
internal class Recovery23(c:Context,private val changed:()->Unit){
    private val cm=c.getSystemService(ConnectivityManager::class.java)
    private val main=android.os.Handler(android.os.Looper.getMainLooper())
    private var current=cm.activeNetwork
    private var live=false
    private var interrupted=false
    private val settle=Runnable{
        if(!live)return@Runnable
        val next=cm.activeNetwork
        if(next==null){interrupted=true;return@Runnable}
        if(next!=current||interrupted){
            current=next;interrupted=false;changed()
        }
    }
    private val cb=object:ConnectivityManager.NetworkCallback(){
        override fun onLost(network:android.net.Network){
            main.post{if(live&&current==network)interrupted=true}
        }
        override fun onAvailable(network:android.net.Network){
            main.removeCallbacks(settle);main.postDelayed(settle,1200)
        }
    }
    fun start(){
        if(live)return
        current=cm.activeNetwork;interrupted=false
        live=runCatching{cm.registerDefaultNetworkCallback(cb)}.isSuccess
    }
    fun stop(){
        if(live)runCatching{cm.unregisterNetworkCallback(cb)}
        live=false;main.removeCallbacks(settle)
    }
}
