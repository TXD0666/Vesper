package io.vesper.cinema

/** Confirm a user's choice from the actual video or the selected entry for Auto. */
internal data class Quality191(val wanted:String,val requested:Long){
    private val lines=Regex("""(?i)^\s*(\d{3,4})\s*[pр]?(?:\s.*)?$""")
        .matchEntire(wanted)?.groupValues?.get(1)?.toIntOrNull()
    fun received(s:CinemaState):Boolean{
        val menu=s.menus.firstOrNull{it.label=="Качество"}
        val checked=menu!=null&&menu.titles.getOrNull(menu.current)==wanted
        if(!s.ready||s.seeking||s.error>0)return false
        val h=lines?:return checked
        if(menu!=null&&menu.current in menu.titles.indices&&!checked)return false
        if(s.height==h)return true
        // Some widescreen masters omit the letterbox bars (1920x800 is a 1080p source).
        val nominalWidth=when(h){2160->3840;1440->2560;1080->1920;720->1280;480->854;360->640;else->0}
        // The 480p rendition can be encoded at 864 × 486. Require both the menu and the width.
        val upperBound=if(h==480)488 else h
        return checked&&nominalWidth>0&&kotlin.math.abs(s.width-nominalWidth)<=maxOf(12,nominalWidth/60)&&s.height in h/2..upperBound
    }
}
internal fun CinemaState.confirmed192(q:ControlList):Int{
    if(q.label!="Качество")return q.current
    val current=q.titles.getOrNull(q.current)?:return -1
    if(!current.equals("Авто",true)&&!current.equals("auto",true)&&current.none{it.isDigit()})return -1
    return if(Quality191(current,0).received(this))q.current else -1
}
internal val CinemaState.pixels192 get()=if(width>0&&height>0)"$width × $height" else if(height>0)"${height}p" else "Авто"
internal class PlaybackWatch191 {
    private var last=-1L
    private var since=-1L
    private var errorSince=-1L
    fun reset(){last=-1;since=-1;errorSince=-1}
    fun check(frame:CinemaState,time:Long):String?{
        if(frame.ended||frame.seeking){reset();return null}
        if(frame.error in 2..4){
            if(errorSince<0)errorSince=time
            if(time-errorSince>=2500)return when(frame.error){
                2->"Прервалась загрузка видео"
                3->"Ошибка декодирования"
                else->"Формат недоступен"
            }
        }else errorSince=-1
        if(!frame.playing||frame.pos!=last||since<0){
            last=frame.pos
            since=if(frame.playing)time else -1
        }else if(time-since>=23000)return "Видео не загружается"
        return null
    }
}

// Some website menus redirect only *future* segment downloads. The old level
// can already fill two minutes of buffer. Reopen at most once per user choice.
internal data class Reopen201(val label:String,val pos:Long,val duration:Long,val voice:String,val rate:Float,val paused:Boolean=false)
internal fun Quality191.reopen(frame:CinemaState,now:Long,serial:Boolean):Reopen201?{
    if(serial||now-requested !in 4500..14000||!frame.playing||!frame.ready||frame.error!=0||
        frame.seeking||frame.ended||frame.buffer<16||frame.width<=0||frame.height<=0||
        !resumeEligible(frame.pos,frame.duration)||frame.duration<900001||received(frame))return null
    if(!wanted.matches(Regex("""[0-9]{3,4}[pр]""",RegexOption.IGNORE_CASE)))return null
    val menu=frame.menus.firstOrNull{it.label=="Качество"}?:return null
    if(menu.titles.getOrNull(menu.current)!=wanted)return null
    val audio=frame.menus.firstOrNull{it.label=="Звук"}
    return Reopen201(wanted,frame.pos,frame.duration,audio?.titles?.getOrNull(audio.current).orEmpty(),frame.rate)
}


// HTML menus may acknowledge a choice without ever replacing the current rendition.
// Only restart a single film with several explicit choices, once per manual selection.
internal fun Quality191.reselect21(frame:CinemaState,now:Long,serial:Boolean):Reopen201?{
    if(serial||frame.ended||frame.seeking||frame.error!=0||!frame.ready||frame.width<=0||
        frame.height<=0||frame.duration<=900000||frame.pos<0||frame.pos>=frame.duration*0.98||received(frame))return null
    if(!Regex("""(?i)\d{3,4}[pр]""").matches(wanted))return null
    val menu=frame.menus.firstOrNull{it.label=="Качество"}?:return null
    if(wanted !in menu.titles||menu.titles.distinct().size<2)return null
    val wait=when{frame.qualityApi->8000L;frame.buffer>=12->1800L;else->3800L}
    if(now-requested !in wait..15000L)return null
    val sound=frame.menus.firstOrNull{it.label=="Звук"}
    return Reopen201(wanted,frame.pos,frame.duration,sound?.titles?.getOrNull(sound.current).orEmpty(),frame.rate,!frame.playing)
}
