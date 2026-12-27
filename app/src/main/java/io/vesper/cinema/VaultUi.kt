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

internal data class Relic(val title:String,val detail:String,val amount:Int,val goal:Int,val tier:Int=0,val secret:Boolean=false){
    val earned get()=amount>=goal
}
internal fun trophies(sessions:List<Session>,films:List<Film>,store:EclipsePrefs):List<Relic>{
    val done=sessions.filter{it.finished}.map{it.filmId}.toSet()
    val finished=films.filter{it.id in done}
    return listOf(
        Relic("Первый контакт","Запустить первый фильм",sessions.size,1),
        Relic("Киномеханик","Досмотреть 25 разных фильмов",done.size,25,2),
        Relic("Гладиатор","Провести 10 турниров DUEL",store.count("duels"),10,2),
        Relic("Чёрная дыра","Провести 100 часов за просмотром",(sessions.sumOf{it.watched}/3600000).toInt(),100,4),
        Relic("Дежавю","Трижды досмотреть одну картину",sessions.filter{it.finished}.groupingBy{it.filmId}.eachCount().values.maxOrNull()?:0,3,2),
        Relic("До титров","Досмотреть фильм",done.size,1),
        Relic("Бойцовский клуб","Завершить первую дуэль",store.count("duels"),1,1),
        Relic("Вы вошли в астрал","Начать просмотр в OBLIVION",sessions.count{it.category==Mood.OBLIVION},1,2),
        Relic("Следствие ведут знатоки","Открыть историю после киновечера",store.count("recall"),1,1),
        Relic("Судьба решена","Выбрать фильм в CHAOS",store.count("chaos"),1,2,true),
        Relic("Демократия проиграла","Отклонить десять пар в DUEL",store.count("reject"),10,2),
        Relic("Ностальгия","Досмотреть пять фильмов из нулевых",finished.count{it.year in "2000".."2009"},5,2),
        Relic("Археолог","Досмотреть фильм до 1960 года",finished.count{(it.year.toIntOrNull()?:9999)<1960},1,1),
        Relic("Кинокритик","Поставить 50 оценок",store.totalRatings(),50,3),
        Relic("День сурка","Запустить одну картину пять раз",sessions.groupingBy{it.filmId}.eachCount().values.maxOrNull()?:0,5,1,true),
        Relic("Золотой фонд","Досмотреть 100 разных фильмов или сериалов",done.size,100,3),
        Relic("Тайная вечеря","Досмотреть 13 разных картин",done.size,13,2,true),
        Relic("Ответ найден","Досмотреть 42 разные картины",done.size,42,3,true),
        Relic("Последний зритель","Начать сеанс между тремя и пятью утра",sessions.count{it.time.take(2) in listOf("03","04")},1,2,true),
        Relic("Одиссея","Досмотреть фильм 2001 года",finished.count{it.year=="2001"},1,2,true),
        Relic("Горизонт событий","Завершить DUEL из 32 фильмов в OBLIVION",store.count("abyss"),1,4,true))
}

