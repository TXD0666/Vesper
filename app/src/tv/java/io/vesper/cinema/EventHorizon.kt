@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
package io.vesper.cinema
import androidx.compose.ui.graphics.toArgb
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import org.json.*
import androidx.activity.*
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.focus.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.platform.*
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.zIndex
import android.view.KeyEvent
import android.view.WindowManager
import android.view.View
import coil.compose.AsyncImage
import kotlin.math.*

class EventHorizon:ComponentActivity(){
 override fun onUserInteraction(){super.onUserInteraction();Continuum23.pulse(this)}
    private var tick by mutableIntStateOf(0)
    private var last=android.os.SystemClock.elapsedRealtime()
    private var ambient by mutableStateOf(false)
    private var wakeKey=-1
    override fun onResume(){super.onResume();FileReceiver.launch={id->startActivity(Intent(this,PlayerActivity::class.java).putExtra("incoming",id))};ScreenServer.launch={if(!isFinishing)startActivity(Intent(this,RelayScreen::class.java))};tick++;last=android.os.SystemClock.elapsedRealtime()}
    override fun onPause(){ScreenServer.launch=null;FileReceiver.launch=null;super.onPause();ambient=false}
    override fun dispatchKeyEvent(event:KeyEvent):Boolean{
        last=android.os.SystemClock.elapsedRealtime()
        if(ambient){ambient=false;wakeKey=event.keyCode}
        if(event.keyCode==wakeKey){if(event.action==1)wakeKey=-1;return true}
        return super.dispatchKeyEvent(event)
    }
    override fun onDestroy(){Link.dispatch=null;Link.close();super.onDestroy()}
    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState:android.os.Bundle?){
        super.onCreate(savedInstanceState);Gallery15.init(this)
        window.decorView.systemUiVisibility=5894
        setContent{
            val store=remember{EclipsePrefs(this)}
            val revision=store.rev
            val reduced=store.bool("lite",getSystemService(android.app.ActivityManager::class.java).isLowRamDevice)
            val sauna=store.bool("sauna",true)
            val density=LocalDensity.current
            CompositionLocalProvider(LocalOptics provides OpticsConfig(mode=if(reduced)"Performance" else "Balanced"),
                LocalDensity provides Density(density.density,if(sauna)1.10f else 1f)){
                MaterialTheme(colorScheme=darkColorScheme(primary=lavender,background=Color.Black,surface=ink13)){
                    Surface(color=Color.Black,contentColor=Color.White,modifier=Modifier.fillMaxSize()){
                        CorePrompt()
                        NetworkGuide18()
                        ReiStage {
                        var book by remember{mutableStateOf<ChartBook?>(null)}
                        LaunchedEffect(Unit){
                            book=withContext(Dispatchers.IO){
                                runCatching{Charts.load(this@EventHorizon).also{it.catalog}}.getOrDefault(ChartBook(emptyMap()))
                            }
                        }
                        val active=book
                        if(active==null)Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Venus15(lavender,Modifier.width(360.dp))}
                        else CinemaTV(active,store,tick,revision){last=android.os.SystemClock.elapsedRealtime();ambient=false}
                        LaunchedEffect(tick,revision){
                            while(isActive){
                                delay(2500)
                                if(hasWindowFocus()&&store.bool("ambient",true)&&android.os.SystemClock.elapsedRealtime()-last>120000)ambient=true
                            }
                        }
                        if(ambient)Ambient13()
                        }
                    }
                }
            }
        }
    }
}

