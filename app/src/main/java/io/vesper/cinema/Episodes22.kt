package io.vesper.cinema

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal data class Part22(val season:Int,val number:Int):Comparable<Part22>{
    val valid get()=season in 1..500&&number in 1..9999
    val label get()="Сезон $season · Серия $number"
    override fun compareTo(other:Part22)=compareValuesBy(this,other,{it.season},{it.number})
}
internal data class Mark22(val part:Part22,val at:Long,val duration:Long,val updated:Long,val done:Boolean){
    val resume get()=if(done)0L else at
    fun row()=JSONArray().put(part.season).put(part.number).put(at).put(duration).put(updated).put(if(done)1 else 0)
}
internal fun marks22(a:JSONArray?,now:Long=System.currentTimeMillis()):List<Mark22>{
    if(a==null)return emptyList()
    return (0 until minOf(a.length(),1000)).mapNotNull{index->
        val r=a.optJSONArray(index)?:return@mapNotNull null
        val part=Part22(r.optInt(0),r.optInt(1))
        val at=r.optLong(2,-1)
        val len=r.optLong(3,-1)
        val time=r.optLong(4)
        val done=r.optInt(5)==1
        if(!part.valid||time<=0||len !in 0L..43200000L||at !in 0..len||(!done&&len in 1..120000L))null
        else Mark22(part,at,len,minOf(time,now),done)
    }
}
internal fun mergeMarks22(a:List<Mark22>,b:List<Mark22>)=(a+b).sortedByDescending{it.updated}.distinctBy{it.part}.take(1000)
internal data class Chapter22(val part:Part22,val title:String="",val minutes:Int=0,val image:String="",val overview:String="",val date:String="")
internal data class Grid22(val now:Part22?,val groups:Map<Int,List<Int>>,val nested:Boolean=false,val skip:String=""){
    val parts get()=groups.flatMap{(s,ns)->ns.map{Part22(s,it)}}
    fun step(forward:Boolean,known:List<Chapter22> = emptyList()):Part22?{
        val p=now?:return null
        val list=groups[p.season]?:return null
        if(p.number !in list)return null
        val delta=if(forward)1 else -1
        if(p.number+delta in list)return p.copy(number=p.number+delta)
        if((if(forward)list.last() else list.first())!=p.number)return null
        val s=p.season+delta
        val other=groups[s]?.takeIf{it.isNotEmpty()}?:known.filter{it.part.season==s}.map{it.part.number}.sorted()
        if(forward&&s in groups&&other.isEmpty())return Part22(s,1)
        if(other.isEmpty()||s !in groups&&!nested)return null
        return Part22(s,if(forward)other.first() else other.last())
    }
    companion object{
        fun from(o:JSONObject):Grid22?{
            val g=o.optJSONObject("grid22")?:return null
            val map=sortedMapOf<Int,List<Int>>()
            for(i in g.keys().asSequence().take(500)){
                val n=i.toIntOrNull()?.takeIf{it in 1..500}?:continue
                val values=g.optJSONArray(i)?:continue
                map[n]=(0 until minOf(values.length(),1000)).map{values.optInt(it)}.filter{it in 1..9999}.distinct().sorted()
            }
            if(map.isEmpty())return null
            val p=Part22(o.optInt("season"),o.optInt("episode"))
            return Grid22(p.takeIf{it.number in map[it.season].orEmpty()},map,o.optBoolean("nested22"),o.optString("skip22").take(50))
        }
    }
}

internal fun CinemaState.badge22():String{
    if(!ready||height<=0||seeking||error>0)return ""
    val q=menus.firstOrNull{it.label=="Качество"}
    val n=q?.titles?.getOrNull(confirmed192(q))?.trim()?.takeWhile(Char::isDigit)?.toIntOrNull()
    val lines=n?:when{
        width in 3780..3900 && height in 1080..2160->2160
        width in 2520..2600 && height in 720..1440->1440
        width in 1888..1952 && height in 540..1080->1080
        width in 1259..1301 && height in 360..720->720
        else->height
    }
    return when{lines>=2160->"4K";lines>=1440->"QHD";lines>=1080->"FHD";lines>=720->"HD";else->"SD"}
}
internal fun qualityName22(text:String):String{
    val m=Regex("""(?i)(?<!\d)(144|180|240|270|288|360|432|480|486|540|544|576|720|1080|1440|2160|4320)\s*[pр]?(?!\d)""").find(text)
    return if(m!=null)m.groupValues[1]+"p" else when(text.trim().lowercase()){
        "4k","8k","hd","fhd","qhd","sd","uhd"->text.uppercase()
        else->"Авто"
    }
}

