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
import kotlinx.coroutines.*
import org.json.JSONObject
import org.json.JSONArray
import kotlin.math.*

@Composable private fun RoundPoster(entry:CinemaEntry,blind:Boolean,color:Color,choice:()->Unit){
    Column(Modifier.fillMaxWidth().clip(tile).background(color.copy(.08f)).border(1.dp,color.copy(.65f),tile).clickable(onClick=choice)){
        Box(Modifier.fillMaxWidth().aspectRatio(.70f)){
            if(!blind)Art(entry,Modifier.matchParentSize())
            else Text(entry.overview.ifBlank{"Сюжет засекречен"},Modifier.padding(13.dp),fontSize=14.sp,lineHeight=19.sp,overflow=TextOverflow.Ellipsis)
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to Color.Transparent,.67f to Color.Transparent,1f to Color.Black.copy(.94f))))
            Text(listOf(entry.year,entry.rating.takeIf{it.isNotBlank()}?.let{"★  $it"}.orEmpty()).filter{it.isNotBlank()}.joinToString("   ·   "),
                Modifier.align(Alignment.BottomStart).padding(12.dp),fontSize=13.sp,fontWeight=FontWeight.Bold)
        }
        Text(if(blind)"Выбрать" else entry.title,Modifier.padding(horizontal=13.dp,vertical=14.dp),fontWeight=FontWeight.Bold,
            color=color,minLines=2,maxLines=2,lineHeight=20.sp,fontSize=16.sp,overflow=TextOverflow.Ellipsis)
    }
}

