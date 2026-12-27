package io.vesper.cinema

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.util.Calendar

internal fun today191(c:Calendar=Calendar.getInstance())=
    java.text.SimpleDateFormat("yyyy-MM-dd",java.util.Locale.ROOT).format(c.time)

private val nonFiction191=setOf("Документальный","Реалити-шоу","Телешоу","Концерт","Короткометражный","Новости","Ток-шоу","Игра")
private val special191=Regex("""(?i)(?:\b(?:documentary|docu[- ]?series|non-fiction|stand[- ]up special|reality[- ]tv|behind the scenes|фильм о фильме|телешоу|детский мультсериал|concert film|concert tour|in concert|reality show|документальн[а-яё]*|концерт(?:ный|ная|ное)?|реалити-шоу|стендап|короткометражн[а-яё]*)\b|(?<!\d)[06]\+(?!\d))""")
internal data class Taste191(
    val minScore:Int=65, val animation:Boolean=false, val anime:Boolean=false, val foreign:Boolean=true,
    val family:Boolean=false, val exclude:Set<String> = emptySet(), val date:String=today191()
){
    fun accepts(e:CinemaEntry):Boolean{
        val y=e.year.toIntOrNull()?:return false
        if(y>date.take(4).toInt()||e.released.isNotBlank()&&e.released>date)return false
        if(e.released.isBlank()&&e.year==date.take(4)&&e.score19()==0.0)return false
        if(e.votes in 1..99||e.score19()*10<minScore||foreign&&e.domestic18||e.lengthMin in 1..39&&e.kind!="Сериал")return false
        val tags=e.tags+listOfNotNull(canonicalGenre(e.kind).takeIf{it in setOf("Мультфильм","Детский","Семейный","Аниме")})
        if(tags.isEmpty()||tags.any{it in exclude||it in nonFiction191}||canonicalGenre(e.kind) in nonFiction191)return false
        if("Аниме" in tags){if(!anime)return false}
        else if("Мультфильм" in tags&&!animation)return false
        if(!family&&("Детский" in tags||"Семейный" in tags||"Сказка" in tags))return false
        if(tags.size==1&&"Музыка" in tags)return false
        if(special191.containsMatchIn(e.title+" "+e.original+" "+e.genre+" "+e.overview.take(100)))return false
        return true
    }
}
internal fun EclipsePrefs.taste191()=Taste191(
    minScore=score191,animation=!bool("noCartoon14",true),anime=bool("anime191"),foreign=bool("foreign191",true),
    family=bool("family191"),exclude=genreNames.values.filter{bool("exclude191.$it")}.toSet()
)

@Composable internal fun TastePanel191(store:EclipsePrefs,tv:Boolean){
    val revision=store.rev
    val flags=listOf("foreign191" to "Только зарубежные, если страна известна",
        "noCartoon14" to "Исключить мультфильмы","anime191" to "Разрешить аниме","family191" to "Разрешить семейное и детское кино")
    val selectedScore=remember(revision){store.score191}
    Text("Минимальный рейтинг",color=Color.White)
    LazyRow(horizontalArrangement=Arrangement.spacedBy(7.dp)){
        for(n in listOf(0,55,60,65,70,75,80))item{
            val label=if(n==0)"Любой" else (n/10f).toString().replace('.',',')
            if(tv)Chip13(label,white=n==selectedScore){store.score191=n}
            else Pill(label,n==selectedScore){store.score191=n}
        }
    }
    for((key,name) in flags){
        val value=store.bool(key,key=="foreign191"||key=="noCartoon14")
        if(tv)Chip13((if(value)"✓  " else "")+name){store.set(key,!value)}
        else LineChoice(name,value){store.set(key,it)}
    }
    Text("Не предлагать жанры",color=Color.White)
    LazyRow(horizontalArrangement=Arrangement.spacedBy(7.dp)){
        genreNames.values.distinct().filterNot{it in nonFiction191||it in listOf("Аниме","Семейный","Мультфильм")}.forEach{g->item{
            val key="exclude191.$g"
            val on=remember(revision){store.bool(key)}
            if(tv)Chip13(g,white=on){store.set(key,!on)} else Pill(g,on){store.set(key,!on)}
        }}
    }
    Text("Если известно число оценок, учитываем фильмы от 100 голосов. Эти настройки влияют на рекомендации, случайный выбор и DUEL. В поиске и каталоге доступны все жанры.",color=Color(0xffc7c7d4))
}
