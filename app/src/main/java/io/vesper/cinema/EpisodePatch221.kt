package io.vesper.cinema

/** One bounded attempt per compatible source. A native site player is a manual choice. */
internal fun backup221(pages:List<String>,current:String,failed:Set<String>,prefs:NexusPrefs):Int?{
    if(!prefs.fallback)return null
    return pages.indices.firstOrNull{i->
        val url=pages[i]
        url!=current&&url !in failed&&prefs.enabled.any{it.eclipse&&it.pageAllowed(url)}
    }
}

/** A selected row can precede the new stream. Require an actual advancing decoded video. */
internal class EpisodeProof221(val target:Part22){
    private var previous:CinemaState?=null
    fun accept(observed:Part22?,frame:CinemaState):Boolean{
        val before=previous
        if(observed!=target||!frame.ready||!frame.playing||frame.ended||frame.seeking||
            frame.width<=0||frame.height<=0||frame.error!=0||frame.duration<=120000L||
            frame.pos !in 0L until frame.duration-1000L){
            previous=null
            return false
        }
        previous=frame
        return before!=null&&kotlin.math.abs(frame.duration-before.duration)<2000&&
            frame.pos-before.pos in 1L..5000L
    }
}
internal enum class JumpStatus221 { WAIT, MOVED, UNCHANGED }
internal data class IntroCheck221(val position:Long,val at:Long,val rate:Float){
    fun read(pos:Long,now:Long):JumpStatus221{
        val elapsed=(now-at).coerceAtLeast(0)
        return when{
            pos-position>elapsed*rate.coerceIn(.5f,3f)+1100->JumpStatus221.MOVED
            elapsed>=3500L->JumpStatus221.UNCHANGED
            else->JumpStatus221.WAIT
        }
    }
}
internal fun autoIntro221(enabled:Boolean,kind:String,playing:Boolean,used:Boolean)=
    enabled&&playing&&!used&&kind=="intro"

internal fun skipTitle222(kind:String)=when(kind){
    "intro"->"Пропустить интро"
    "recap"->"Пропустить повтор"
    "credits"->"Пропустить титры"
    else->""
}
