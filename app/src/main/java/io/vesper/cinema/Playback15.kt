package io.vesper.cinema
import android.content.Context

// Device-local observations. Failure streaks decay and are discarded on network changes.
internal object Playback15{
    private val last=mutableMapOf<WebProvider,Pair<Long,Int>>()
    @Synchronized fun event(p:WebProvider,ok:Boolean,now:Long=System.nanoTime()/1000000){
        val before=score(p,now)
        last[p]=now to (if(ok)3 else (before.coerceAtMost(0)-1).coerceAtLeast(-3))
    }
    @Synchronized fun score(p:WebProvider,now:Long=System.nanoTime()/1000000):Int{
        val record=last[p]?:return 0
        return if(now-record.first in 0..900000L)record.second else 0
    }
    @Synchronized fun clear(){last.clear()}
}
internal fun ready15(rows:List<CinemaEntry>,films:List<Film>,now:Long):List<CinemaEntry>{
    val recent=films.filter{it.lastPlayed>0&&now-it.lastPlayed in 0..86400000L&&resumeEligible(it.position,it.duration)}
    return rows.filter{row->recent.any{sameWork(it.entry(),row)}}.take(12)
}

internal object Now15{
    @Volatile var label=""
    fun update(f:Film,pos:Long,duration:Long,running:Boolean){
        label=f.title.take(85)+"   ·   "+displayTime(pos)+if(duration>pos&&running)"   ·   До "+clockAt(System.currentTimeMillis()+duration-pos) else if(!running)"   ·   Пауза" else ""
    }
}
