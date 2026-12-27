package io.vesper.cinema
import android.content.Context
import androidx.compose.runtime.*
import org.json.*
import java.util.Calendar

internal val yearNow get()=Calendar.getInstance().get(Calendar.YEAR)
internal fun canonicalGenre(value:String):String{
    val word=value.trim()
    return when(word.lowercase()){
        "мелодрама","романтика","romance","романтический"->"Мелодрама"
        "боевики","экшен"->"Боевик"
        "анимация","мультсериал","детский мультсериал","animated series","animated short","cartoon series","мультипликация","мультфильмы","мультфильм","cartoon","cartoons","animated","animation","animated film","мультик","мультики"->"Мультфильм"
        "документальное","документальное кино","документалистика","документальный фильм","документальный сериал","documentary","documentaries","docuseries","docu-series","docu series","non-fiction","nonfiction","документалистика и история","документалка","документальные фильмы"->"Документальный"
        "детский","детям","детское","children","kids","для детей","детские фильмы","children’s"->"Детский"
        "реалити","reality","reality-tv","reality tv","reality show"->"Реалити-шоу"
        "game-show","game show"->"Игра"
        "телешоу","тв-шоу","телепередача","variety"->"Телешоу"
        "ток-шоу","talk-show","talk show"->"Ток-шоу"
        "новости","news"->"Новости"
        "короткометражка","короткометражный фильм"->"Короткометражный"
        "концерт","concert","concert film","music video","концертный фильм"->"Концерт"
        "исторический"->"История"
        "сказка"->"Сказка"
        else->genreNames.entries.firstOrNull{it.key.equals(word,true)||it.value.equals(word,true)}?.value?:word
    }
}
internal val CinemaEntry.tags get()=(genre.split(',', '/', ';','·','|').filter{it.isNotBlank()}.map(::canonicalGenre)+
    if(kind=="Мультфильм")listOf("Мультфильм")else emptyList()).toSet()
internal val CinemaEntry.lengthMin get()=minutes15(runtime.trim())
internal val CinemaEntry.stamp get()=cleanTitle(original.ifBlank{title})+"|"+year+"|"+(kind=="Сериал")
internal fun JSONObject.strings(key:String):Set<String>{
    val arr=optJSONArray(key)?:return emptySet()
    return (0 until arr.length()).map{arr.optString(it)}.filter{it.isNotBlank()}.toSet()
}
internal data class PickRule(val include:Set<String> = emptySet(),val omit:Set<String> = emptySet(),
    val from:Int=0,val to:Int=0,val rating:Int=0,val maxMinutes:Int=0,val unseen:Boolean=false,
    val direct:Boolean=false,val kind:String="Без сериалов",val all:Boolean=false){
    fun accepts(e:CinemaEntry,seen:Set<String>):Boolean{
        if(kind=="Без сериалов"&&e.kind=="Сериал"||kind=="Только сериалы"&&e.kind!="Сериал"||kind=="Только фильмы"&&e.kind!="Фильм")return false
        if(unseen&&(e.id in seen||e.stamp in seen)||direct&&e.streams.isEmpty())return false
        val y=e.year.toIntOrNull()
        if((from>0||to>0)&&(y==null||y<from||to>0&&y>to))return false
        if(rating>0&&(e.rating.replace(',','.').toDoubleOrNull()?:0.0)*10<rating)return false
        if(maxMinutes>0&&e.lengthMin !in 1..maxMinutes)return false
        if(include.isEmpty()&&omit.isEmpty())return true
        val tags=e.tags
        if(tags.isEmpty()||tags.any{it in omit})return false
        return include.isEmpty()||if(all)tags.containsAll(include)else tags.any{it in include}
    }
    fun cycle(genre:String)=when(genre){
        in include->copy(include=include-genre,omit=omit+genre)
        in omit->copy(omit=omit-genre)
        else->copy(include=include+genre)
    }
    fun json()=JSONObject().put("yes",JSONArray(include)).put("no",JSONArray(omit)).put("from",from).put("to",to)
        .put("rating",rating).put("minutes",maxMinutes).put("unseen",unseen).put("direct",direct).put("kind",kind).put("all",all)
    val summary get()=listOf(include.joinToString(if(all)" + " else " / ").ifEmpty{"Все жанры"},
        if(from+to==0)"" else (if(from==0)"…" else  from.toString())+"–"+(if(to==0)"…" else  to.toString())).filter{it.isNotEmpty()}.joinToString(" · ")
    companion object{
        fun from(o:JSONObject)=PickRule(o.strings("yes"),o.strings("no"),o.optInt("from"),o.optInt("to"),o.optInt("rating"),
            o.optInt("minutes"),o.optBoolean("unseen"),o.optBoolean("direct"),o.optString("kind","Без сериалов"),o.optBoolean("all"))
        fun defaults(m:Mood)=when(m){
            Mood.BEER->PickRule(setOf("Боевик","Комедия","Криминал"),setOf("Мелодрама","Ужасы"),1990)
            Mood.VODKA->PickRule(setOf("Боевик","Криминал","Триллер"),setOf("Мелодрама"),1980)
            Mood.OBLIVION->PickRule(setOf("Фантастика","Фэнтези","Ужасы","Нуар","Триллер"),setOf("Мелодрама"))
        }
    }
}

