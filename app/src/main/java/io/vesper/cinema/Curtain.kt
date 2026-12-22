package io.vesper.cinema

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay

internal fun reel17(pool:List<CinemaEntry>,winner:CinemaEntry):List<CinemaEntry> =
    pool.asSequence().filter{it.drawKey!=winner.drawKey&&it.poster.isNotEmpty()}
        .distinctBy{it.drawKey}.toList().shuffled().take(5)+winner

@Composable internal fun Roulette17(cards:List<CinemaEntry>,close:()->Unit){
    if(cards.isEmpty())return
    val enabled=Rei.enabled&&LocalOptics.current.effects&&motionAllowed(LocalContext.current)
    val index=remember(cards){Animatable(if(enabled)0f else cards.lastIndex.toFloat())}
    var locked by remember(cards){mutableStateOf(!enabled)}
    LaunchedEffect(cards){
        if(enabled){
            delay(110)
            index.animateTo(cards.lastIndex.toFloat(),tween(1150,easing=CubicBezierEasing(.12f,.4f,.22f,1f)))
            locked=true
        }
        delay(850)
        close()
    }
    Dialog(onDismissRequest=close){
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xff0d0e17)).clickable(onClick=close)
            .padding(vertical=20.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(14.dp)){
            Text(if(locked)"ВЫБОР ВЕЧЕРА" else "R O U L E T T E",color=lavender,letterSpacing=2.sp,fontSize=13.sp)
            Box(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(4.dp)),contentAlignment=Alignment.Center){
                cards.forEachIndexed{i,e->
                    Art(e,Modifier.width(116.dp).fillMaxHeight().graphicsLayer{
                        val d=i-index.value
                        val f=kotlin.math.abs(d).coerceIn(0f,1f)
                        translationX=d*size.width*1.07f
                        alpha=1f-.76f*f
                        scaleX=1f-.15f*f
                        scaleY=scaleX
                    }.clip(RoundedCornerShape(13.dp)))
                }
            }
            Text(if(locked)cards.last().title else "Кубик брошен",Modifier.padding(horizontal=18.dp),maxLines=1,overflow=TextOverflow.Ellipsis,color=Color.White,fontWeight=FontWeight.Bold)
        }
    }
}

internal data class Recap17(val evenings:Int,val watched:Long,val finished:Int,val mood:Mood?,val nights:Int,val marathon:Long)
internal fun recap17(log:List<Session>):Recap17{
    val real=log.filter{it.watched>0}
    val evenings=real.groupBy{it.evening}
    return Recap17(evenings.size,real.sumOf{it.watched},real.filter{it.finished}.distinctBy{it.filmId}.size,
        real.mapNotNull{it.category}.groupingBy{it}.eachCount().maxByOrNull{it.value}?.key,
        real.filter{(it.time.substringBefore(':').toIntOrNull()?:-1) in 2..5}.distinctBy{it.evening}.size,
        evenings.values.maxOfOrNull{rows->rows.sumOf{it.watched}}?:0)
}
@Composable internal fun Recap17Pane(log:List<Session>){
    val info=remember(log){recap17(log)}
    Text("V E S P E R    /    I D",color=lavender,fontWeight=FontWeight.Bold)
    if(info.evenings==0){Text("Твой первый сеанс ещё впереди.");return}
    Text(span(info.watched),fontSize=30.sp,fontWeight=FontWeight.Bold)
    Text("Вечеров  ·  ${info.evenings}\nФильмов досмотрено  ·  ${info.finished}\nСамый долгий вечер  ·  "+span(info.marathon),lineHeight=24.sp)
    info.mood?.let{Text("Любимый режим   /   "+it.title,color=lavender)}
    Text((if(info.nights>=3)"✦" else "○")+"   Бессонница   ·   ${minOf(info.nights,3)}/3")
    Text("Три вечера со стартом с 02:00 до 05:59.",fontSize=13.sp,color=Color.LightGray)
    Text((if(info.marathon>=4*3600000L)"✦" else "○")+"   Горизонт событий")
    Text("Четыре часа просмотра за один вечер.",fontSize=13.sp,color=Color.LightGray)
    if(info.finished>=13){
        Canvas(Modifier.fillMaxWidth().height(84.dp)){
            val y=size.height*.68f
            val x=size.width/14
            for(i in 1..13){
                val a=if(i==7)1f else .24f+.1f*(i%4)
                val p=androidx.compose.ui.geometry.Offset(x*i,y-(if(i==7)1.9f else 1.1f+.24f*(i%3))*x)
                drawCircle(Brush.radialGradient(listOf(lavender.copy(a),Color.Transparent),p,x*.65f),x*.65f,p)
                drawCircle(Color.White.copy(a),x*.09f,p)
            }
            drawLine(lavender,androidx.compose.ui.geometry.Offset(x*.5f,y),androidx.compose.ui.geometry.Offset(size.width-x*.5f,y),1.2f)
        }
        Text("Тайная вечеря   /   Все тринадцать в сборе.",color=lavender)
    }
    Text("По сохранённому журналу на этом устройстве.",color=Color.LightGray,fontSize=12.sp)
}