internal object Memory22{
    private fun prefs(c:Context)=c.getSharedPreferences("episode22",0)
    private fun key(e:CinemaEntry)=e.drawKey.take(280)
    fun read(c:Context,e:CinemaEntry)=runCatching{marks22(JSONArray(prefs(c).getString(key(e),"[]")))}.getOrDefault(emptyList())
    @Synchronized fun save(c:Context,e:CinemaEntry,incoming:List<Mark22>){
        if(e.kind!="Сериал"||incoming.isEmpty())return
        val rows=mergeMarks22(read(c,e),incoming.filter{it.part.valid})
        prefs(c).edit().putString(key(e),JSONArray(rows.map{it.row()}).toString()).apply()
    }
    fun clear(c:Context)=prefs(c).edit().clear().apply()
    fun remove(c:Context,e:CinemaEntry)=prefs(c).edit().remove(key(e)).apply()
    fun sync(c:Context,f:Film,row:JSONObject,limit:Int):JSONObject{
        if(f.kind!="Сериал")return row
        val e=f.entry()
        val p=c.getSharedPreferences("player_options",0)
        val provider=WebProvider.entries.firstOrNull{it.pageAllowed(f.url)}?:return row
        val voice=p.getString("voice20."+provider.key,"").orEmpty()
        if(limit>0)row.put("parts22",JSONArray(read(c,e).take(limit).map{it.row()}))
        if(voice.isNotBlank())row.put("audio22",voice.take(42))
        val quality=p.getString("episodeQuality22."+provider.key,"").orEmpty()
        if(quality.isNotEmpty())row.put("level22",quality)
        return row
    }
    fun receive(c:Context,e:CinemaEntry,row:JSONObject,page:String,latest:Boolean){
        if(e.kind!="Сериал")return
        save(c,e,marks22(row.optJSONArray("parts22")).take(160))
        if(!latest)return
        val provider=WebProvider.entries.firstOrNull{it.pageAllowed(page)}?:return
        val p=c.getSharedPreferences("player_options",0).edit()
        val voice=row.optString("audio22")
        if(voice.length in 1..42&&voice.none{it.isISOControl()})p.putString("voice20."+provider.key,voice)
        val q=row.optString("level22")
        if(q.matches(Regex("""\d{3,4}p|Авто|Auto""")))p.putString("episodeQuality22."+provider.key,q)
        p.apply()
    }
    fun seen(c:Context,page:String)=prefs(c).getString("cap.$page","").orEmpty()
    fun capabilities(c:Context,page:String,frame:CinemaState,grid:Grid22?){
        val names=listOfNotNull("Серии".takeIf{grid?.now!=null},
            "Озвучка".takeIf{frame.menus.any{it.label=="Звук"&&it.titles.size>1}},
            "Качество".takeIf{frame.menus.any{it.label=="Качество"&&it.titles.size>1}})
        if(names.isNotEmpty()&&names.joinToString(" · ")!=seen(c,page))
            prefs(c).edit().putString("cap.$page",names.joinToString(" · ")).apply()
    }
}

