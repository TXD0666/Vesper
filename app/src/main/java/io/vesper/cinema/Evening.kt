package io.vesper.cinema

import android.content.Context
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.text.SimpleDateFormat
import java.util.UUID

internal enum class Mood(val title:String,val badge:String,val genres:List<String>){
    BEER("Если немного пива","Пиво",listOf("Комедия","Детектив","Приключения","Мелодрама")),
    VODKA("Если уже водка","Водка",listOf("Боевик","Криминал","Комедия","Триллер")),
    OBLIVION("OBLIVION","OBLIVION",listOf("Фантастика","Фэнтези","Ужасы","Нуар"));

    fun accepts(e:CinemaEntry):Boolean {
        if(e.kind=="Сериал")return false
        if(e.id=="mos-kin-dza-dza"||e.id=="open-18"||e.id=="open-9")return this==OBLIVION
        if(this==VODKA&&e.genre.startsWith("Комедия")&&
            !e.genre.contains("Боевик")&&!e.id.startsWith("mos-"))return false
        return genres.any{e.genre.contains(it,true)}
    }
}

internal fun choices(entries:List<CinemaEntry>,seen:List<String>,current:String):List<CinemaEntry>{
    val distinct=entries.distinctBy{it.id}
    val rest=distinct.filter{it.id!=current}.ifEmpty{distinct}
    val used=seen.withIndex().associate{it.value to it.index}
    return rest.shuffled().sortedByDescending{used[it.id]?:Int.MAX_VALUE}
}

internal class Roulette(context:Context){
    private val prefs=context.getSharedPreferences("rolls",0)
    fun pool(entries:List<CinemaEntry>,current:String):List<CinemaEntry> =
        choices(entries,prefs.getString("seen","").orEmpty().lines(),current)
    fun remember(id:String){
        val seen=prefs.getString("seen","").orEmpty().lines()
        prefs.edit().putString("seen",(listOf(id)+seen).distinct().take(80).joinToString("\n")).apply()
    }
    fun clear(){prefs.edit().clear().apply()}
}

internal data class ShelfFilter(
    val genre:String="",val kind:String="Все",val sort:String="По популярности",
    val from:String="",val to:String="",val playable:Boolean=false,val unwatched:Boolean=false
){
    fun apply(rows:List<CinemaEntry>,watched:Set<String>):List<CinemaEntry>{
        val allowed=rows.filter{e->
            (genre.isBlank()||e.genre.contains(genre,true)||genre=="Мультфильм"&&e.kind==genre)&&
            (kind=="Все"||e.kind==kind)&&(!playable||e.streams.isNotEmpty())&&
            (!unwatched||e.id !in watched)&&
            (from.length!=4||e.year>=from)&&(to.length!=4||e.year.isNotBlank()&&e.year<=to)
        }
        return when(sort){
            "Сначала новые"->allowed.sortedByDescending{it.released.ifBlank{it.year}}
            "Сначала старые"->allowed.sortedBy{it.released.ifBlank{it.year.ifBlank{"9999"}}}
            "По рейтингу"->allowed.sortedByDescending{it.rating.toDoubleOrNull()?:-1.0}
            "Сначала короткие"->allowed.sortedBy{it.runtime.substringBefore(" ").toIntOrNull()?:Int.MAX_VALUE}
            "По названию"->allowed.sortedBy{it.title.lowercase(Locale.ROOT)}
            else->allowed.sortedByDescending{it.popularity}
        }
    }
}

internal fun mergeCatalog(data:List<CinemaEntry>):List<CinemaEntry>{
    val aliases=mutableMapOf<String,String>()
    val rows=linkedMapOf<String,CinemaEntry>()
    for(raw in data){
        val e=Russian191.local(raw)
        val tags=if(e.year.isBlank())emptyList() else listOf(e.title,e.original).map(::cleanTitle)
            .filter{it.isNotBlank()}.map{e.year+"-"+(e.kind=="Сериал")+"-"+it}
        val identity=if(e.imdb.isBlank())null else "imdb:"+e.imdb+":"+(e.kind=="Сериал")
        val key=identity?.let{aliases[it]}?:tags.firstNotNullOfOrNull{tag->
            aliases[tag]?.takeIf{k->e.imdb.isBlank()||rows[k]?.imdb.isNullOrBlank()||rows[k]?.imdb==e.imdb}
        }?:e.id
        if(identity!=null)aliases[identity]=key
        val prev=rows[key]
        rows[key]=prev?.enrich(e)?:e
        tags.forEach{aliases[it]=key}
    }
    return rows.values.toList()
}