internal data class EveningPick(val name:String,val rule:PickRule,val mood:Mood?=null)
internal val verdicts=listOf("Не помню","Кто это вообще включил?","Зря потратили вечер","Под пиво сойдёт","Хорошо пошло","Абсолютное кино")
internal class EclipsePrefs(context:Context){
    private val p=context.applicationContext.getSharedPreferences("eclipse",0)
    private fun getObject(key:String)=runCatching{JSONObject(p.getString(key,"{}")!!)}.getOrDefault(JSONObject())
    private val rules=getObject("presets")
    private val counters=getObject("counters")
    private val ratings=getObject("ratings")
    private val hidden=getObject("hidden")
    var rev by mutableIntStateOf(0)
        private set
    fun presets():List<EveningPick> = Mood.entries.map{m->EveningPick(m.title,rules.optJSONObject(m.title)?.let(PickRule::from)?:PickRule.defaults(m),m)}+
        rules.keys().asSequence().filter{k->Mood.entries.none{it.title==k}}.map{EveningPick(it,PickRule.from(rules.getJSONObject(it)))}.toList()
    private fun save(key:String,obj:JSONObject){p.edit().putString(key,obj.toString()).apply();rev++}
    fun edit(name:String,rule:PickRule?){if(rule==null)rules.remove(name)else rules.put(name,rule.json());save("presets",rules)}
    fun block(key:String,title:String){if(hidden.has(key))hidden.remove(key)else hidden.put(key,title);save("hidden",hidden)}
    fun excluded()=hidden.keys().asSequence().associateWith{hidden.optString(it)}
    fun allows(e:CinemaEntry):Boolean{
        if(e.id.startsWith("open-"))return false
        if(hidden.length()==0)return true
        if(hidden.has(e.stamp)||hidden.has("id="+e.id)||hidden.has("year="+e.year))return false
        if(e.tags.any{hidden.has("genre="+it)})return false
        return e.people.split('·',',').none{it.isNotBlank()&&hidden.has("person="+cleanTitle(it))}
    }
    fun rate(key:String,i:Int){if(i<0)ratings.remove(key)else ratings.put(key,i);save("ratings",ratings)}
    fun rating(key:String)=ratings.optInt(key,-1)
    fun totalRatings()=ratings.keys().asSequence().count{ratings.optInt(it)>0}
    fun increment(key:String){counters.put(key,count(key)+1);save("counters",counters)}
    fun count(key:String)=counters.optInt(key)
    fun clearHistory(){counters.remove("forgot");save("counters",counters)}
    var score191:Int
        get()=p.getInt("score191",65).coerceIn(0,100)
        set(value){p.edit().putInt("score191",value).apply();rev++}
    val era get()=p.getInt("era",0).coerceIn(0,4)
    val low get()=p.getInt("low",2000)
    val high get()=p.getInt("high",yearNow)
    fun epoch(i:Int,a:Int=low,b:Int=high){p.edit().putInt("era",i).putInt("low",minOf(a,b)).putInt("high",maxOf(a,b)).apply();rev++}
    fun bool(key:String,default:Boolean=false)=p.getBoolean(key,default)
    fun set(key:String,v:Boolean){p.edit().putBoolean(key,v).apply();rev++}
    fun loadList(key:String):List<CinemaEntry> = runCatching{CatalogVault.readArray(JSONArray(p.getString("list."+key,"[]")))}.getOrDefault(emptyList())
    fun saveList(key:String,list:List<CinemaEntry>){
        val a=JSONArray()
        list.take(100).forEach{a.put(CatalogVault.encode(it))}
        p.edit().putString("list."+key,a.toString()).apply();rev++
    }
    fun collections()=p.all.keys.filter{it.startsWith("list.c:")}.map{it.removePrefix("list.c:")}.sorted()
    fun removeCollection(name:String){p.edit().remove("list.c:"+name).apply();rev++}
    fun toggleList(key:String,e:CinemaEntry){
        val list=loadList(key)
        saveList(key,if(list.any{sameWork(e,it)})list.filterNot{sameWork(e,it)}else listOf(e)+list)
    }
}