@Composable private fun CinemaTV(book:ChartBook,store:EclipsePrefs,tick:Int,revision:Int,wake:()->Unit){
    val c=LocalContext.current as EventHorizon
    val manual=LocalInputModeManager.current
    LaunchedEffect(Unit){manual.requestInputMode(InputMode.Keyboard)}
    val scope=rememberCoroutineScope()
    val deck=remember{InfinityDeck(c)}
    val first=remember{FocusRequester()}
    var screen by remember{mutableStateOf("Главная")}
    var parent by remember{mutableStateOf("Главная")}
    var detail by remember{mutableStateOf<CinemaEntry?>(null)}
    var immediate by remember{mutableStateOf(false)}
    var extra by remember{mutableStateOf(listOf<CinemaEntry>())}
    var quote by remember{mutableStateOf("")}
    var query by remember{mutableStateOf("")}
    var current by remember{mutableStateOf("")}
    var mode by remember{mutableStateOf("")}
    var refresh by remember{mutableIntStateOf(0)}
    val films=remember(tick,Link.revision){Library(c).all().filterNot{it.catalogId.startsWith("open-")}.sortedByDescending{it.lastPlayed}}
    val saved=remember(tick,Link.revision,refresh){CatalogVault.watchlist(c).filter(store::allows)}
    val seen=remember(films){films.filter{it.lastPlayed>0}.flatMap{listOf(it.catalogId,it.entry().stamp)}.toSet()}
    val all=remember(extra,book,revision,refresh,Link.revision){
        mergeCatalog(curated18+Direct20.movies+book.catalog.map(Charts::bilingual)+extra+saved).filter(store::allows)
    }
    val preset=remember(mode,revision){store.presets().firstOrNull{it.mood?.name==mode}}
    val rule=preset?.rule?:PickRule(unseen=store.bool("fresh12"))
    val history19=remember(tick){Journal(c).all()}
    val suggested191=remember(all,revision){store.recommend(all)}
    val orbit19=rememberOrbit19(all,films,history19,saved,store,preset?.rule)
    val pool=remember(all,rule,seen,revision){
        homeCandidates(store.recommend(all.filter{rule.accepts(it,seen)&&(!store.bool("fresh14")||it.stamp !in seen)},rule))
    }
    val hero=remember(current,pool){
        pool.firstOrNull{it.drawKey==current}?:run{
            val batch=pool.filter{it.backdrop.isNotBlank()&&it.title.russian()}.ifEmpty{pool}
            deck.choose(batch,current,true)?:pool.firstOrNull()
        }
    }
    SideEffect{if(hero!=null&&hero.drawKey!=current)current=hero.drawKey}
    LaunchedEffect(Unit){
        extra=withContext(Dispatchers.IO){runCatching{PublicCinema.browse("movie","",0)}.getOrDefault(emptyList())}
    }
    fun display(e:CinemaEntry,watch:Boolean=false){
        if(screen!="Фильм")parent=screen
        detail=e;immediate=watch;screen="Фильм"
    }
    fun go(page:String){screen=page;quote="";wake()}
    fun back(){
        when(screen){
            "Главная"->c.finish()
            "Фильм"->go(parent)
            else->go("Главная")
        }
    }
    var reel by remember{mutableStateOf(emptyList<CinemaEntry>())}
    Roulette17(reel){reel=emptyList()}
    fun pick(type:String,extended:Boolean=false){
        val r=store.presets().firstOrNull{it.mood?.name==type}?.rule?:PickRule(unseen=store.bool("fresh12"))
        val choices=homeCandidates(store.recommend(all.filter{r.accepts(it,seen)&&(!store.bool("fresh14")||it.stamp !in seen)},r))
        val batch=choices.filter{it.backdrop.isNotBlank()}.ifEmpty{choices}
        val movie=deck.choose(if(batch.size>5&&kotlin.random.Random.nextInt(4)!=0)batch else choices,current,true)
        if(movie==null){quote="Для этой эпохи нет фильмов. Расширь диапазон в настройках.";return}
        if(extended)reel=reel17(choices,movie)
        mode=type;current=movie.drawKey;quote=""
    }
    Afterglow17(remember(tick){Journal(c).all()},films,store){go("Главная");pick(mode)}
    BackHandler{back()}
    SideEffect{
        Link.dispatch={op,o->
            wake()
            when(op){
                "search"->{query=o.optString("q").take(90);go("Поиск")}
                "home"->go("Главная")
                "update"->go("Настройки")
                "pick"->runCatching{linkedMovie(o)}.getOrNull()?.let{v->display(all.firstOrNull{sameWork(it,v)}?:Atlas.localized(v),true)}
                "back"->c.onBackPressedDispatcher.onBackPressed()
                else->mapOf("up" to 19,"down" to 20,"left" to 21,"right" to 22,"ok" to 23,"toggle" to 23)[op]?.let{k->
                    c.dispatchKeyEvent(KeyEvent(0,k));c.dispatchKeyEvent(KeyEvent(1,k))
                }
            }
        }
    }
    val homePosition=rememberLazyListState()
    val owner=LocalView.current
    val focusedWindow=LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(screen,tick,focusedWindow){
        if(screen=="Главная" && homePosition.firstVisibleItemIndex==0){
            // A TV launcher may hand us the window after the lazy row was composed.
            // Reclaim focus only if the Android view has no active destination.
            repeat(12){attempt->
                withFrameNanos{}
                if(owner.isAttachedToWindow){
                    if(attempt>0&&owner.hasFocus())return@LaunchedEffect
                    manual.requestInputMode(InputMode.Keyboard)
                    if(!owner.hasFocus())owner.requestFocus()
                    first.acquire13()
                }
            }
        }
    }
    LaunchedEffect(screen){
        if(screen=="Главная"){
            delay(38*60000L)
            quote="На планете Миллер прошло меньше секунды. Вы выбираете фильм уже 38 минут."
        }
    }
    val tint=prismColor(if(screen=="Фильм")detail else hero,store.bool("prism",true))
    var lounge by remember{mutableStateOf(false)}
    if(lounge)Lounge15(all,remember(tick){Journal(c).all()},{lounge=false}){display(it)}
    var blind by remember{mutableStateOf(false)}
    CompositionLocalProvider(Prism provides tint){
    if(blind)Blind14(pool,{blind=false}){blind=false;display(it,true)}
    Box(Modifier.fillMaxSize()){
        Box(Modifier.fillMaxSize().padding(start=if(screen=="Фильм")0.dp else 60.dp)){
            when(screen){
                "Главная"->BoxWithConstraints(Modifier.fillMaxSize()){
                    val h=maxHeight
                    val sheet=ImageBitmap.imageResource(R.drawable.nocturne)
                    val x=hero?:RebornIndex.featured.first()
                    var item by remember(x){mutableStateOf(x)}
                    LaunchedEffect(x){
                        if(x.overview.length<36||!x.overview.russian()){
                            delay(450)
                            val data=withContext(Dispatchers.IO){runCatching{Atlas.wiki(x)}.getOrNull()}
                            if(data!=null)item=x.enrich(data)
                        }
                    }
                    val state=homePosition
                    LazyColumn(state=state,contentPadding=PaddingValues(bottom=32.dp)){
                        item{
                            Box(Modifier.fillMaxWidth().height(h)){
                                Box(Modifier.fillMaxWidth().height(h*.63f)){Background13(item,true)}
                                Column(Modifier.fillMaxSize().padding(start=20.dp,end=24.dp,top=9.dp,bottom=11.dp)){
                                    Row(verticalAlignment=Alignment.CenterVertically){
                                        Venus15(tint,Modifier.width(154.dp))
                                        if(mode.isNotEmpty())Text("   /   "+preset?.mood?.badge.orEmpty(),color=tint,fontSize=13.sp)
                                        Spacer(Modifier.weight(1f));Clock13()
                                    }
                                    Column(Modifier.fillMaxWidth().weight(1f),verticalArrangement=Arrangement.Center){
                                        if(hero!=null)Spotlight(item,first,if(films.any{sameWork(it.entry(),item)&&resumeEligible(it.position,it.duration)})"Продолжить" else "Смотреть",
                                            {pick(mode)},{display(item,true)},{display(item)},{pick(mode,true)})
                                        else{Title13("Нет фильмов в выбранном диапазоне");Chip13("Изменить эпоху",Modifier.focusRequester(first)){go("Настройки")}}
                                    }
                                    Text("Как проходит вечер?",fontWeight=FontWeight.ExtraBold,fontSize=23.sp,modifier=Modifier.padding(bottom=11.dp))
                                    Row(Modifier.fillMaxWidth().height(h*.25f),horizontalArrangement=Arrangement.spacedBy(14.dp)){
                                        repeat(4){i->Mode13(i,sheet,Modifier.weight(1f)){
                                            if(i==3)go("DUEL") else pick(Mood.entries[i].name)
                                        }}
                                    }
                                    Spacer(Modifier.height(9.dp))
                                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
                                        Chip13("◀◀   Вспомнить прошлое"){go("История")}
                                        Chip13("INCOGNITO"){blind=true}
                                        Chip13("ARCHIVE"){lounge=true}
                                        if(mode!="")Chip13("Все фильмы"){pick("")}
                                        if(quote!="")Text(quote,fontSize=12.sp,lineHeight=14.sp,maxLines=2,color=tint)
                                    }
                                }
                            }
                        }
                        item{Column(Modifier.padding(horizontal=22.dp)){
                            Strip13("На чём мы остановились?",films.filter{resumeEligible(it.position,it.duration)}.map{it.entry()}.take(14)){e->val savedFilm=films.firstOrNull{it.entry().id==e.id};if(savedFilm==null||!replay15(c,savedFilm,savedFilm.position,tint.toArgb(),NexusPrefs.read(c).enabled))display(e,true)}
                            Strip13("На вечер",pool.filter{it.poster!=""&&it!=x}.take(24)){display(it)}
                            Strip13("Для тебя   ·   "+orbit19.reason,orbit19.feed.take(16)){display(it)}
                            Strip13("Попробуй новое",orbit19.discover.take(16)){display(it)}
                            Strip13("Хочу посмотреть",saved.take(20)){display(it)}
                            Strip13("Победители DUEL",store.loadList("champions").take(16)){display(it)}
                            Strip13("Классика · Прямое видео",Direct20.movies.filter(store::allows)){display(it)}
                            Strip13("Лучшее за пять лет",suggested191.filter{(it.year.toIntOrNull()?:0) in yearNow-4..yearNow&&it.rating.isNotBlank()}.sortedByDescending{it.rating.toDoubleOrNull()?:0.0}.take(16)){display(it)}
                        }}
                    }
                }
                "Фильм"->key(detail){Detail13(detail!!,immediate,mode,films,saved,store,{immediate=false},{CatalogVault.toggle(c,it);refresh++},{back()})}
                "Каталог","Поиск","Рейтинги"->key(screen){Browse13(screen,all,book,query,{query=it}){display(it)}}
                "Моё","История"->{
                    val history=remember(tick){Journal(c).all()}
                    LazyColumn(contentPadding=PaddingValues(24.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                        item{Title13(if(screen=="Моё")"Моя коллекция" else "Вспомнить прошлое")}
                        if(screen=="Моё"){
                            item{Strip13("Хочу посмотреть",saved){display(it)}}
                            item{Strip13("Последние фильмы",films.take(20).map{it.entry()}){display(it)}}
                            item{val awards=trophies(history,films,store)
                            Chip13("История вечера"){store.increment("recall");go("История")}
                            Title13("Достижения    ·    "+awards.count{it.earned}+" / "+awards.size)
                            LazyRow(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                                items(awards.size){idx->
                                    val prize=awards[idx]
                                    var reveal by remember{mutableStateOf(false)}
                                    Column(Modifier.width(242.dp).clip(tile).background(Prism.current.copy(if(prize.earned).2f else .07f)).clickable{reveal=!reveal}.padding(14.dp)){
                                        Text(if(prize.secret&&!prize.earned&&!reveal)"Секрет" else prize.title,color=Prism.current,fontWeight=FontWeight.Bold)
                                        Text(if(prize.earned)"★ Получено" else "${prize.amount} / ${prize.goal}",fontSize=14.sp)
                                        if(reveal||!prize.secret)Text(prize.detail,fontSize=13.sp)
                                    }
                                }
                            }}
                        }
                        if(history.isEmpty())item{Text("Здесь появятся время начала и история сеансов.")}
                        items(history.size){i->
                            val s=history[i]
                            val movie=films.firstOrNull{it.id==s.filmId}?.entry()
                            Column(Modifier.fillMaxWidth().clip(tile).background(nightPanel).padding(14.dp)){
                                Chip13(s.time+"    "+s.title+"   ·   "+s.progress+"%"){if(movie!=null)display(movie)}
                                Text(s.evening+"   ·   "+commentary(s,history.drop(i+1)),color=tint,fontSize=14.sp)
                            }
                        }
                    }
                }
                "LINK"->Connect13()
                "DUEL"->Duel13(pool,store){display(it)}
                else->Options13(store)
            }
        }
        if(screen!="Фильм")Side13(screen,::go)
    }
    }
}