@Composable internal fun VaultPage(sessions:List<Session>,films:List<Film>,store:EclipsePrefs,close:()->Unit){
    val relics=remember(sessions,films,store.rev){trophies(sessions,films,store)}
    val earned=relics.count{it.earned}
    val total=sessions.sumOf{it.watched}
    val level=1+earned+sessions.count{it.finished}/5
    val levelName=when{level>12->"Хранитель астрала";level>7->"Киномеханик";level>3->"Завсегдатай";else->"Искатель кино"}
    var selected by remember{mutableStateOf<Relic?>(null)}
    val colors=listOf(mist,ice,lavender,Color(0xFFFFCE71),Color(0xFFFF83EF))
    val rarity=listOf("Серебро","Редкое","Эпическое","Легендарное","OBLIVION")
    HubFrame("Паспорт зрителя","RELICS",close){
        Column(Modifier.fillMaxWidth().clip(tile).background(Brush.linearGradient(listOf(Color(0xff362949),nightPanel))).padding(18.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
            Kicker("LVL  $level    /    "+levelName.uppercase())
            Text(span(total),fontWeight=FontWeight.Bold,fontSize=34.sp)
            Note("Вечеров  "+sessions.distinctBy{it.evening}.size+"     Сеансов  "+sessions.size+"     Дуэлей  "+store.count("duels"))
            Note("В астрале  ·  "+sessions.filter{it.category==Mood.OBLIVION}.distinctBy{it.evening}.size+" веч.")
            LinearProgressIndicator(progress={earned.toFloat()/relics.size},modifier=Modifier.fillMaxWidth(),color=lavender,trackColor=Color.White.copy(.12f))
            Text("Открыто $earned из "+relics.size,fontSize=13.sp)
        }
        H2("Артефакты")
        relics.chunked(2).forEachIndexed{i,pair->
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                pair.forEachIndexed{j,r->
                    val tint=if(r.earned)colors[r.tier] else Color(0xff83818d)
                    val n=3+(2*i+j)%6
                    Column(Modifier.weight(1f).clip(tile).background(nightPanel).border(1.dp,tint.copy(.26f),tile).clickable{selected=r}.padding(14.dp),
                        verticalArrangement=Arrangement.spacedBy(6.dp)){
                        Canvas(Modifier.size(58.dp)){
                            drawCircle(Brush.radialGradient(listOf(tint.copy(.37f),Color.Transparent)))
                            drawCircle(tint,size.width*.42f,style=Stroke(2f))
                            for(k in 0..1){
                                val p=Path()
                                for(l in 0..n){
                                    val t=PI*(2*l+k)/n-PI/2
                                    val x=center.x+cos(t).toFloat()*size.width*.35f
                                    val y=center.y+sin(t).toFloat()*size.width*.35f
                                    if(l==0)p.moveTo(x,y)else p.lineTo(x,y)
                                }
                                drawPath(p,tint,style=Stroke(3f))
                            }
                            if(r.earned)drawCircle(tint,4.dp.toPx())
                        }
                        Text(if(r.secret&&!r.earned)"Засекречено" else r.title,minLines=2,maxLines=2,lineHeight=18.sp,fontWeight=FontWeight.Bold,fontSize=15.sp)
                        Text(if(r.earned)rarity[r.tier] else "Закрыто  ·  "+r.amount+" / "+r.goal,color=tint,fontSize=12.sp)
                    }
                }
                if(pair.size==1)Spacer(Modifier.weight(1f))
            }
        }
        Note("Прогресс просмотра считается по сохранённой истории. Турниры и оценки хранятся отдельно.")
    }
    selected?.let{r->VesperSheet(if(r.secret&&!r.earned)"Засекречено" else r.title,{selected=null}){
        Kicker(rarity[r.tier].uppercase(),colors[r.tier])
        Text(if(r.secret&&!r.earned)"Условие откроется вместе с артефактом." else r.detail)
        Text(if(r.earned)"Получено" else r.amount.toString()+" из "+r.goal)
    }}
}

@Composable internal fun FilmActions(e:CinemaEntry,store:EclipsePrefs,close:()->Unit){
    var section by remember{mutableStateOf(0)}
    var name by remember{mutableStateOf("")}
    val blocked=remember(store.rev){store.excluded()}
    VesperSheet(e.title,close,true){
        Options{listOf("Оценка","Коллекции","Исключения").forEachIndexed{i,t->Pill(t,i==section){section=i}}}
        when(section){
            0->{
                val less=remember(store.rev){store.loadList("less").any{sameWork(it,e)}}
                LineChoice("Меньше такого",less){store.toggleList("less",e)}
                val value=remember(store.rev){store.rating(e.stamp)}
                for(i in 5 downTo 0){
                    Row(Modifier.fillMaxWidth().clip(tile).background(if(i==value)lavender.copy(.14f)else nightPanel)
                        .clickable{store.rate(e.stamp,if(i==value)-1 else i)}.padding(15.dp),verticalAlignment=Alignment.CenterVertically){
                        Text(verdicts[i],Modifier.weight(1f))
                        Text(if(i==0)"?" else "★".repeat(i),color=lavender)
                    }
                }
                Note("Нажми ещё раз, чтобы снять оценку. «Не помню» в среднее не входит.")
            }
            1->{
                OutlinedTextField(name,{name=it.take(32)},label={Text("Новая коллекция")},singleLine=true,modifier=Modifier.fillMaxWidth())
                val names=remember(store.rev){store.collections()}
                Solid("Создать и добавить",name.isNotBlank()&&name.trim() !in names){store.toggleList("c:"+name.trim(),e);name=""}
                names.forEach{n->
                    val inside=remember(n,store.rev){store.loadList("c:"+n).any{sameWork(e,it)}}
                    LineChoice(n,inside){store.toggleList("c:"+n,e)}
                }
            }
            else->{
                Note("Скрыть из рекомендаций, турниров и рулетки. Карточка останется доступна через поиск.")
                val tags=linkedMapOf(e.stamp to e.title)
                if(e.year.isNotBlank())tags["year="+e.year]="Год · "+e.year
                e.tags.forEach{tags["genre="+it]="Жанр · "+it}
                e.people.split('·',',').map{it.trim()}.filter{it.length>2}.take(14).forEach{tags["person="+cleanTitle(it)]=it}
                tags.forEach{(key,t)->LineChoice(t,key in blocked){store.block(key,t)}}
                Note("Исключения работают по известным данным. У части фильмов нет списка актёров.")
            }
        }
    }
}