// Only a newly completed session can raise the end card. Never reopen it on cold start.
@Composable internal fun Afterglow17(sessions:List<Session>,films:List<Film>,store:EclipsePrefs,again:()->Unit){
    val last=sessions.firstOrNull()
    var seen by remember{mutableStateOf(last?.takeIf{it.finished}?.uid)}
    var show by remember{mutableStateOf<Session?>(null)}
    LaunchedEffect(last){
        if(last!=null&&last.finished&&last.uid!=seen){
            seen=last.uid
            if(last.watched>=60000L&&store.bool("afterglow",true))show=last
        }
    }
    val session=show?:return
    val entry=films.firstOrNull{it.id==session.filmId}?.entry()
    var mark by remember(session){mutableIntStateOf(if(entry==null)-1 else store.rating(entry.stamp))}
    AlertDialog(onDismissRequest={show=null},title={Text("AFTERGLOW",letterSpacing=3.sp,color=lavender)},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(9.dp)){
            Text(session.title,fontSize=20.sp,fontWeight=FontWeight.Bold)
            Text("Начали в "+session.time+"   ·   Смотрели "+span(session.watched))
            if(entry!=null){
                Row(Modifier.fillMaxWidth()){
                    for(i in 1..5)TextButton(onClick={
                        mark=if(mark==i)-1 else i
                        store.rate(entry.stamp,mark)
                    },modifier=Modifier.weight(1f),contentPadding=PaddingValues(0.dp)){
                        Text(if(i<=mark)"★" else "☆",fontSize=26.sp,color=lavender)
                    }
                }
                Text(if(mark<0)"Как фильм?" else verdicts[mark])
            }
        }
    },confirmButton={TextButton(onClick={show=null;again()}){Text("Ещё один?")}},
    dismissButton={TextButton(onClick={show=null}){Text("На сегодня всё")}})
}

private val sagas=linkedMapOf(
    "Чужой" to listOf("Прометей|Prometheus","Чужой Завет|Alien Covenant","Чужой|Alien","Чужой Ромул|Alien Romulus","Чужие|Aliens","Чужой 3|Alien 3","Чужой 4 Воскрешение|Alien Resurrection"),
    "Тёмный рыцарь" to listOf("Бэтмен Начало|Batman Begins","Тёмный рыцарь|The Dark Knight","Тёмный рыцарь Возрождение легенды|The Dark Knight Rises"),
    "Назад в будущее" to listOf("Назад в будущее|Back to the Future","Назад в будущее 2|Back to the Future Part II","Назад в будущее 3|Back to the Future Part III"),
    "Дюна" to listOf("Дюна|Dune","Дюна Часть вторая|Дюна 2|Dune Part Two"),
    "Хоббит" to listOf("Хоббит Нежданное путешествие","Хоббит Пустошь Смауга","Хоббит Битва пяти воинств"),
    "Джон Уик" to listOf("Джон Уик|John Wick","Джон Уик 2|John Wick Chapter 2","Джон Уик 3|John Wick Chapter 3 Parabellum","Джон Уик 4|John Wick Chapter 4"),
    "Гарри Поттер" to listOf("Философский камень","Тайная комната","Узник Азкабана","Кубок огня","Орден Феникса","Принц полукровка","Дары смерти Часть первая","Дары смерти Часть вторая").map{"Гарри Поттер и "+it}
)
internal fun universes17(entries:List<CinemaEntry>):Map<String,List<Pair<Int,CinemaEntry>>>{
    val byName=buildMap<String,CinemaEntry>{
        for(e in entries){
            if(e.kind=="Сериал")continue
            for(name in listOf(e.title,e.original)){
                if(name.isBlank())continue
                val key=cleanTitle(name)
                if(key in setOf("дюна","dune")&&e.year!="2021")continue
                if(key !in this)put(key,e)
            }
        }
    }
    return sagas.mapValues{(_,series)->
        series.mapIndexedNotNull{index,t->
            t.split('|').firstNotNullOfOrNull{byName[cleanTitle(it)]}?.let{index+1 to it}
        }
    }.filterValues{it.size>=2}
}
@Composable internal fun Universe17(entries:List<CinemaEntry>,select:(CinemaEntry)->Unit){
    val stories=remember(entries){universes17(entries)}
    if(stories.isEmpty()){Text("В этой подборке пока нет серий из двух и более фильмов.");return}
    var key by remember(stories){mutableStateOf(stories.keys.first())}
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        for(name in stories.keys)OutlinedButton(onClick={key=name}){Text(if(name==key)"✓   "+name else name)}
    }
    Text("Порядок событий   /   "+key,color=lavender)
    for((n,movie) in stories.getValue(key)){
        TextButton(onClick={select(movie)},modifier=Modifier.fillMaxWidth()){
            Text(n.toString().padStart(2,'0')+"   "+movie.title,Modifier.weight(1f),color=Color.White)
            Text(movie.year,color=lavender)
        }
    }
    Text("Показаны только части из текущего каталога. Нумерация сохраняет места пропущенных фильмов.",fontSize=13.sp,color=Color.LightGray)
}