internal val variants=listOf("Классика","Блиц","Вслепую","Король горы","Битва эпох","Второй шанс")
internal data class Contest(val waiting:List<CinemaEntry>,val reserve:List<CinemaEntry>,val mode:String,
    val size:Int,val promoted:List<CinemaEntry> = emptyList(),val round:Int=1,val log:List<String> = emptyList(),
    val losers:List<CinemaEntry> = emptyList(),val extra:Boolean=false){
    val done get()=waiting.size<2
    val hasWinner get()=waiting.size==1
    val stage get()=when{
        done->if(hasWinner)"Победитель вечера" else "Никто не выжил"
        mode=="Король горы"&&waiting.size>2->"На троне"
        waiting.size+2*promoted.size==2->"Финал"
        waiting.size+2*promoted.size==4->"Полуфинал"
        else->"Раунд "+round
    }
    fun vote(index:Int):Contest{
        if(done||index !in -1..1)return this
        val pair=waiting.take(2)
        val chosen=pair.getOrNull(index)
        val entries=log+(pair[0].title+"  ×  "+pair[1].title+"   →   "+(chosen?.title?:"Оба мимо"))
        if(chosen==null&&reserve.size>=2)return copy(waiting=reserve.take(2)+waiting.drop(2),reserve=reserve.drop(2),log=entries)
        val next=waiting.drop(2)
        if(mode=="Король горы")return copy(waiting=listOfNotNull(chosen)+next,log=entries,round=round+1)
        val out=if(mode=="Второй шанс"&&!extra&&chosen!=null)losers+pair[1-index] else losers
        val passed=promoted+listOfNotNull(chosen)
        if(next.size>=2)return copy(waiting=next,promoted=passed,log=entries,losers=out)
        val winners=passed+next
        if(mode=="Второй шанс"&&!extra&&winners.size==1&&out.isNotEmpty()){
            return copy(waiting=winners+out.first(),extra=true,log=entries,promoted=emptyList(),round=round+1)
        }
        return copy(waiting=winners,promoted=emptyList(),losers=out,round=round+1,log=entries)
    }
    companion object{
        fun create(rows:List<CinemaEntry>,size:Int,mode:String):Contest{
            val all=rows.distinctBy{it.stamp}
            require(size in listOf(4,8,16,32)&&all.size>=size)
            val deck=if(mode=="Битва эпох"){
                val sorted=all.sortedBy{it.year}
                sorted.take(size/2).zip(sorted.takeLast(size/2)).flatMap{listOf(it.first,it.second)}
            }else all.take(size)
            return Contest(deck,(all-deck.toSet()).take(24),mode,size)
        }
    }
}

internal fun schedule(list:List<CinemaEntry>,budget:Int,gap:Int):List<CinemaEntry>{
    val out=mutableListOf<CinemaEntry>()
    var remaining=budget
    for(e in list.distinctBy{it.stamp}){
        if(e.lengthMin !in 1..remaining)continue
        out+=e;remaining-=e.lengthMin+gap
        if(remaining<=0||out.size>=12)break
    }
    return out
}

