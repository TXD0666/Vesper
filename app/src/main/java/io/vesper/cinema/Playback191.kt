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
        return checked&&nominalWidth>0&&s.width==nominalWidth&&s.height in h/2 until h
    }
}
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