@Composable internal fun ListsPage(store:EclipsePrefs,rows:List<CinemaEntry>,close:()->Unit,open:(CinemaEntry)->Unit){
    val excluded=remember(store.rev){store.excluded()}
    val names=remember(store.rev){store.collections()}
    var name by remember{mutableStateOf("")}
    var remove by remember{mutableStateOf(false)}
    HubFrame("Мои коллекции","VAULT",close){
        Note("В карточке фильма нажми «Оценить и сохранить», чтобы создать подборку или настроить исключения.")
        if(names.isNotEmpty()){
            Options{names.forEach{n->Pill(n,n==name){name=n}}}
            if(name.isNotEmpty()){
                val list=remember(name,store.rev){store.loadList("c:"+name)}
                list.forEach{film->FilmCard(film){open(rows.firstOrNull{sameWork(it,film)}?:film)}}
                TextButton(onClick={remove=true}){Text("Удалить коллекцию",color=coral)}
            }
        }
        H2("Мои оценки")
        val rated=remember(rows,store.rev){rows.filter{store.rating(it.stamp)>=0}.sortedByDescending{store.rating(it.stamp)}}
        if(rated.isEmpty())Note("В текущем каталоге оценок ещё нет.")
        rated.take(30).forEach{e->Note(verdicts[store.rating(e.stamp)]);FilmCard(e){open(e)}}
        H2("Исключения")
        if(excluded.isEmpty())Note("Список пуст")
        excluded.forEach{(key,t)->LineChoice(t,true){store.block(key,t)}}
    }
    if(remove)AlertDialog(onDismissRequest={remove=false},title={Text("Удалить «$name»?")},text={Text("Фильмы останутся в медиатеке.")},confirmButton={TextButton(onClick={store.removeCollection(name);name="";remove=false}){Text("Удалить")}},dismissButton={TextButton(onClick={remove=false}){Text("Отмена")}})
}

@Composable internal fun Chronicles(sessions:List<Session>,store:EclipsePrefs,close:()->Unit){
    val months=remember(sessions){sessions.groupBy{it.evening.take(7)}}
    var selected by remember{mutableStateOf(months.keys.firstOrNull().orEmpty())}
    val rows=months[selected].orEmpty()
    val report=listOf("Сеансов  ·  "+rows.size,"Вечеров  ·  "+rows.distinctBy{it.evening}.size,
        "До титров  ·  "+rows.count{it.finished},"В астрале  ·  "+rows.count{it.category==Mood.OBLIVION},
        "Картин  ·  "+rows.distinctBy{it.filmId}.size)
    val context=LocalContext.current
    var status by remember{mutableStateOf("")}
    val export=androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("image/png")){uri->
        if(uri!=null)status=runCatching{
            val bmp=android.graphics.Bitmap.createBitmap(1080,1710,android.graphics.Bitmap.Config.ARGB_8888)
            val c=android.graphics.Canvas(bmp)
            val p=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            c.drawColor(android.graphics.Color.BLACK)
            p.shader=android.graphics.RadialGradient(550f,455f,490f,0xffd49aff.toInt(),0xff000000.toInt(),android.graphics.Shader.TileMode.CLAMP)
            c.drawCircle(550f,455f,490f,p);p.shader=null;p.color=android.graphics.Color.BLACK;c.drawCircle(550f,455f,291f,p)
            fun line(s:String,y:Int,size:Int,color:Int=-1){p.textSize=size.toFloat();p.color=color;c.drawText(s,75f,y.toFloat(),p)}
            line("V E S P E R    /    C H R O N I C L E S",101,34)
            line(selected,465,64);line(span(rows.sumOf{it.watched}),854,107)
            report.forEachIndexed{i,s->line(s,990+i*104,53)}
            line("Сигнал с Земли восстановлен.",1590,41,0xffd8bcff.toInt())
            checkNotNull(context.contentResolver.openOutputStream(uri)).use{check(bmp.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))};bmp.recycle()
            "Отчёт сохранён"
        }.getOrDefault("Не удалось сохранить отчёт")
    }
    HubFrame("Летопись вечеров","CHRONICLES",close){
        if(rows.isEmpty())Note("Отчёт появится после первого просмотра.")
        else{
            Options{months.keys.forEach{m->Pill(m,m==selected){selected=m;status=""}}}
            Box(Modifier.fillMaxWidth().height(170.dp).clip(tile)){
                Collide(Modifier.matchParentSize())
                Text(span(rows.sumOf{it.watched}),Modifier.align(Alignment.Center),fontSize=34.sp,fontWeight=FontWeight.Bold)
            }
            report.forEach{H2(it)}
            val top=rows.groupBy{it.title}.maxByOrNull{it.value.sumOf{r->r.watched}}?.key
            Note("Больше всего времени ушло на «$top». Сигнал с Земли восстановлен.")
            Solid("Сохранить отчёт в PNG"){export.launch("VESPER-$selected.png")}
            if(status.isNotBlank())Note(status)
        }
    }
}