@Composable internal fun DuelPage(initial:EveningPick,presets:List<EveningPick>,rows:List<CinemaEntry>,seen:Set<String>,
                                 watchlist:List<CinemaEntry>,store:EclipsePrefs,close:()->Unit,open:(CinemaEntry,String)->Unit){
    var preset by remember{mutableStateOf(initial)}
    var rule by remember{mutableStateOf(initial.rule)}
    var filters by remember{mutableStateOf(false)}
    var size by remember{mutableIntStateOf(8)}
    var mode by remember{mutableStateOf(variants[0])}
    var manual by remember{mutableStateOf(setOf<String>())}
    var round by remember{mutableStateOf<Contest?>(null)}
    var leave by remember{mutableStateOf(false)}
    var logOpen by remember{mutableStateOf(false)}
    val pool=remember(rule,rows,seen,mode){rows.filter{rule.accepts(it,seen)&&(mode!="Вслепую"||it.overview.isNotBlank())&&(mode!="Битва эпох"||it.year.toIntOrNull()!=null)}.distinctBy{it.stamp}}
    val available=remember(pool,watchlist){pool.filter{e->watchlist.any{w->sameWork(w,e)}}}
    val starters=available.filter{it.stamp in manual}
    val game=round
    val scope=rememberCoroutineScope()
    val ctx=LocalContext.current
    var inspect by remember{mutableStateOf(store.bool("checkDuel"))}
    var run by remember{mutableStateOf<Job?>(null)}
    var progress by remember{mutableStateOf("")}
    fun start(){
        val chosen=starters.take(size)
        val eligible=store.recommend(pool-chosen.toSet(),rule).sortedByDescending{it.poster.isNotBlank()}
        if(eligible.size+chosen.size<size){progress="Для этой эпохи мало фильмов. Расширь диапазон лет.";return}
        if(!inspect){round=Contest.create(chosen+eligible,size,mode);return}
        if(run!=null)return
        val expected=size
        val version=mode
        val list=(chosen+eligible).take(expected*2+4)
        val providers=NexusPrefs.read(ctx).enabled
        val good=mutableListOf<CinemaEntry>()
        progress="Проверяем участников…"
        run=scope.launch{
            try{
                for((i,group) in list.chunked(2).withIndex()){
                    val found=group.map{movie->async{
                        val ok=if(movie.streams.isNotEmpty())
                            CinemaCatalog.orderedStreams(ctx,movie).isNotEmpty()
                        else if(Premiere.all.any{sameWork(it,movie)})false
                        else{
                            var matched=false
                            WebCatalog.inspect(movie,providers,false){if(it.option!=null)matched=true}
                            matched
                        }
                        movie.takeIf{ok}
                    }}.awaitAll()
                    good.addAll(found.filterNotNull())
                    progress="Проверено "+(i*2+group.size)+" из "+list.size+"  ·  Найдено "+good.size
                    if(good.size>=expected)break
                }
                ensureActive()
                if(good.size>=expected){
                    progress=""
                    round=Contest.create(good,expected,version)
                }else progress="Нашли "+good.size+" из нужных "+expected+". Уменьши сетку или повтори поиск."
            }catch(x:CancellationException){throw x}
            catch(_:Exception){progress="Не удалось проверить подборку. Попробуй ещё раз."}
            finally{run=null}
        }
    }
    fun decide(match:Contest,index:Int){
        if(round!==match)return
        val updated=match.vote(index)
        round=updated
        if(index==-1)store.increment("reject")
        if(updated.done&&updated.hasWinner){
            store.increment("duels")
            if(size==32&&preset.mood==Mood.OBLIVION)store.increment("abyss")
            store.saveList("champions",(listOf(updated.waiting.first())+store.loadList("champions")).distinctBy{it.stamp}.take(16))
        }
    }
    if(run!=null){
        HubFrame("Проверка участников","NEXUS   /   DUEL",{run?.cancel();progress=""}){
            Collide(Modifier.fillMaxWidth().height(135.dp))
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Note(progress)
            Note("Проверяем, есть ли плеер или ответ на запрос видео. Фильмы не запускаются и не попадут в историю.")
            Solid("Отменить"){run?.cancel();progress=""}
        }
        return
    }
    if(game==null){
        HubFrame("Турнир фильмов","DUEL",close){
            Box(Modifier.fillMaxWidth().height(116.dp).clip(tile).background(nightPanel)){
                Collide(Modifier.matchParentSize())
                Text("DUEL",Modifier.align(Alignment.Center),fontSize=34.sp,fontWeight=FontWeight.Black,letterSpacing=10.sp)
            }
            H2("Кто выходит на арену?")
            PresetRow(presets+EveningPick("Все",PickRule()),preset.name){preset=it;rule=it.rule;manual=emptySet()}
            Row(Modifier.fillMaxWidth().clip(tile).background(nightPanel).clickable{filters=true}.padding(16.dp),verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f)){Kicker("ФИЛЬТРЫ   /   "+pool.size);Text(rule.summary,fontSize=14.sp)}
                Icon(Icons.Default.Settings,"Изменить фильтры",tint=lavender)
            }
            H2("Правила")
            Options{variants.forEach{v->Pill(v,mode==v){mode=v}}}
            Note(when(mode){
                "Блиц"->"Пять секунд на пару. Если время вышло, решает жребий."
                "Вслепую"->"Только аннотации. Имя победителя узнаете в финале."
                "Король горы"->"Победитель остаётся на экране до следующего поражения."
                "Битва эпох"->"Первый раунд сталкивает старейшие и новейшие картины в подборке."
                "Второй шанс"->"Первый проигравший вернётся в суперфинале."
                else->"Выбери один постер из пары. Победители проходят в следующий раунд."
            })
            Options{listOf(4,8,16,32).forEach{n->Pill("$n",size==n){size=n}}}
            if(pool.size<size)Note("Не хватает ещё "+(size-pool.size)+". Выбери меньшую сетку или измени фильтры.")
            Solid(if(inspect)"Проверить и начать  ·  $size" else "Начать дуэль  ·  $size",pool.size>=size){start()}
            LineChoice("Только с найденным плеером",inspect){inspect=it;store.set("checkDuel",it);progress=""}
            if(progress.isNotEmpty())Note(progress)
            if(inspect)Note("Проверим страницы перед турниром. Плеер может зависеть от региона.")
            if(available.isNotEmpty()&&mode!="Битва эпох"){
                H2("Добавить из «Хочу посмотреть»")
                Note("Остальные места заполним автоматически.")
                available.take(32).forEach{e->LineChoice(e.title,e.stamp in manual){if(!it)manual-=e.stamp else if(manual.size<size)manual+=e.stamp}}
            }
        }
        if(filters)VesperSheet("Фильтры турнира",{filters=false},true){
            Solid("Готово  ·  "+pool.size){filters=false}
            RuleFields(rule){rule=it;manual=emptySet()}
        }
        return
    }
    key(game.done){
        HubFrame(game.stage,"DUEL   /   "+mode.uppercase(),{if(game.done)round=null else leave=true}){
            if(game.done){
                val win=game.waiting.firstOrNull()
                if(win!=null){
                    Box(Modifier.fillMaxWidth().height(286.dp),contentAlignment=Alignment.Center){
                        Collide(Modifier.matchParentSize())
                        Art(win,Modifier.height(271.dp).aspectRatio(.68f).clip(tile).border(1.dp,lavender,tile))
                    }
                    Text(win.title,fontSize=26.sp,lineHeight=29.sp,fontWeight=FontWeight.Black)
                    Note("Судьба определена. Обжалованию не подлежит.")
                    Solid("Открыть победителя"){open(win,preset.mood?.name.orEmpty())}
                }else Note("Постеры закончились. Требования остались.")
                Solid("Новый турнир",tint=ice){round=null}
                OutlinedButton(onClick=close,modifier=Modifier.fillMaxWidth()){Text("На главную")}
            }else{
                var seconds by remember(game){mutableIntStateOf(5)}
                val owner=LocalContext.current as androidx.activity.ComponentActivity
                LaunchedEffect(game,leave,logOpen){
                    if(!leave&&!logOpen&&mode=="Блиц"){
                        while(seconds>0){delay(1000);if(owner.lifecycle.currentState==androidx.lifecycle.Lifecycle.State.RESUMED)seconds--}
                        decide(game,kotlin.random.Random.nextInt(2))
                    }
                }
                Kicker(if(mode=="Блиц")"ВРЕМЯ  ·  $seconds С" else "В ИГРЕ  ·  "+(game.waiting.size+game.promoted.size)+"   /   "+size)
                Crossfade(game,animationSpec=tween(300),label="vs"){g->
                    Box(Modifier.fillMaxWidth()){
                        Row(horizontalArrangement=Arrangement.spacedBy(14.dp)){
                            g.waiting.take(2).forEachIndexed{i,e->
                                Box(Modifier.weight(1f)){RoundPoster(e,mode=="Вслепую",if(i==0)ice else coral){decide(g,i)}}
                            }
                        }
                        Box(Modifier.align(Alignment.Center).size(43.dp).clip(CircleShape).background(Color.Black).border(1.dp,lavender,CircleShape),contentAlignment=Alignment.Center){
                            Text("VS",fontWeight=FontWeight.Black,fontSize=15.sp)
                        }
                    }
                }
                OutlinedButton(onClick={decide(game,-1)},modifier=Modifier.fillMaxWidth().height(48.dp)){Text("Оба мимо")}
                Note(if(game.log.count{"Оба мимо" in it}>=3)"Вы вообще собирались смотреть кино?" else if(game.reserve.size>=2)"Запасных пар  ·  "+game.reserve.size/2 else "Запасных нет. При пропуске вылетят оба.")
            }
            if(game.log.isNotEmpty()&&(mode!="Вслепую"||game.done)){
                TextButton(onClick={logOpen=!logOpen}){Text(if(logOpen)"Свернуть" else "История матчей  ·  "+game.log.size)}
                if(logOpen)game.log.reversed().forEach{Note(it)}
            }
        }
    }
    if(leave)AlertDialog(onDismissRequest={leave=false},title={Text("Прервать дуэль?")},text={Text("Текущая сетка исчезнет.")},
        confirmButton={TextButton(onClick={leave=false;round=null}){Text("Завершить")}},dismissButton={TextButton(onClick={leave=false}){Text("Играть")}})
}