internal fun eveningDate(start:Long,zone:TimeZone=TimeZone.getDefault()):String{
    val c=Calendar.getInstance(zone).apply{timeInMillis=start}
    if(c.get(Calendar.HOUR_OF_DAY)<6)c.add(Calendar.DAY_OF_MONTH,-1)
    return SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).apply{timeZone=zone}.format(c.time)
}
internal fun clockAt(start:Long,zone:TimeZone=TimeZone.getDefault())=
    SimpleDateFormat("HH:mm",Locale.ROOT).apply{timeZone=zone}.format(start)
internal fun span(ms:Long):String {
    val m=ms/60000
    return when{
        m>=60->(m/60).toString()+" ч "+(m%60)+" мин"
        m>0->m.toString()+" мин"
        else->(ms/1000).toString()+" с"
    }
}

internal data class Session(
    val uid:String,val filmId:String,val title:String,val mood:String,val start:Long,
    val evening:String,val time:String,val watched:Long=0,val position:Long=0,val duration:Long=0,
    val finished:Boolean=false
){
    val category get()=Mood.entries.firstOrNull{it.name==mood}
    val progress get()=when{finished->100;duration>0->(position*100/duration).coerceIn(0,99).toInt();else->0}
    fun toJson()=JSONObject().put("uid",uid).put("film",filmId).put("title",title).put("mood",mood)
        .put("start",start).put("date",evening).put("time",time).put("watched",watched)
        .put("position",position).put("duration",duration).put("finished",finished).toString()
    companion object{
        fun from(o:JSONObject)=Session(o.getString("uid"),o.getString("film"),o.getString("title"),
            o.optString("mood"),o.getLong("start"),o.getString("date"),o.getString("time"),
            o.optLong("watched"),o.optLong("position"),o.optLong("duration"),o.optBoolean("finished"))
    }
}
internal fun commentary(s:Session,before:List<Session>):String=when{
    before.any{it.filmId==s.filmId}->"Кажется, мы это уже видели."
    s.category==Mood.OBLIVION&&before.none{it.category==Mood.OBLIVION}->"Вы вошли в астрал."
    s.category==Mood.BEER&&before.any{it.category==Mood.OBLIVION}->"Попытка вернуться на Землю."
    s.category==Mood.VODKA&&before.any{it.category==Mood.BEER}->"Здесь показания свидетелей расходятся."
    s.category==Mood.BEER&&before.isEmpty()->"Всё начиналось культурно."
    s.category==Mood.OBLIVION->"Связь с Землёй потеряна."
    s.category==Mood.VODKA->"Сюжет становится крепче."
    s.finished->"Кто-то всё-таки дождался титров."
    s.time.take(2).toIntOrNull() in 0..4&&s.progress in 1..10->"Похоже, дальше фильм смотрел телевизор."
    s.watched<120000->"Заставку посмотрели. Уже неплохо."
    else->"А вот это место стоит запомнить."
}

internal class WatchClock {
    private var since:Long?=null
    var total=0L
        private set
    fun update(playing:Boolean,now:Long):Long{
        since?.let{total+=(now-it).coerceAtLeast(0)}
        since=if(playing)now else null
        return total
    }
}
internal class Journal(context:Context){
    private val p=context.applicationContext.getSharedPreferences("vesper_evenings",0)
    fun all()=p.all.values.mapNotNull{runCatching{Session.from(JSONObject(it as String))}.getOrNull()}
        .sortedByDescending{it.start}
    fun get(id:String)=p.getString(id,null)?.let{runCatching{Session.from(JSONObject(it))}.getOrNull()}
    fun begin(f:Film,mood:String):Session{
        val now=System.currentTimeMillis()
        if(p.all.size>=350){
            val edit=p.edit()
            all().drop(320).forEach{edit.remove(it.uid)}
            edit.apply()
        }
        return Session(UUID.randomUUID().toString(),f.id,f.title,mood,now,eveningDate(now),clockAt(now)).also{save(it)}
    }
    fun save(s:Session){p.edit().putString(s.uid,s.toJson()).apply()}
    fun clear(){p.edit().clear().apply()}
}
