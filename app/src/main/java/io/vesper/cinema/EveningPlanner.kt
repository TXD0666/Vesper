package io.vesper.cinema
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.activity.compose.BackHandler
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import org.json.JSONObject
import org.json.JSONArray
import kotlin.math.*

@Composable internal fun EveningPlanner(page:String,initial:EveningPick,presets:List<EveningPick>,rows:List<CinemaEntry>,
    seen:Set<String>,store:EclipsePrefs,close:()->Unit,open:(CinemaEntry,String)->Unit){
    var preset by remember{mutableStateOf(initial)}
    var h by remember{mutableIntStateOf(4)}
    var gap by remember{mutableIntStateOf(10)}
    var goal by remember{mutableStateOf("")}
    var limit by remember{mutableIntStateOf(0)}
    var brain by remember{mutableIntStateOf(0)}
    var seed by remember{mutableIntStateOf(kotlin.random.Random.nextInt())}
    val moods=mapOf("Посмеяться" to setOf("Комедия"),"Адреналин" to setOf("Боевик","Криминал","Триллер"),
        "Пощекотать нервы" to setOf("Ужасы","Триллер"),"В другой мир" to setOf("Фантастика","Фэнтези","Приключения"))
    val pool=remember(rows,preset,goal,limit,brain,seed,seen){
        rows.filter{e->preset.rule.accepts(e,seen)&&(limit==0||e.lengthMin in 1..limit)&&
            (goal.isBlank()||e.tags.any{it in moods.getValue(goal)})&&(page!="План"||e.lengthMin>0)}
            .let{store.recommend(it,preset.rule,kotlin.random.Random(seed))}.sortedByDescending{e->
                (if(e.title.russian())4 else 0)+(if(e.id !in seen)2 else 0)+(if(e.lengthMin>=60)1 else 0)+
                (if(brain==1&&e.tags.any{it in setOf("Детектив","Триллер","Драма")})10 else if(brain==2&&e.tags.any{it in setOf("Комедия","Боевик")})10 else 0)
            }
    }
    val mode=preset.mood?.name.orEmpty()
    val empty="Подходящих фильмов нет. Попробуй другую подборку или измени фильтры режима."
    HubFrame(when(page){"План"->"Программа вечера";"CHAOS"->"Слепой выбор";else->"Что сегодня смотрим?"},if(page=="План")"QUEUE" else page,close){
        PresetRow(presets+EveningPick("Все",PickRule()),preset.name){preset=it}
        Note(preset.rule.summary+"   ·   "+pool.size)
        when(page){
            "CHAOS"->{
                val e=pool.firstOrNull()
                Box(Modifier.fillMaxWidth().height(222.dp).clip(tile).background(nightPanel)){
                    Collide(Modifier.matchParentSize())
                    Text("?",Modifier.align(Alignment.Center),fontSize=82.sp,fontWeight=FontWeight.Black)
                }
                if(e==null)Note(empty)else{
                    H2(listOf(e.year,e.runtime,e.rating.takeIf{it.isNotBlank()}?.let{"★ $it"}.orEmpty()).filter{it.isNotEmpty()}.joinToString("   ·   "))
                    Note("Вы добровольно отказываетесь от права выбора. Последствия могут длиться до трёх часов.")
                    Solid("Я принимаю свою судьбу"){store.increment("chaos");open(e,mode)}
                    OutlinedButton(onClick={seed++},modifier=Modifier.fillMaxWidth()){Text("Другой жребий")}
                }
            }
            "План"->{
                H2("Сколько времени есть?")
                Options{listOf(2,3,4,5,6,8).forEach{n->Pill("$n ч",h==n){h=n}}}
                H2("Перерыв между фильмами")
                Options{listOf(0,5,10,15,20).forEach{n->Pill("$n мин",gap==n){gap=n}}}
                val picks=remember(pool,h,gap){schedule(pool,h*60,gap)}
                val start=remember(seed,h,gap){System.currentTimeMillis()}
                if(picks.isEmpty())Note(empty)
                picks.forEachIndexed{i,e->
                    val time=start+60000L*(picks.take(i).sumOf{it.lengthMin}+gap*i)
                    Kicker(clockAt(time)+"  —  "+clockAt(time+e.lengthMin*60000L))
                    FilmCard(e){open(e,mode)}
                }
                Solid("Сохранить на главной",picks.isNotEmpty()){store.saveList("queue",picks);close()}
                OutlinedButton(onClick={seed++},modifier=Modifier.fillMaxWidth()){Text("Другой порядок")}
            }
            else->{
                H2("Настроение")
                Options{moods.keys.forEach{v->Pill(v,goal==v){goal=if(goal==v)"" else v}}}
                H2("Время")
                Options{listOf(0,90,120,150).forEach{n->Pill(if(n==0)"Хоть до утра" else "$n мин",limit==n){limit=n}}}
                H2("Сколько сил на сюжет?")
                Options{listOf("Любой","Я всё понимаю","Кто эти люди?").forEachIndexed{i,t->Pill(t,brain==i){brain=i}}}
                Solid("Перемешать",pool.size>1){seed++}
                if(pool.isEmpty())Note(empty)
                pool.take(5).forEach{e->FilmCard(e){open(e,mode)}}
            }
        }
    }
}