internal object Directory22{
    private val cache=object:LinkedHashMap<String,Pair<Long,List<Chapter22>>>(12,.75f,true){
        override fun removeEldestEntry(e:MutableMap.MutableEntry<String,Pair<Long,List<Chapter22>>>?)=size>14
    }
    private fun clean(text:String,limit:Int)=text.take(limit*2).replace(Regex("<[^>]+>")," ").replace(Regex("\\s+")," ").trim().take(limit).takeUnless{it=="null"}.orEmpty()
    fun parse(a:JSONArray,day:String,maze:Boolean=false):List<Chapter22>{
        return (0 until minOf(a.length(),3000)).mapNotNull{i->
            val o=a.optJSONObject(i)?:return@mapNotNull null
            val part=Part22(o.optInt("season"),o.optInt("number",o.optInt("episode")))
            val date=o.optString(if(maze)"airdate" else "released").ifBlank{o.optString("firstAired")}.take(10)
            if(!part.valid||date.length!=10||date>day||!date.matches(Regex("""\d{4}-\d{2}-\d{2}""")))return@mapNotNull null
            val image=if(maze)o.optJSONObject("image")?.optString("medium").orEmpty() else o.optString("thumbnail")
            val safe=image.takeIf{it.length<400&&(it.startsWith("https://episodes.metahub.space/")||it.startsWith("https://static.tvmaze.com/"))}.orEmpty()
            Chapter22(part,clean(o.optString("name"),90),o.optInt("runtime").takeIf{it in 1..600}?:0,safe,
                clean(o.optString(if(maze)"summary" else "overview"),300),date)
        }.distinctBy{it.part}.sortedBy{it.part}
    }
    fun load(e:CinemaEntry):List<Chapter22>{
        if(e.kind!="Сериал")return emptyList()
        val id=Russian191.local(e).imdb.ifBlank{e.id.removePrefix("cin-")}.takeIf{it.matches(Regex("tt[0-9]{6,12}"))}
        val maze=e.id.removePrefix("tvmaze-").toIntOrNull()?.takeIf{e.id.startsWith("tvmaze-")&&it>0}
        if(id==null&&maze==null)return emptyList()
        val key=id?:"maze$maze"
        val now=System.currentTimeMillis()
        synchronized(cache){cache[key]?.let{if(now-it.first in 0..(if(it.second.isEmpty())60000L else 3600000L))return it.second}}
        val result=runCatching{
            val mid=maze?:JSONObject(CinemaCatalog.json("https://api.tvmaze.com/lookup/shows?imdb=$id",host="api.tvmaze.com")).getInt("id")
            parse(JSONArray(CinemaCatalog.json("https://api.tvmaze.com/shows/$mid/episodes",host="api.tvmaze.com")),today191(),true)
        }.getOrNull()?.takeIf{it.isNotEmpty()}?:runCatching{
            require(id!=null)
            val obj=JSONObject(CinemaCatalog.json("https://v3-cinemeta.strem.io/meta/series/$id.json",host="v3-cinemeta.strem.io")).getJSONObject("meta")
            require(obj.optString("imdb_id",obj.optString("id"))==id)
            parse(obj.getJSONArray("videos"),today191())
        }.getOrDefault(emptyList())
        synchronized(cache){cache[key]=now to result}
        return result
    }
}

internal fun Film.pick22(c:Context,part:Part22?):Film{
    if(part==null||kind!="Сериал")return this
    val mark=Memory22.read(c,entry()).firstOrNull{it.part==part}
    if(mark==null&&webSeason==part.season&&webEpisode==part.number)return this
    return copy(webSeason=part.season,webEpisode=part.number,position=mark?.resume?:0,duration=mark?.duration?:0)
}
internal fun recentEpisode22(rows:List<Chapter22>,marks:List<Mark22>,since:String):Boolean{
    val last=marks.maxOfOrNull{it.part}?:return false
    return rows.any{it.date>=since&&it.part>last}
}

internal fun localPart22(title:String):Pair<String,Part22>?{
    val m=Regex("""(?i)^(.+?)[ ._-]+s(\d{1,3})e(\d{1,4})(?:[ ._-].*)?$""").matchEntire(title.trim())?:return null
    val part=Part22(m.groupValues[2].toInt(),m.groupValues[3].toInt())
    return if(part.valid)cleanTitle(m.groupValues[1]) to part else null
}
internal fun localSeries22(f:Film,all:List<Film>):List<Pair<Part22,Film>>{
    val match=localPart22(f.title)?:return emptyList()
    if(match.first.isBlank())return emptyList()
    return all.mapNotNull{item->
        val (key,part)=localPart22(item.title)?:return@mapNotNull null
        if(key==match.first&&WebProvider.entries.none{it.pageAllowed(item.url)})part to item else null
    }.sortedBy{it.first}
}
internal fun nextLocal22(f:Film,rows:List<Pair<Part22,Film>>,forward:Boolean):Film?{
    val here=localPart22(f.title)?.second?:return null
    val direct=here.copy(number=here.number+if(forward)1 else -1)
    val part=when{
        rows.any{it.first==direct}->direct
        forward&&rows.none{it.first.season==here.season&&it.first>here}->Part22(here.season+1,1)
        !forward&&here.number==1->rows.lastOrNull{it.first.season==here.season-1}?.first
        else->null
    }
    return rows.singleOrNull{it.first==part}?.second
}
internal enum class End22{WAIT,COUNTDOWN,ADVANCE,PAUSE}
internal fun endAction22(s:CinemaState,sleep:Boolean,auto:Boolean):End22{
    val left=s.duration-s.pos
    return when{
        s.duration<=120000||left !in 0L..10000L||s.seeking||s.error!=0||!s.playing&&!s.ended->End22.WAIT
        sleep->if(left<=1100||s.ended)End22.PAUSE else End22.WAIT
        !auto->End22.WAIT
        left<=650||s.ended->End22.ADVANCE
        else->End22.COUNTDOWN
    }
}
