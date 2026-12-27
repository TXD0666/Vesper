package io.vesper.cinema
import org.json.JSONObject

/** All timing data comes from untrusted web content. Never accept a URL or
 * film identity here. Require two advancing samples before recording a view. */
internal data class PlaybackSample(val position:Long,val duration:Long,val playing:Boolean,val ended:Boolean,
    val season:Int,val episode:Int){
    val episodeLabel get()=if(season>0&&episode>0)"  ·  S"+season+" E"+episode else ""
    companion object{
        fun read(data:JSONObject):PlaybackSample?{
            val d=data.optLong("duration",0)
            val t=data.optLong("position",-1)
            val minimum=if(data.has("grid22")&&data.optInt("episode")>0)120001L else 900001L
            if(d !in minimum..43200000L||t !in 0L..d)return null
            return PlaybackSample(t,d,data.optBoolean("playing"),data.optBoolean("ended"),
                data.optInt("season").takeIf{it in 1..500}?:0,data.optInt("episode").takeIf{it in 1..10000}?:0)
        }
    }
}

internal class WebProgress{
    private var previous:PlaybackSample?=null
    private var last=0L
    var watched=0L
        private set
    fun reset(){previous=null;last=0}
    fun advance(s:PlaybackSample,now:Long):Boolean{
        val before=previous
        val dt=now-last
        last=now;previous=s
        if(before==null||!before.playing||!s.playing||dt !in 1..5000)return false
        if(before.episode!=s.episode||before.season!=s.season||kotlin.math.abs(before.duration-s.duration)>2000)return false
        val step=s.position-before.position
        if(step !in 1..(dt*3+500))return false
        watched+=dt
        return true
    }
}
