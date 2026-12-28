package io.vesper.cinema

import android.content.Intent
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.graphics.graphicsLayer
import coil.compose.rememberAsyncImagePainter
import coil.compose.AsyncImagePainter
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.runtime.saveable.rememberSaveable
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.*
import androidx.compose.ui.graphics.vector.ImageVector

private val Night=Color.Black
private val Panel=Color(0xFF101010)
private val Raised=Color(0xFF181818)
private val Line=Color(0xFF383838)
private val Ink=Color.White
private val Muted=Color(0xFFCECECE)
private val Mono=Color.White
class NocturneActivity:ComponentActivity(){
 override fun onUserInteraction(){super.onUserInteraction();Continuum23.pulse(this)}
 private var refresh by mutableIntStateOf(0)
 override fun onResume(){super.onResume();refresh++}
 override fun onCreate(state:Bundle?){super.onCreate(state)
 if(isTv){startActivity(android.content.Intent(this,EventHorizon::class.java));finish();return}
 Gallery15.init(this);window.statusBarColor=0xff000000.toInt();window.navigationBarColor=0xff000000.toInt();setContent{
 var optics by remember{mutableStateOf(OpticsConfig.read(this@NocturneActivity))}
 CompositionLocalProvider(LocalOptics provides optics){MaterialTheme(colorScheme=darkColorScheme(primary=Color.White,onPrimary=Night,primaryContainer=Ink,onPrimaryContainer=Night,
 secondaryContainer=Ink,onSecondaryContainer=Night,onSecondary=Night,tertiary=Ink,onTertiary=Night,
 surfaceVariant=Raised,onSurfaceVariant=Muted,outlineVariant=Line,surfaceTint=Ink,
 surfaceContainer=Panel,surfaceContainerHigh=Panel,surfaceContainerHighest=Raised,surfaceContainerLow=Night,surfaceContainerLowest=Night,background=optics.background,surface=Panel,onSurface=Ink,secondary=Mono,onBackground=Ink,outline=Line),typography=Typography(bodyLarge=TextStyle(fontWeight=FontWeight.Medium,fontSize=16.sp,lineHeight=24.sp),bodyMedium=TextStyle(fontWeight=FontWeight.Medium,fontSize=14.sp,lineHeight=20.sp),labelLarge=TextStyle(fontSize=14.sp,fontWeight=FontWeight.SemiBold))){CorePrompt();NetworkGuide18();ReiStage { Cinema(refresh){next->optics=next;OpticsConfig.save(this@NocturneActivity,next)}}}}
 }}
}
@Composable private fun Cinema(refresh:Int,onOptics:(OpticsConfig)->Unit){
 val optics=LocalOptics.current
 val context=LocalContext.current
 var book by remember{mutableStateOf(ChartBook(emptyMap()))}
 var attempt by remember{mutableIntStateOf(0)}
 val ready by produceState<Int>(0,attempt){
    value=0
    coroutineScope{
        val lib=async(Dispatchers.IO){try{Library(context).all();1}catch(e:Exception){-1}}
        book=withContext(Dispatchers.IO){runCatching{Charts.load(context).also{it.catalog}}.getOrDefault(ChartBook(emptyMap()))}
        value=lib.await()
    }
 }
 if(ready!=1){
    Box(Modifier.fillMaxSize().background(Night),contentAlignment=Alignment.Center){
        if(ready==0)Text("VESPER",letterSpacing=6.sp,color=Ink)
        else Button(onClick={attempt++}){Text("Открыть медиатеку повторно")}
    }
    return
 }
 val library=remember{Library(context)}
 val pages=androidx.compose.runtime.saveable.rememberSaveableStateHolder()
 val scope=rememberCoroutineScope()
 var tab by rememberSaveable{mutableIntStateOf(0)}
 var selected by remember{mutableStateOf<CinemaEntry?>(null)}
 var selectedFilm by remember{mutableStateOf<Film?>(null)}
 var query by rememberSaveable{mutableStateOf("")}
 val prefs=remember{context.getSharedPreferences("discovery",0)}
 var history by remember{mutableStateOf(prefs.getString("recent","").orEmpty().lines().filter{it.isNotBlank()})}
 val focus=LocalFocusManager.current
 val haptic=LocalHapticFeedback.current
 fun saveQuery(){
   history=recentQueries(history,query)
   prefs.edit().putString("recent",history.joinToString("\n")).apply()
   focus.clearFocus()
 }
 var homeBatch by remember{mutableStateOf(SearchBatch(Premiere.archive+curated18))}
 val suggestions=remember(query,history,homeBatch){
   (history+homeBatch.entries.map{it.title}+genres.keys).distinct().filter{query.isNotBlank()&&it.contains(query,true)&&it!=query}.take(6)
 }
 var filter by remember{mutableStateOf("Все")}
 var onlyPlayable by remember{mutableStateOf(false)}
 var batch by remember{mutableStateOf(SearchBatch(emptyList()))}
 var loading by remember{mutableStateOf(false)}
 var resolving by remember{mutableStateOf(false)}
 var token by remember{mutableStateOf(CinemaCatalog.token(context))}
 var tokenDialog by remember{mutableStateOf(false)}
 var addDialog by remember{mutableStateOf(false)}
 var linkDialog by remember{mutableStateOf(false)}
 var notice by remember{mutableStateOf("")}
 var localRefresh by remember{mutableIntStateOf(0)}
 var libraryFilter by remember{mutableStateOf("Все")}
 var detailChecking by remember{mutableStateOf(false)}
 var sourceDialog by remember{mutableStateOf(false)}
 var sourceRefresh by remember{mutableIntStateOf(0)}
 var panel by remember{mutableStateOf(false)}
 var options by remember{mutableStateOf(NexusPrefs.read(context))}
 var lastProbe by remember{mutableStateOf(RebornIndex.featured.first())}
 var lastResults by remember{mutableStateOf<Map<WebProvider,CheckResult>>(emptyMap())}
 var diagnostics by remember{mutableIntStateOf(0)}
 val sources=remember(sourceRefresh,refresh){NexusStore.all(context)}
 val films=remember(refresh,localRefresh,Link.revision){library.all()}
 val watchlist=remember(refresh,localRefresh,Link.revision){CatalogVault.watchlist(context)}
 val homeState=rememberLazyListState()
 val roulette=remember{Roulette(context)}
 val deck=remember{InfinityDeck(context)}
 val store=remember{EclipsePrefs(context)}
 val revision=store.rev
 val presets=remember(revision){store.presets()}
 val discovery=EveningPick("Наугад",PickRule(unseen=store.bool("fresh12")))
 var presetName by rememberSaveable{mutableStateOf("")}
 val chosen=presets.firstOrNull{it.name==presetName}?:discovery
 var hub by rememberSaveable{mutableStateOf("")}
 var editPick by remember{mutableStateOf<EveningPick?>(null)}
 var actions by remember{mutableStateOf<CinemaEntry?>(null)}
 var auto by remember{mutableStateOf<String?>(null)}
 var playbackColor by remember{mutableIntStateOf(0xffd8bcff.toInt())}
 val upcoming=remember(revision,book){store.loadList("queue").filter(store::allows)}
 val winners=remember(revision,book){store.loadList("champions").filter(store::allows)}
 val journal=remember{Journal(context)}
 val sessions=remember(refresh,localRefresh){journal.all()}
 var flashback by rememberSaveable{mutableStateOf(false)}
 var mood by rememberSaveable{mutableStateOf(Mood.OBLIVION)}
 var tour by remember{mutableStateOf(emptyList<CinemaEntry>())}
 var currentKey by rememberSaveable{mutableStateOf("")}
 var previous by remember{mutableStateOf<CinemaEntry?>(null)}
 var previousMood by remember{mutableStateOf(mood)}
 var selectedMood by rememberSaveable{mutableStateOf("")}
 var rolling by remember{mutableStateOf(false)}

 var shelf by remember{mutableStateOf(ShelfFilter())}
 var filterSheet by remember{mutableStateOf(false)}
 var page by remember{mutableIntStateOf(0)}
 var pageRetry by remember{mutableIntStateOf(0)}
 var more by remember{mutableStateOf(true)}
 var fetching by remember{mutableStateOf(false)}
 var fetchError by remember{mutableStateOf(false)}
 var networkRows by remember{mutableStateOf(emptyList<CinemaEntry>())}
 var studioRows by remember{mutableStateOf(emptyList<CinemaEntry>())}
 val catalogState=rememberLazyListState()
 val catalog=remember(networkRows,studioRows,homeBatch,book){
    mergeCatalog(Premiere.archive+curated18+Direct20.movies+networkRows+studioRows+homeBatch.entries+book.catalog.map(Charts::bilingual))
 }
 val watchedIds=remember(films){films.filter{it.lastPlayed>0}.flatMap{listOf(it.catalogId.ifBlank{it.id},it.entry().stamp)}.toSet()}
 val allowed=remember(catalog,watchlist,revision){mergeCatalog(catalog+watchlist).filter(store::allows)}
 val suggestions191=remember(allowed,revision){store.recommend(allowed,rng=kotlin.random.Random(eveningDate(System.currentTimeMillis()).hashCode()))}
 val orbit19=rememberOrbit19(allowed,films,sessions,watchlist,store,chosen.rule.takeIf{presetName.isNotBlank()})
 var collection19 by remember{mutableStateOf("")}
 val choice19=when(collection19){"Для тебя"->orbit19.feed;"Попробуй новое"->orbit19.discover;else->emptyList()}
 LaunchedEffect(tab){if(tab!=3)collection19=""}
 var yesterday19 by remember{mutableStateOf(false)}
 var rolls19 by remember{mutableIntStateOf(0)}
 val pool=remember(chosen,allowed,watchedIds,revision){store.recommend(allowed.filter{chosen.rule.accepts(it,watchedIds)},chosen.rule)}
 fun candidatesFor(pick:EveningPick,all:List<CinemaEntry>):List<CinemaEntry>{
    if(pick!=discovery)return all
    return homeCandidates(all)
 }
 val hero=remember(currentKey,pool){
    pool.firstOrNull{it.drawKey==currentKey}?:run{
        val candidates=candidatesFor(chosen,pool)
        val key=deck.choose(candidates,currentKey,true)
        key?:RebornIndex.featured.first()
    }
 }
 SideEffect{if(pool.isNotEmpty()&&currentKey!=hero.drawKey)currentKey=hero.drawKey}
 val badge=chosen.mood?.name.orEmpty()
 val filteredCatalog=remember(catalog,shelf,watchedIds){shelf.apply(catalog,watchedIds)}
 LaunchedEffect(Unit){
    supervisorScope{
       listOf<suspend ()->List<CinemaEntry>>({PublicCinema.voice(false)},{PublicCinema.voice(true)}).forEach{call->
           launch{
              val data=withContext(Dispatchers.IO){runCatching{call()}.getOrDefault(emptyList())}
              studioRows=studioRows+data
           }
       }
    }
 }
 LaunchedEffect(shelf.genre,shelf.kind,page,pageRetry){
    val genre=genreNames.entries.firstOrNull{it.value==shelf.genre}?.key.orEmpty()
    val collection=when(shelf.kind){"Сериал"->listOf("series");"Все"->listOf("movie","series");else->listOf("movie")}
    fetching=true
    fetchError=false
    try{
       val chunks=if(genre=="Anime")listOf(withContext(Dispatchers.IO){runCatching{Anima18.fetch(page)}.getOrNull()}) else collection.map{kind->async(Dispatchers.IO){
           runCatching{PublicCinema.browse(kind,if(shelf.kind=="Мультфильм"&&genre.isBlank())"Animation" else genre,page*50)}.getOrNull()
       }}.awaitAll()
       val incoming=chunks.filterNotNull().flatten()
       fetchError=chunks.any{it==null}
       more=chunks.any{it!=null&&it.isNotEmpty()}&&page<199
       networkRows=(incoming+networkRows).distinctBy{it.id}.take(1200)
    }finally{fetching=false}
 }
 fun view(e:CinemaEntry,mode:String="",immediate:Boolean=false){
    selectedMood=mode;selected=Direct20.forMovie(Russian191.local(e));auto=if(immediate)e.id else null
 }
 fun recall(){if(sessions.isNotEmpty())store.increment("recall");flashback=true}
 var reel by remember{mutableStateOf(emptyList<CinemaEntry>())}
 Roulette17(reel){reel=emptyList()}
 fun reroll(profile:EveningPick,extended:Boolean=false){
    if(rolling)return
    val candidates=if(profile==chosen)pool else allowed.filter{profile.rule.accepts(it,watchedIds)}
    val skip=hero.drawKey
    val nextFilm=deck.choose(store.recommend(candidatesFor(profile,candidates),profile.rule),skip,true)
    if(pool.isNotEmpty()){previous=hero;previousMood=mood;roulette.remember(hero.id)}
    if(nextFilm!=null){currentKey=nextFilm.drawKey;rolls19++}
    presetName=if(profile==discovery)"" else profile.name
    mood=profile.mood?:Mood.OBLIVION
    if(nextFilm==null){notice="По этим условиям пока нет фильмов. Можно изменить фильтры кнопкой справа от названия режима.";return}
    if(extended)reel=reel17(candidatesFor(profile,candidates),nextFilm)
    rolling=true
    scope.launch{
       try{
           if(Rei.haptics)haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
           homeState.animateScrollToItem(0)
           delay(180)
           currentKey=nextFilm.drawKey
           roulette.remember(nextFilm.id)
           delay(240)
       }finally{rolling=false}
    }
 }
 val pick=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
 if(uri!=null){try{context.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);val name=context.contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{if(it.moveToFirst())it.getString(0)else null}?:"Локальное видео";library.upsert(Film(title=name,url=uri.toString(),note="Локальный файл"));localRefresh++;tab=2}catch(e:Exception){notice="Не удалось сохранить доступ к файлу"}}}
 fun goSite(url:String){if(Obsidian.classify(url)==1)try{context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}catch(e:Exception){notice="Не найден браузер"}}
 fun webPlayer(f:Film,mode:String,restart:Boolean=false,mirror:Boolean=false){
    val intent=Intent(context,WebTheaterActivity::class.java)
        .putStringArrayListExtra("pages",ArrayList(listOf(f.url)+f.alternatives))
        .putExtra("mirror14",mirror).putExtra("accent",playbackColor).putExtra("title",f.title).putExtra("film",f.json().toString()).putExtra("mood",mode).putExtra("restart",restart)
    runCatching{context.startActivity(intent)}.onFailure{goSite(f.url)}
 }
 fun openPlayer(f:Film,alts:List<String> = emptyList(),mode:String="",restart:Boolean=false,mirror:Boolean=false){
    if(WebProvider.entries.any{it.pageAllowed(f.url)}){webPlayer(f,mode,restart,mirror);return}
    context.startActivity(Intent(context,PlayerActivity::class.java).putExtra("id",f.id).putExtra("mirror14",mirror).putExtra("accent",playbackColor).putExtra("resume",f.position).putExtra("mood",mode).putExtra("restart",restart).putStringArrayListExtra("alternatives",ArrayList((alts+f.alternatives).filter{it!=f.url}.distinct())))}
 fun launchSource(){tab=3;selected=null;selectedFilm=null;sourceDialog=true}
 val searchState=rememberLazyListState()
 var lounge15 by remember{mutableStateOf(false)}
 var blind14 by remember{mutableStateOf(false)}
 Afterglow17(sessions,films,store){
    selected=null;selectedFilm=null;tab=0;hub="";flashback=false;auto=null
    reroll(chosen)
 }
 val network=networkEpoch()
 LaunchedEffect(refresh,network){
    val pair=Link.paired(context)
    if(safeLink(pair)&&context.getSharedPreferences("core13",0).getBoolean("sync14",false)){
        delay(700)
        runCatching{sync14(context,pair)}
    }
 }
 var retry by remember{mutableIntStateOf(0)}
 var passed by remember(selected?.id,network,retry){mutableStateOf(emptyList<String>())}
 var probed by remember(selected?.id,network,retry){mutableStateOf(false)}
 val regularWeb=remember(selected?.id,selected?.year){
    selected?.let{e->e.year.length==4&&Premiere.all.none{sameWork(it,e)}&&e.streams.isEmpty()}==true
 }
 val openMovie=selected?.streams.orEmpty().any{Direct20.info(it)!=null}
 val eligible=regularWeb||(openMovie&&probed&&passed.isEmpty())||(panel&&selected?.year?.length==4)
 var preview by remember(hero.drawKey,options.enabled){mutableStateOf("")}
 LaunchedEffect(hero.drawKey,tab,selected?.id,selectedFilm?.id,hub,options.enabled,refresh,revision,network){
    if(tab!=0||selected!=null||selectedFilm!=null||hub.isNotEmpty()||pool.isEmpty()||!store.bool("preflight",true))return@LaunchedEffect
    if(hero.streams.isNotEmpty()||Premiere.all.any{sameWork(it,hero)}||options.enabled.isEmpty())return@LaunchedEffect
    delay(1050)
    preview="Ищем плеер…"
    val probes=mutableListOf<CheckResult>()
    var count=0
    WebCatalog.inspect(hero,options.enabled,false,Routes20.network(context),options.preferred){
        probes.add(it)
        if(it.option!=null){
            count++
            preview="Страниц с плеером · "+count
        }
    }
    if(count==0)preview=if(probes.any{connectionIssue(it.status)})"Проверь сеть" else "Нет совпадений"
 }
 val checks=remember(selected?.id,eligible,retry,options.enabled,network){mutableStateMapOf<WebProvider,CheckResult>()}
 val webBusy=eligible&&checks.size<options.enabled.size
 LaunchedEffect(selected?.id,eligible,retry,options.enabled,network){
    val e=selected?:return@LaunchedEffect
    if(!eligible)return@LaunchedEffect
    lastProbe=e
    lastResults=emptyMap()
    WebCatalog.inspect(e,options.enabled,retry>0,Routes20.network(context),options.preferred){result->
        checks[result.provider]=result
        lastResults=checks.toMap()
        result.option?.let{opt->
            val extra=opt.hit.asEntry().copy(original=opt.original,runtime=if(opt.runtime>0)opt.runtime.toString()+" мин" else "",overview=opt.plot)
            selected?.takeIf{it.id==e.id}?.let{selected=it.enrich(extra)}
        }
    }
 }
 var testing by remember{mutableStateOf(false)}
 LaunchedEffect(panel,diagnostics,options.enabled,network){
    if(!panel||selected!=null)return@LaunchedEffect
    testing=true
    lastResults=emptyMap()
    try{WebCatalog.inspect(lastProbe,options.enabled,true,Routes20.network(context),options.preferred){result->
        lastResults=lastResults+(result.provider to result)
    }}finally{testing=false}
 }
 var waitPreferred by remember(selected?.id,retry,options.enabled,network){mutableStateOf(true)}
 LaunchedEffect(selected?.id,retry,options.enabled,network){
    if(eligible){delay(if(options.preferred.isBlank())2200 else 3500);waitPreferred=false}
 }
 val sourcePriority=remember(selected?.id,options,films){
    options.preferred.ifBlank{
        val last=films.filter{it.lastPlayed>0&&it.catalogId==selected?.id}.maxByOrNull{it.lastPlayed}
        options.enabled.firstOrNull{last!=null&&it.pageAllowed(last.url)}?.key.orEmpty()
    }
 }
 val webChoices=remember(checks.toMap(),options,sourcePriority,network){Routes20.web(context,orderWeb(checks.values.mapNotNull{it.option},options.voice,sourcePriority),options.preferred)}
 fun startWeb(e:CinemaEntry,option:WebOption,mirror:Boolean=false,part:Part22?=null){
    panel=false
    val link=option.hit.page
    val stored=films.firstOrNull{f->(f.catalogId==e.id||sameWork(f.entry(),e))&&WebProvider.entries.any{it.pageAllowed(f.url)}}
    val prior=films.filter{it.catalogId==e.id||sameWork(it.entry(),e)}.maxByOrNull{it.lastPlayed}
    val f=(stored?:Film(title=e.title,url=link,position=prior?.position?:0L,duration=prior?.duration?:0L)).copy(
       url=link,title=e.title,note="Веб-плеер · "+option.hit.provider.label,
       poster=e.poster,backdrop=e.backdrop,original=e.original,year=e.year,kind=e.kind,catalogId=e.id,
       alternatives=webChoices.map{it.hit.page}.filter{it!=link})
    webPlayer(f.pick22(context,part),selectedMood,mirror=mirror)
 }
 var errors by remember(selected?.id){mutableStateOf(emptyList<String>())}
 fun start(e:CinemaEntry,links:List<String>,mode:String,mirror:Boolean=false){
    val url=links.firstOrNull()?:return
    val existing=library.all().firstOrNull{(it.catalogId==e.id&&WebProvider.entries.none{p->p.pageAllowed(it.url)})||it.url in links}
    val prior=films.filter{it.catalogId==e.id||sameWork(it.entry(),e)}.maxByOrNull{it.lastPlayed}
    val f=(existing?:Film(title=e.title,url=url,note=e.source,position=prior?.position?:0L,duration=prior?.duration?:0L)).copy(
       url=url,title=e.title,poster=e.poster,backdrop=e.backdrop,original=e.original,year=e.year,
       kind=e.kind,catalogId=e.id,alternatives=links.filter{it!=url})
    library.upsert(f)
    localRefresh++
    openPlayer(f,mode=mode,mirror=mirror)
 }
 fun play(e:CinemaEntry){
    if(resolving||selected?.id!=e.id)return
    val chosenUrl=e.streams.firstOrNull{it in passed}?:passed.firstOrNull()?:return
    resolving=true
    start(e,Direct20.choices(chosenUrl,passed),selectedMood)
    scope.launch{delay(650);resolving=false}
 }
 LaunchedEffect(token,sourceRefresh){
    val cached=withContext(Dispatchers.IO){CatalogVault.read(context,"",token.isNotBlank())}
    if(cached.isNotEmpty())homeBatch=SearchBatch((cached+Premiere.archive+curated18).distinctBy{it.id})
    val live=CinemaCatalog.search(context,"")
    if(live.entries.isNotEmpty()||cached.isEmpty())homeBatch=live
 }
 LaunchedEffect(selected?.id,sourceRefresh,retry){
    val e=selected?:return@LaunchedEffect
    detailChecking=true
    errors=emptyList()
    try{
       val seed=Premiere.all.firstOrNull{sameWork(it,e)}
       if(seed!=null)selected=e.enrich(seed)
       val known=catalog.firstOrNull{sameWork(it,e)}
       if(known!=null)selected=(selected?:e).enrich(known)
       coroutineScope{
          fun check(name:String,fetch:suspend ()->CinemaEntry?){
             launch{
                try{
                   val result=withContext(Dispatchers.IO){fetch()}?:return@launch
                   selected?.takeIf{it.id==e.id}?.let{selected=it.enrich(result)}
                }catch(ex:CancellationException){throw ex}
                catch(ex:Exception){errors=errors+name}
             }
          }

          if(e.id.startsWith("mos-"))
             check("Мосфильм"){PublicCinema.studio(e)}
          if(seed==null){
             check("Red Head Sound"){PublicCinema.voice(e.kind=="Сериал").firstOrNull{sameWork(it,e)}}
             if(e.streams.isEmpty()&&e.kind!="Сериал")check("Internet Archive"){PublicCinema.archive(e)}
          }
          if(seed==null&&e.title.russian()&&(!e.overview.russian()||e.overview.length<85))
             check("Описание"){Atlas.wiki(e)}
          if(e.imdb.isNotBlank())check("Cinemeta"){PublicCinema.profile(e)}
          if((seed==null&&e.imdb.isBlank())||sources.isNotEmpty()){
             check("Каталог"){
                val found=CinemaCatalog.search(context,e.title).entries.firstOrNull{sameWork(e,it)}
                if(found!=null&&found.imdb.isNotBlank())found.enrich(runCatching{PublicCinema.profile(found)}.getOrNull()?:found) else found
             }
          }
       }
    }finally{detailChecking=false}
 }
 LaunchedEffect(selected?.id,selected?.streams,retry,network){
    val e=selected?:return@LaunchedEffect
    probed=false
    passed=emptyList()
    if(e.streams.isNotEmpty())passed=CinemaCatalog.orderedStreams(context,e){url->
        if(selected?.id==e.id&&url !in passed)passed=passed+url
    }
    probed=true
 }
 LaunchedEffect(query,token,sourceRefresh,catalog,options.enabled){
    val text=query.trim()
    if(text.length<2){batch=SearchBatch(emptyList());loading=false;return@LaunchedEffect}
    loading=true
    if(searchState.firstVisibleItemIndex>0)searchState.scrollToItem(0)
    val local=withContext(Dispatchers.Default){
        val spec=Discovery.parse(text)
        val term=spec.text.ifBlank{text}
        catalog.filter{
            (spec.year.isBlank()||spec.year==it.year)&&(RebornIndex.rank(it,term)>=60||term==it.year||it.people.contains(term,true)||it.genre.contains(term,true))
        }.sortedByDescending{RebornIndex.rank(it,term)}
    }
    batch=SearchBatch(local)
    delay(430)
    try{
       val cached=withContext(Dispatchers.IO){CatalogVault.read(context,text,token.isNotBlank())}
       if(cached.isNotEmpty())batch=SearchBatch((local+cached).distinctBy{it.id})
       val live=CinemaCatalog.search(context,text)
       batch=live.copy(entries=mergeCatalog(local+live.entries))
    }finally{loading=false}
 }
 LaunchedEffect(auto,selected?.id,passed,webChoices,webBusy,waitPreferred,probed,detailChecking){
    val e=selected
    if(e==null){auto=null;return@LaunchedEffect}
    if(e.id!=auto)return@LaunchedEffect
    val preferred=options.enabled.firstOrNull{it.key==sourcePriority}
    val first=webChoices.firstOrNull()
    when{
       passed.isNotEmpty()->{auto=null;play(e.copy(streams=passed))}
       first!=null&&(!webBusy||!waitPreferred||(preferred==null||preferred in checks)&&(!options.fallback||webChoices.size>=2&&first.hit.provider.eclipse))->{auto=null;startWeb(e,first)}
       !detailChecking&&probed&&!webBusy->{
          delay(300)
          if(auto==e.id&&selected?.id==e.id){
             auto=null
             val embed=e.places.firstOrNull{it.embed.isNotBlank()&&officialEmbed(it.embed)}
             if(embed!=null)runCatching{context.startActivity(Intent(context,StudioPlayerActivity::class.java).putExtra("title",e.title)
                .putExtra("embed",embed.embed).putExtra("external",embed.url).putExtra("service",embed.name))}
          }
       }
    }
 }
 if(hub.isNotEmpty()&&selected==null&&selectedFilm==null){
    val close={hub=""}
    val launch={e:CinemaEntry,mode:String->hub="";view(catalog.firstOrNull{sameWork(it,e)}?:e,mode,true)}
    MaterialTheme(colorScheme=MaterialTheme.colorScheme.copy(primary=lavender)){
        Surface(color=Night,contentColor=Ink,modifier=Modifier.fillMaxSize()){
            when(hub){
                "CHARTS"->pages.SaveableStateProvider("chart"){ChartsPage(book,{book=it},allowed,watchedIds,deck,close,{view(it)},{tour=it;hub="CHARTDUEL"})}
                "CHARTDUEL"->DuelPage(EveningPick("Рейтинг",PickRule(kind="Всё")),emptyList(),tour,watchedIds,watchlist,store,{hub="CHARTS"},launch)
                "DUEL"->DuelPage(chosen,presets,allowed,watchedIds,watchlist,store,close,launch)
                "RELICS"->VaultPage(sessions,films,store,close)
                "VAULT"->ListsPage(store,catalog,close){view(it)}
                "CHRONICLES"->Chronicles(sessions,store,close)
                else->EveningPlanner(hub,chosen,presets,allowed,watchedIds,store,close){e,mode->
                    val quick=hub=="CHAOS"
                    hub="";view(catalog.firstOrNull{sameWork(it,e)}?:e,mode,quick)
                }
            }
        }
    }
    return
 }
 if(flashback){
    BackHandler{flashback=false}
    Surface(Modifier.fillMaxSize(),color=Night,contentColor=Ink){EveningHistory(sessions,films,{flashback=false},{
        journal.clear();library.clearHistory();roulette.clear();deck.clear();store.clearHistory();localRefresh++
    }){f,mode,restart->openPlayer(f,mode=mode,restart=restart)}}
    return
 }
 BackHandler(selected!=null||selectedFilm!=null||tab!=0){if(selected!=null||selectedFilm!=null){selected=null;selectedFilm=null}else if(tab==3&&collection19.isNotEmpty())collection19="" else if(tab==4)tab=2 else tab=0}
 val titles=listOf("Главная","Поиск","Моё","Каталог","Настройки")
 
 val active=selected?:selectedFilm?.entry()
 var target by remember(active?.id){mutableStateOf(Color.White)}
 val neon by animateColorAsState(target,tween(480),label="film neon")
 val accent=if(active==null)optics.accent else neon
 SideEffect{playbackColor=(if(active==null||neon==Color.White)mood.tint else neon).toArgb()}
 MaterialTheme(colorScheme=MaterialTheme.colorScheme.copy(primary=accent,secondary=accent,outline=if(active==null)Line else accent.copy(alpha=.52f))){
 val win=window16()
 val data23=if(collection19.isEmpty())filteredCatalog else choice19
 val rows23=remember(data23,win.posters){data23.chunked(win.posters)}
 if(tab==3&&active==null)Warm23(catalogState,data23,win.posters,if(collection19.isNotEmpty())1 else if(shelf==ShelfFilter())4 else 2)
 val navigate:(Int)->Unit={i->
    if(i!=tab)if(Rei.haptics)haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    if(i==tab)scope.launch{when(i){0->homeState.animateScrollToItem(0);1->searchState.animateScrollToItem(0);3->catalogState.animateScrollToItem(0)}}
    tab=i;selected=null;selectedFilm=null
 }
 Row(Modifier.fillMaxSize().displayCutoutPadding()){
 if(win.tablet)GlassNavigation(if(active==null)tab else -1,titles,navigate)
 Scaffold(containerColor=Night,topBar={
 if(active!=null)Row(Modifier.fillMaxWidth().padding(horizontal=10.dp),verticalAlignment=Alignment.CenterVertically){
    IconButton(onClick={selected=null;selectedFilm=null}){Icon(Icons.Default.ArrowBack,"Назад",tint=accent)}
    Box(Modifier.weight(1f)){Venus15(accent,Modifier.width(116.dp))}
    IconButton(onClick={hub="";tab=1;selected=null;selectedFilm=null}){Icon(Icons.Default.Search,"Поиск",tint=accent)}
 }
 },bottomBar={
 if(active==null&&!win.tablet)GlassNavigation(if(tab==4)2 else tab,titles,navigate)
 }){pad->
 Row(Modifier.padding(pad).fillMaxSize()){
 if(win.split && active!=null)key(active.id){
    Column(Modifier.fillMaxWidth(.39f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(20.dp)){
       FilmHeader(active){target=it}
    }
 }
 Box(Modifier.weight(1f).fillMaxHeight()){
 val detail=selected;val film=selectedFilm
 when{
 detail!=null->key(detail.id){LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
 if(!win.split)item{FilmHeader(detail){target=it}}
 val scores=checks[WebProvider.MEDIA]?.option
 if(scores!=null&&(scores.kp.isNotBlank()||scores.imdbScore.isNotBlank()))item{
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
        if(scores.kp.isNotBlank())Text("КП  "+scores.kp,color=Color(0xFFFF9F62),fontWeight=FontWeight.Bold)
        if(scores.imdbScore.isNotBlank())Text("IMDb  "+scores.imdbScore,color=Color(0xFFFFD663),fontWeight=FontWeight.Bold)
        Text("по данным KinoGo Media",color=Muted,fontSize=11.sp)
    }
 }
 val sites=detail.places.sortedByDescending{it.embed.isNotBlank()}
 fun visit(d:Destination){
    if(d.embed.isNotBlank()&&officialEmbed(d.embed)){
       val intent=Intent(context,StudioPlayerActivity::class.java).putExtra("title",detail.title)
           .putExtra("embed",d.embed).putExtra("external",d.url).putExtra("service",d.name)
       runCatching{context.startActivity(intent)}.onFailure{goSite(d.url)}
    }else goSite(d.url)
 }
 val local=films.firstOrNull{file->
     file.url.startsWith("content:")&&detail.year.isNotBlank()&&listOf(detail.title,detail.original).any{
        it.isNotBlank()&&cleanTitle(file.title.substringBeforeLast('.'))==cleanTitle(it+" "+detail.year)
     }
 }
 val busy=detailChecking||!probed||webBusy
 val favoriteProvider=options.enabled.firstOrNull{it.key==sourcePriority}
 val first=webChoices.firstOrNull()?.takeUnless{webBusy&&waitPreferred&&favoriteProvider!=null&&favoriteProvider !in checks}
 item{
    val cta=when{
        local!=null->"Смотреть с устройства"
        passed.isNotEmpty()->if(films.any{it.catalogId==detail.id&&resumeEligible(it.position,it.duration)})"Продолжить" else "Смотреть"
        first!=null->if(films.any{it.catalogId==detail.id&&resumeEligible(it.position,it.duration)})"Продолжить" else "Смотреть"
        sites.firstOrNull()?.embed?.isNotEmpty()==true->"Плеер · "+sites.first().name
        busy->"Ищем видео…"
        sites.isNotEmpty()->"Открыть · "+sites.first().name
        else->""
    }
    val ready=local!=null||passed.isNotEmpty()||first!=null||sites.any{it.embed.isNotBlank()}||(!busy&&sites.isNotEmpty())
    if(cta.isNotBlank())Button(onClick={
        when{
          local!=null->openPlayer(local,mode=selectedMood)
          passed.isNotEmpty()->play(detail.copy(streams=passed))
          first!=null->startWeb(detail,first)
          sites.isNotEmpty()->visit(sites.first())
        }
    },enabled=auto==null&&!resolving&&ready,modifier=Modifier.fillMaxWidth().height(54.dp),shape=CircleShape){
        if(!ready)CircularProgressIndicator(Modifier.size(18.dp),strokeWidth=2.dp)
        else Icon(Icons.Default.PlayArrow,null)
        Spacer(Modifier.width(8.dp));Text(cta,fontSize=16.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
    }else Row(verticalAlignment=Alignment.CenterVertically){
        Text(if(checks.isEmpty())"Видео пока не найдено" else pulseSummary(checks.values),Modifier.weight(1f),color=Muted)
        TextButton(onClick={retry++}){Text("Повторить")}
    }
 }
 if(detail.kind=="Сериал")item{
    SeriesCard22(detail,films.filter{sameWork(it.entry(),detail)}.maxByOrNull{it.lastPlayed}){part->
        val option=webChoices.firstOrNull{it.hit.provider.eclipse}
        if(option!=null)startWeb(detail,option,part=part)
        else if(busy)android.widget.Toast.makeText(context,"Идёт проверка источников. Повтори выбор через несколько секунд.",0).show()
        else{panel=true;android.widget.Toast.makeText(context,"Выбор серий доступен в совместимом плеере ECLIPSE",0).show()}
    }
 }
 val mem15=films.filter{sameWork(it.entry(),detail)&&resumeEligible(it.position,it.duration)}.maxByOrNull{it.lastPlayed}
 if(mem15!=null)item{Memory15(mem15){pos->if(!replay15(context,mem15,pos,playbackColor,options.enabled))notice="Включи сохранённый источник в NEXUS"}}
 if(eligible||openMovie||detail.year.length==4)item{SourceLine(options,checks,webBusy||openMovie&&!probed,if(passed.isNotEmpty())passed.size else null){panel=true}}
 item{OutlinedButton(onClick={CatalogVault.toggle(context,detail);localRefresh++;if(Rei.haptics)haptic.performHapticFeedback(HapticFeedbackType.LongPress)},modifier=Modifier.fillMaxWidth()){ReiHeart(watchlist.any{it.id==detail.id});Spacer(Modifier.width(8.dp));Text(if(watchlist.any{it.id==detail.id})"Убрать из списка просмотра" else "Хочу посмотреть")}}
 item{
    val verdict=remember(revision,detail.stamp){store.rating(detail.stamp)}
    PairButton(detail,local!=null||passed.isNotEmpty()||first!=null){
        when{
            local!=null->openPlayer(local,mode=selectedMood,mirror=true)
            passed.isNotEmpty()->start(detail,Direct20.choices(passed.first(),passed),selectedMood,true)
            first!=null->startWeb(detail,first,true)
        }
    }
    val boost=store.loadList("more").any{sameWork(it,detail)}
    TextButton(onClick={if(store.loadList("less").any{sameWork(it,detail)})store.toggleList("less",detail);store.toggleList("more",detail)}){Text(if(boost)"✓ Больше такого" else "Больше такого")}
    SettingRow("Оценить и сохранить",verdicts.getOrNull(verdict)?:"Мои коллекции · Исключения"){actions=detail}
 }
 if(detail.trailer.isNotBlank())item{SettingRow("Трейлер","YouTube"){goSite(detail.trailer)}}
 if(detail.overview.isNotBlank())item{Text(detail.overview,color=Muted,lineHeight=24.sp)}
 val note=eveningNote(detail)
 if(note.isNotBlank())item{
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(accent.copy(.08f)).padding(16.dp)){
       Text("ИЗ ПРОТОКОЛА ВЕЧЕРА",fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=1.6.sp,color=accent)
       Text(note,Modifier.padding(top=6.dp),color=Ink,lineHeight=22.sp)
    }
 }
 if(detail.infoUrl.isNotBlank())item{TextButton(onClick={goSite(detail.infoUrl)}){Text("Википедия · CC BY-SA")}}
 if(detail.people.isNotBlank())item{Section("Создатели и актёры");Text(detail.people,color=Muted)}
 if(sites.isNotEmpty()||passed.isNotEmpty()||first!=null)item{Section("Где смотреть")}
 item{ServicesPanel18(detail)}
 items(webChoices){option->SettingRow(option.hit.provider.label,"Веб-плеер · "+(if(option.hit.series)Memory22.seen(context,option.hit.page).ifBlank{"Сериал"} else "Сторонний сайт")){startWeb(detail,option)}}
 if(errors.isNotEmpty())item{Text("Нет ответа · "+errors.joinToString(),fontSize=12.sp,color=Muted)}
 if(sites.any{it.embed.isNotBlank()})item{Text("Плееры площадок управляют просмотром самостоятельно. История VESPER доступна для прямого видео.",fontSize=12.sp,color=Muted)}
 items(passed){url->
    val edition=Direct20.info(url)
    SettingRow(edition?.label?:Uri.parse(url).host?:"Видео",edition?.summary?:streamName(url)+"  ·  В плеере VESPER"){
        if(!resolving)play(detail.copy(streams=listOf(url)))
    }
 }
 items(sites){site->SettingRow(site.name,if(site.embed.isNotBlank())"Плеер площадки в приложении" else "Открыть на сайте"){visit(site)}}
 if(!busy&&passed.isEmpty()&&sites.isEmpty()&&first==null)item{
    Rail("С прямыми ссылками",suggestions191.filter{it.streams.isNotEmpty()&&it.id!=detail.id}.shuffled(kotlin.random.Random(detail.id.hashCode())).take(8)){view(it,selectedMood)}
 }
 if(detail.page.isNotBlank()&&WebProvider.entries.none{it.pageAllowed(detail.page)}&&sites.none{it.url==detail.page})item{TextButton(onClick={goSite(detail.page)}){Text(detail.source.substringBefore(" · ").ifBlank{"О фильме на сайте"})}}
 val related=suggestions191.filter{it.kind==detail.kind&&!sameWork(it,detail)&&it.poster.isNotBlank()}.sortedByDescending{row->
    row.genre.split(", ").count{it.isNotBlank()&&detail.genre.contains(it,true)}*3+(if(row.source==detail.source)1 else 0)
 }.take(10)
 if(related.isNotEmpty())item{Rail("Ещё по теме",related){view(it,selectedMood)}}
 }
 }
 film!=null->LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
 if(!win.split)item{FilmHeader(film.entry()){target=it}}
 item{Button(onClick={openPlayer(film)},modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.PlayArrow,null);Text(if(film.position>0)"Продолжить" else "Смотреть")}}
 item{OutlinedButton(onClick={val f=film.copy(favorite=!film.favorite);library.upsert(f);selectedFilm=f;localRefresh++},modifier=Modifier.fillMaxWidth()){Text(if(film.favorite)"Убрать из избранного" else "В избранное")}}
 item{TextButton(onClick={library.remove(film.id);selectedFilm=null;localRefresh++}){Text("Удалить из медиатеки")}}
 }
 tab==0->LazyColumn(Modifier.fillMaxSize(),state=homeState,contentPadding=PaddingValues(bottom=20.dp),verticalArrangement=Arrangement.spacedBy(22.dp)){
 item{
    EveningHome(mood,hero,rolling,
        sessions.any{it.evening!=eveningDate(System.currentTimeMillis())&&it.category==Mood.OBLIVION&&System.currentTimeMillis()-it.start in 0..172800000L},
        {m->reroll(presets.first{it.mood==m})},{reroll(chosen)},{view(hero,badge)},{recall()},{tab=1},
        chosen,presets,{editPick=it},{reroll(it)},{if(it=="LOUNGE")lounge15=true else if(it=="INFINITY")reroll(discovery)else if(it=="BLIND14")blind14=true else hub=it},{view(hero,badge,true)},pool.isNotEmpty(),if(store.bool("preflight",true))preview else "",{reroll(chosen,true)})
 }
 item{val fresh=arrivals22(films);if(fresh.isNotEmpty())Rail("Новые серии",fresh){view(it)}}
 val ongoing=films.filter{!it.catalogId.startsWith("open-")&&resumeEligible(it.position,it.duration)}.sortedByDescending{it.lastPlayed}
 if(ongoing.isNotEmpty())item{Section("На чём мы остановились?",Modifier.padding(horizontal=20.dp));LazyRow(contentPadding=PaddingValues(horizontal=20.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){items(ongoing){f->FilmTile(f){if(!replay15(context,f,f.position,playbackColor,options.enabled))view(f.entry())}}}}
 item{
    if(rolls19==10)Text("Десять дублей. Может, оставим этот?",Modifier.padding(horizontal=20.dp),color=champagne19)
    val itemsForMood=pool.filter{it.id!=hero.id&&it.poster.isNotBlank()}.take(24)
    Rail((chosen.mood?.badge?:chosen.name)+"  ·  На вечер",itemsForMood){view(it,badge)}
    previous?.takeIf{it in pool}?.let{last->TextButton(onClick={view(last,previousMood.name)},modifier=Modifier.padding(horizontal=12.dp)){Text("↶  Предыдущий выбор · "+last.title,maxLines=1,overflow=TextOverflow.Ellipsis)}}
 }
 if(upcoming.isNotEmpty())item{
    Rail("Программа вечера",upcoming){e->view(catalog.firstOrNull{sameWork(e,it)}?:e,badge)}
    TextButton(onClick={store.saveList("queue",emptyList())},modifier=Modifier.padding(start=12.dp)){Text("Очистить программу")}
 }
 if(winners.isNotEmpty())item{Rail("Победители DUEL",winners){e->view(catalog.firstOrNull{sameWork(e,it)}?:e)}}
 if(watchlist.isNotEmpty())item{Rail("Хочу посмотреть",watchlist.filter(store::allows).take(16)){view(it)}}
 val hits=suggestions191.filter{it.popularity>0&&it.poster.isNotBlank()&&it.kind!="Сериал"}
    .sortedByDescending{it.popularity}.take(10)
 if(hits.size==10)item{
    Section("Топ-10 фильмов",Modifier.padding(horizontal=20.dp))
    LazyRow(contentPadding=PaddingValues(horizontal=18.dp),horizontalArrangement=Arrangement.spacedBy(14.dp)){
       items(hits.size){i->
          val entry=hits[i]
          Column(Modifier.width(157.dp).clickable{view(entry)}){
            Box(Modifier.fillMaxWidth().height(184.dp)){
                Art(entry,Modifier.align(Alignment.TopEnd).width(125.dp).fillMaxHeight().clip(RoundedCornerShape(18.dp)))
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color.Transparent,Night.copy(.77f)))))
                Text((i+1).toString(),Modifier.align(Alignment.BottomStart),style=androidx.compose.ui.text.TextStyle(
                    fontSize=86.sp,lineHeight=88.sp,letterSpacing=(-7).sp,fontWeight=FontWeight.Black,
                    brush=Brush.verticalGradient(listOf(Ink,mood.tint)),shadow=androidx.compose.ui.graphics.Shadow(Night,blurRadius=22f)))
            }
            Text(entry.title,maxLines=2,fontWeight=FontWeight.SemiBold,fontSize=14.sp,lineHeight=18.sp,overflow=TextOverflow.Ellipsis)
            Text(listOf(entry.year,entry.genre.substringBefore(',')).filter{it.isNotBlank()}.joinToString(" · "),fontSize=12.sp,color=Muted,maxLines=1)
          }
       }
    }
 }

 if(orbit19.feed.isNotEmpty())item{Box(Modifier.padding(horizontal=20.dp)){
    Picks19("Для тебя",orbit19.reason,orbit19.feed,{tab=3;collection19="Для тебя";scope.launch{catalogState.scrollToItem(0)}}){view(it)}
 }}
 val popular=suggestions191.filter{it.popularity>0&&it.kind=="Сериал"}.sortedByDescending{it.popularity}.take(18)
 if(popular.isNotEmpty())item{Rail("Популярные сериалы",popular){view(it)}}
 val voice=suggestions191.filter{it.places.any{p->p.name.substringBefore(" · ")=="Red Head Sound"}}
 if(voice.isNotEmpty())item{Rail("Red Head Sound",voice){view(it)}}


 val today=java.text.SimpleDateFormat("yyyy-MM-dd",java.util.Locale.ROOT).format(java.util.Date())
 val recent=suggestions191.filter{it.released.isNotBlank()&&it.poster.isNotBlank()&&it.released<=today}.sortedByDescending{it.released}
 if(recent.isNotEmpty())item{Rail("Недавние премьеры",recent.take(14)){view(it)}}
 item{Rail("Классика · Прямое видео",Direct20.movies.filter(store::allows)){view(it)}}
 val mine=homeBatch.entries.filter{it.streams.isNotEmpty()&&it.id !in Premiere.all.map{r->r.id}}
 if(mine.isNotEmpty())item{Rail("Личные источники",mine){view(it)}}
 val more=suggestions191.filter{it.kind=="Сериал"&&it !in popular}
 if(more.isNotEmpty())item{Section("Сериалы",Modifier.padding(horizontal=20.dp));LazyRow(contentPadding=PaddingValues(horizontal=20.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)){items(more.take(30)){e->PosterTile(e){view(e)}}}}

 }
 tab==1->LazyColumn(Modifier.fillMaxSize(),state=searchState,contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
 item{Section("Поиск");OutlinedTextField(value=query,onValueChange={query=it.take(100)},keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),keyboardActions=KeyboardActions(onSearch={saveQuery()}),modifier=Modifier.fillMaxWidth(),singleLine=true,shape=CircleShape,leadingIcon={Icon(Icons.Default.Search,null)},placeholder={Text("Название, актёр, жанр или год")})}
 secret19(query)?.let{line->item{
    when(query.trim().uppercase()){
        "Я НЕ ЗНАЮ"->TextButton(onClick={(orbit19.feed.randomOrNull()?:pool.randomOrNull())?.let{view(it)}}){Text(line)}
        "ЧТО МЫ ВЧЕРА СМОТРЕЛИ","ЧТО МЫ ВЧЕРА СМОТРЕЛИ?"->TextButton(onClick={yesterday19=true;lounge15=true}){Text(line)}
        else->Text(line,color=champagne19)
    }
 }}
 if(query.isBlank()&&history.isNotEmpty())item{
 Row(verticalAlignment=Alignment.CenterVertically){Text("Недавние",Modifier.weight(1f));TextButton(onClick={history=emptyList();prefs.edit().remove("recent").apply()}){Text("Очистить")}}
 LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){items(history){v->Pill(v,false){query=v}}}
 }
 if(query.isBlank())item{Text(if(token.isBlank())"Ищи по русскому или оригинальному названию. Год можно добавить в конце." else "Например, «драма 2024» или «Кейт Бланшетт»",color=Muted,fontSize=13.sp)}
 val hints=if(query.isBlank())genres.keys.toList() else suggestions
 if(hints.isNotEmpty())item{LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){items(hints){v->Pill(v,false){query=v;saveQuery()}}}}
 item{LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){items(listOf("Все","Фильм","Сериал","Мультфильм")){v->Pill(v,filter==v){filter=v}}}}
 item{Row(verticalAlignment=Alignment.CenterVertically){Switch(checked=onlyPlayable,onCheckedChange={onlyPlayable=it});Spacer(Modifier.width(10.dp));Text("Только с вариантами просмотра",fontSize=13.sp,color=Ink.copy(alpha=.72f))}}
 if(query.trim().length<2)item{Section("Кино на вечер");LazyRow(horizontalArrangement=Arrangement.spacedBy(10.dp)){items(suggestions191.filter{it.kind!="Сериал"}.take(12)){e->PosterTile(e){view(e)}}}}
 if(loading)item{Row(verticalAlignment=Alignment.CenterVertically){CircularProgressIndicator(Modifier.size(22.dp),strokeWidth=2.dp);Spacer(Modifier.width(10.dp));Text("Ищем в каталогах…",color=Ink.copy(alpha=.72f))}}
 val found=batch.entries.filter{(filter=="Все"||it.kind==filter)&&(!onlyPlayable||it.hasOption)}
 if(!loading&&found.isEmpty()&&query.length>=2)item{Text(if(onlyPlayable)"В каталоге пока нет готовых вариантов. Сними фильтр и открой карточку для автопоиска." else "Ничего не найдено",color=Ink.copy(alpha=.72f))}
 if(batch.failures.isNotEmpty())item{Text("Нет ответа: "+batch.failures.joinToString(),color=Ink.copy(alpha=.72f),fontSize=12.sp)}
 items(found,key={it.id}){e->ResultTile(e){saveQuery();view(e)}}
 }
 tab==2->LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
 item{Row(verticalAlignment=Alignment.CenterVertically){Section("Медиатека",Modifier.weight(1f));IconButton(onClick={tab=4}){Icon(Icons.Default.Settings,"Настройки")};IconButton(onClick={pick.launch(arrayOf("video/*"))}){Icon(Icons.Default.Add,"Файл с телефона")}};LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){items(listOf("Все","Избранное","История","Хочу посмотреть","Локальные")){v->FilterChip(selected=libraryFilter==v,onClick={libraryFilter=v},label={Text(v)})}}}
 item{
    val awards=remember(sessions,films,revision){trophies(sessions,films,store)}
    Passport19(sessions,orbit19,awards){hub="RELICS"}
 }
 item{SettingRow("Мои коллекции","Оценки · Исключения"){hub="VAULT"}}
 item{SettingRow("Летопись вечеров","Отчёт за месяц · Сохранить в PNG"){hub="CHRONICLES"}}
 item{SettingRow("NEXUS","Источники · Озвучка · "+options.voice){panel=true}}
 item{SettingRow("Вспомнить прошлое",if(sessions.isEmpty())"Хроника киновечеров" else "Последний сеанс в "+sessions.first().time){recall()}}
 val filtered=when(libraryFilter){"Избранное"->films.filter{it.favorite};"История"->films.filter{it.lastPlayed>0}.sortedByDescending{it.lastPlayed};"Локальные"->films.filter{Obsidian.classify(it.url)==2};"Хочу посмотреть"->emptyList();else->films}
 if(libraryFilter=="Хочу посмотреть"||libraryFilter=="Все"){if(watchlist.isNotEmpty())item{Section("Хочу посмотреть");LazyRow(horizontalArrangement=Arrangement.spacedBy(10.dp)){items(watchlist,key={it.id}){e->PosterTile(e){view(e)}}}}}
 if(filtered.isEmpty()&&(libraryFilter!="Все"&&libraryFilter!="Хочу посмотреть"||watchlist.isEmpty()))item{Text("Пока пусто. Добавь видео или выбери фильм из каталога.",color=Ink.copy(alpha=.72f));Button(onClick={pick.launch(arrayOf("video/*"))}){Text("Выбрать видео")}}
 items(filtered,key={it.id}){f->Card(onClick={selectedFilm=f},colors=CardDefaults.cardColors(containerColor=Panel)){Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=Alignment.CenterVertically){Art(f.entry(),Modifier.width(55.dp).height(78.dp).clip(RoundedCornerShape(8.dp)));Column(Modifier.weight(1f).padding(horizontal=12.dp)){Text(f.title,fontWeight=FontWeight.SemiBold);Text(f.note,fontSize=12.sp,color=Ink.copy(alpha=.72f));if(f.duration>0)LinearProgressIndicator(progress={ (f.position.toFloat()/f.duration.toFloat()).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth())};if(f.favorite)Icon(Icons.Default.Favorite,null,tint=MaterialTheme.colorScheme.primary)}}}
 }
 tab==3->LazyColumn(Modifier.fillMaxSize(),state=catalogState,contentPadding=PaddingValues(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
 if(collection19.isNotBlank()){
    item{Row(verticalAlignment=Alignment.CenterVertically){
        IconButton(onClick={collection19=""}){Icon(Icons.Default.ArrowBack,"Каталог")}
        Section(collection19)
    }}
 }else{
 item{
    Row(verticalAlignment=Alignment.CenterVertically){
        Section("Каталог",Modifier.weight(1f))
        TextButton(onClick={filterSheet=true}){Text("Фильтры  ☰")}
    }
    ChartLink{hub="CHARTS"}
    Spacer(Modifier.height(14.dp))
    GenreRail18(shelf.genre){g->page=0;shelf=shelf.copy(genre=g)}
    if(shelf.genre=="Аниме")Anime19(Modifier.fillMaxWidth().padding(top=8.dp).height(118.dp))
    TextButton(onClick={filterSheet=true}){
       Text(listOf(shelf.kind,shelf.sort,if(shelf.from.isBlank()&&shelf.to.isBlank())"" else shelf.from+"–"+shelf.to,if(shelf.playable)"С видео" else "",if(shelf.unwatched)"Новые для вас" else "").filter{it.isNotBlank()}.joinToString(" · "),fontSize=12.sp)
    }
    Button(onClick={
        val picks=store.recommend(filteredCatalog)
        deck.choose(picks)?.let{view(it)}?:run{notice="Под условия «Мой вкус» здесь ничего не подошло. Выбери фильм вручную или измени настройки."}
    },enabled=filteredCatalog.isNotEmpty(),modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){
        Dice(Color.Black,Modifier.size(18.dp));Text("   Случайный фильм",fontWeight=FontWeight.Bold)
    }
 }
 if(shelf==ShelfFilter()){
    item{Picks19("Для тебя",orbit19.reason,orbit19.feed,{collection19="Для тебя";scope.launch{catalogState.scrollToItem(0)}}){view(it)}}
    item{Picks19("Попробуй новое","",orbit19.discover,{collection19="Попробуй новое";scope.launch{catalogState.scrollToItem(0)}}){view(it)}}
 }
 item{
    Text("В подборке "+filteredCatalog.size+"   ·   "+if(shelf.playable)"Ссылки проверяются при открытии" else "По загруженным данным",fontSize=12.sp,color=Muted)
    if(fetching)LinearProgressIndicator(Modifier.fillMaxWidth().padding(top=8.dp))
    if(fetchError)TextButton(onClick={pageRetry++}){Text("Часть каталога недоступна · Повторить")}
    if(!fetching&&filteredCatalog.isEmpty())TextButton(onClick={page=0;shelf=ShelfFilter()}){Text("Сбросить фильтры")}
 }
 }
 items(rows23,contentType={"posters23"}){trio->
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(11.dp)){
      for(e in trio)Column(Modifier.weight(1f).press23{view(e)}.padding(bottom=6.dp)){
         Box{
            Art(e,Modifier.fillMaxWidth().aspectRatio(.70f).clip(RoundedCornerShape(16.dp)))
            Score19(e,Modifier.align(Alignment.TopStart))
            if(e.streams.isNotEmpty())Icon(Icons.Default.PlayArrow,"Есть видеоссылка",Modifier.align(Alignment.BottomStart).padding(6.dp).clip(CircleShape).background(Color.Black.copy(.76f)).padding(4.dp).size(16.dp))
         }
         Text(e.title,Modifier.padding(top=6.dp),maxLines=2,fontWeight=FontWeight.SemiBold,fontSize=13.sp,lineHeight=16.sp,overflow=TextOverflow.Ellipsis)
         Text(e.year,color=Muted,fontSize=11.sp)
      }
      repeat(win.posters-trio.size){Spacer(Modifier.weight(1f))}
   }
 }
 if(collection19.isBlank()&&(more||fetchError))item{OutlinedButton(onClick={if(fetchError)pageRetry++ else page++},enabled=!fetching,modifier=Modifier.fillMaxWidth()){Text(if(fetching)"Загружаем…" else if(fetchError)"Повторить" else "Загрузить ещё")}}
 }
 else->LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
 item{Row(verticalAlignment=Alignment.CenterVertically){IconButton(onClick={tab=2}){Icon(Icons.Default.ArrowBack,"Моё")};Section("Настройки")};Text("VESPER   /   0.23.0   CONTINUUM",color=MaterialTheme.colorScheme.primary)}
 item{ResetGuide18()}
 item{TrinityPanel(false)}
 item{TunnelPanel()}
 item{
    UmbraSettings(store)
    Section("ECLIPSE")
    val enabled=remember(revision){store.bool("player",true)}
    LineChoice("Управление VESPER",enabled){store.set("player",it)}
    Note("На совместимых страницах используем свой полноэкранный интерфейс. Если он не загрузится, откроется плеер сайта. Прямые видео воспроизводит Media3.")
 }
 item{
    Section("Оформление")
    Options{for(t in listOf("Obsidian","Eclipse","Abyss","Blood Moon","Supernova","Oblivion"))Pill(t,optics.theme==t){onOptics(optics.copy(theme=t))}}
 }
 item{Section("OLED");Text("Чёрный фон. Цвет логотипа и кнопок подстраивается под обложку фильма.",color=Muted)
 Row(verticalAlignment=Alignment.CenterVertically){Text("Неоновое свечение",Modifier.weight(1f));Switch(checked=optics.effects,onCheckedChange={onOptics(optics.copy(mode=if(it)"Balanced" else "Performance"))})}}
 item{LineChoice("Проверять плееры на главной",store.bool("preflight",true)){store.set("preflight",it)}
 Note("Включённые сайты NEXUS получают название рекомендации для поиска. Само видео запускается по нажатию.")}
 item{LineChoice("Скрывать просмотренное в «Наугад»",store.bool("fresh12")){store.set("fresh12",it)}}
 item{SettingRow("NEXUS","Проверить источники и выбрать озвучку"){panel=true}}
 item{SettingRow("Сеть",NetworkStatus.describe(context)){tab=3}}
 item{SettingRow("Очистить кэш каталога","История и избранное останутся"){CatalogVault.clearCache(context);notice="Кэш метаданных очищен"}}
 item{SettingRow("Локальная медиатека","История · ссылки · локальные файлы"){tab=2}}
 item{SettingRow("Личные источники","Дополнительно · для собственного сервера"){addDialog=true}}
 item{SettingRow("TMDB",if(token.isNotBlank())"Управление сохранённым токеном" else "Дополнительные метаданные · по желанию"){tokenDialog=true}}
 items(sources,key={it.url}){s->Row(Modifier.fillMaxWidth().padding(vertical=9.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f).clickable{if(s.kind=="website")goSite(s.url)else{tab=1;query=""}}){Text(s.name,fontWeight=FontWeight.SemiBold);Text(s.kind+" · "+(Uri.parse(s.url).host?:"HTTPS"),color=Muted,fontSize=12.sp)};TextButton(onClick={NexusStore.remove(context,s);sourceRefresh++}){Text("Убрать")}};HorizontalDivider(color=Line)}
 item{Section("OBSIDIAN");Text(if(Obsidian.nativeAvailable)"Rust JNI · подключён" else "Android fallback",color=MaterialTheme.colorScheme.primary);Text("Без собственного сервера и телеметрии VESPER. Поисковые запросы передаются внешним каталогам, включая Cinemeta, Мосфильм, Internet Archive и включённые сайты NEXUS. При просмотре веб-плееров действуют условия сторонних площадок. При выборе фильма проверяются сайты студий и доступность видео. Описание может загружаться из русской Википедии (CC BY-SA). Видео Commons — на страницах соответствующих файлов. TMDB: This product uses the TMDB API but is not endorsed or certified by TMDB. TVmaze: CC BY-SA. Wikidata: CC0.",color=Ink.copy(alpha=.72f),fontSize=12.sp)}
 }
 }
 }
 }
 } } }
 actions?.let{entry->FilmActions(entry,store){actions=null}}
 editPick?.let{preset->MaterialTheme(colorScheme=MaterialTheme.colorScheme.copy(primary=preset.mood?.tint?:lavender)){
    RuleEditor(preset,presets,allowed,watchedIds,{editPick=null}){name,rule->
        store.edit(name,rule);editPick=null
        if(rule!=null)reroll(EveningPick(name,rule,preset.mood))
        else if(presetName==name){presetName=Mood.OBLIVION.title;mood=Mood.OBLIVION}
    }
 }}
 if(lounge15)Lounge15(suggestions191,sessions,{lounge15=false;yesterday19=false},yesterday19){view(it)}
 if(blind14)Blind14(pool,{blind14=false}){blind14=false;view(it,badge,true)}
 if(panel)MaterialTheme(colorScheme=MaterialTheme.colorScheme.copy(primary=if(selected==null)Color(0xFFDABFFF)else accent)){
    val movie=selected
    NexusPanel((movie?:lastProbe).let{it.title+" · "+it.year},options,
        if(movie==null)lastResults else checks,if(movie==null)testing else webBusy,
        {options=it;it.save(context)},{WebCatalog.clear();if(movie==null)diagnostics++ else retry++},
        if(movie==null)null else {option->startWeb(movie,option)},{panel=false},passed,
        {url->if(movie!=null&&!resolving){panel=false;play(movie.copy(streams=listOf(url)))}},movie)
 }
 if(filterSheet)FilterSheet(shelf,{shelf=it;page=0;filterSheet=false;scope.launch{catalogState.scrollToItem(0)}},{filterSheet=false})
 if(sourceDialog)NexusSheet(onDismiss={sourceDialog=false},onAdd={s->NexusStore.add(context,s);sourceRefresh++;sourceDialog=false;tab=3})
 if(notice.isNotBlank())AlertDialog(onDismissRequest={notice=""},title={Text("VESPER")},text={Text(notice)},confirmButton={TextButton(onClick={notice=""}){Text("OK")}})
 if(addDialog)AlertDialog(onDismissRequest={addDialog=false},title={Text("Добавить")},text={Column{TextButton(onClick={addDialog=false;pick.launch(arrayOf("video/*"))}){Text("Файл с телефона")};TextButton(onClick={addDialog=false;linkDialog=true}){Text("Прямая HTTPS-ссылка")};TextButton(onClick={addDialog=false;launchSource()}){Text("Онлайн-каталог")}}},confirmButton={TextButton(onClick={addDialog=false}){Text("Закрыть")}})
 if(linkDialog){var name by remember{mutableStateOf("")};var url by remember{mutableStateOf("")};AlertDialog(onDismissRequest={linkDialog=false},title={Text("Прямое видео")},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){OutlinedTextField(name,{name=it},label={Text("Название")});OutlinedTextField(url,{url=it},label={Text("HTTPS URL")},singleLine=true)}},confirmButton={TextButton(onClick={if(Obsidian.classify(url.trim())==1){library.upsert(Film(title=name.ifBlank{"Видео"},url=url.trim(),note="HTTPS"));localRefresh++;tab=2;linkDialog=false}},enabled=Obsidian.classify(url.trim())==1){Text("Добавить")}},dismissButton={TextButton(onClick={linkDialog=false}){Text("Отмена")}})}
 if(tokenDialog){var value by remember{mutableStateOf(token)};AlertDialog(onDismissRequest={tokenDialog=false},title={Text("TMDB API")},text={Column{Text("Вставь API Read Access Token (Bearer), не пароль. Хранится локально. Пустое значение отключает интеграцию.");OutlinedTextField(value,{value=it},singleLine=true,visualTransformation=PasswordVisualTransformation(),label={Text("Read Access Token")})}},confirmButton={TextButton(onClick={CinemaCatalog.setToken(context,value);token=value.trim();tokenDialog=false}){Text("Сохранить")}},dismissButton={TextButton(onClick={tokenDialog=false}){Text("Отмена")}})}
}
@Composable private fun Section(t:String,modifier:Modifier=Modifier){Text(t,modifier=modifier.padding(bottom=6.dp),fontSize=22.sp,fontWeight=FontWeight.SemiBold,color=Ink)}
@Composable internal fun Art(e:CinemaEntry,modifier:Modifier=Modifier,wide:Boolean=false){
 val urls=remember(e,wide){
    (if(wide)listOf(e.backdrop,e.poster) else listOf(e.poster,e.backdrop)).distinct().filter{it.startsWith("https://")}
 }
 var index by remember(urls){mutableIntStateOf(0)}
 val tint=hues15[e.id.hashCode().and(3)]
 Box(modifier.background(Brush.linearGradient(listOf(lerp(Panel,tint,.24f),Panel))),contentAlignment=Alignment.Center){
    if(!wide)Text(e.title.ifBlank{e.original}.take(60),fontSize=14.sp,lineHeight=17.sp,color=Ink,
        fontWeight=FontWeight.SemiBold,textAlign=androidx.compose.ui.text.style.TextAlign.Center,modifier=Modifier.padding(10.dp),maxLines=4,overflow=TextOverflow.Ellipsis)
    urls.getOrNull(index)?.let{url->
        val ctx=LocalContext.current
        val model=remember(url,wide,ctx){if(wide)url else poster23(ctx,url)}
        AsyncImage(model=model,contentDescription=e.title,contentScale=ContentScale.Crop,
            modifier=Modifier.fillMaxSize(),onError={if(urls.getOrNull(index)==url)index++})
    }
 }
}
@Composable private fun FilmHeader(entry:CinemaEntry,onColor:(Color)->Unit){
    val context=LocalContext.current
    val glow=LocalOptics.current.effects
    val accent=MaterialTheme.colorScheme.primary
    val urls=listOf(entry.poster,entry.backdrop).distinct().filter{it.startsWith("https://")}
    var index by remember(entry.id,urls){mutableIntStateOf(0)}
    val url=urls.getOrNull(index)
    val request=remember(url,context){coil.request.ImageRequest.Builder(context).data(url)
        .allowHardware(false).size(900,1250).build()}
    val painter=rememberAsyncImagePainter(request)
    val state=painter.state
    LaunchedEffect(state,glow,url){
        if(state is AsyncImagePainter.State.Error&&url!=null){index++;return@LaunchedEffect}
        val bitmap=((state as? AsyncImagePainter.State.Success)?.result?.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
        if(bitmap==null||!glow){onColor(Ink);return@LaunchedEffect}
        val sample=IntArray(576){i->bitmap.getPixel((2*(i%24)+1)*bitmap.width/48,(2*(i/24)+1)*bitmap.height/48)}
        onColor(Color(posterAccent(sample)))
    }
    Column(Modifier.fillMaxWidth().animateContentSize()){
        if(state is AsyncImagePainter.State.Success && url!=null){
            Box(Modifier.fillMaxWidth().height(if(url==entry.poster&&url!=entry.backdrop)341.dp else 210.dp)
                .drawBehind{
                    if(glow)drawRect(Brush.radialGradient(listOf(accent.copy(alpha=.64f),accent.copy(alpha=.14f),Color.Transparent),radius=size.minDimension*.65f))
                },contentAlignment=Alignment.Center){
                if(glow&&entry.backdrop.startsWith("https://")&&entry.backdrop!=url){
                    AsyncImage(entry.backdrop,null,Modifier.matchParentSize().graphicsLayer{alpha=.32f},contentScale=ContentScale.Crop)
                    Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to Night,.35f to Color.Transparent,.67f to Color.Transparent,1f to Night))
                        .background(Brush.horizontalGradient(0f to Night,.33f to Color.Transparent,.67f to Color.Transparent,1f to Night)))
                }
                Image(painter,entry.title,modifier=Modifier.fillMaxHeight(.90f).aspectRatio(if(url==entry.poster&&url!=entry.backdrop) .68f else 1.7f)
                    .clip(RoundedCornerShape(18.dp)).border(1.dp,accent.copy(alpha=.46f),RoundedCornerShape(18.dp)).reiPoster(entry.id,(state.result.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap),contentScale=ContentScale.Crop)
            }
        }
        if(entry.genre.isNotBlank())Text(entry.genre.take(70).uppercase(),fontSize=11.sp,letterSpacing=1.sp,color=accent)
        Text(entry.title,fontSize=34.sp,lineHeight=38.sp,fontWeight=FontWeight.Bold,color=Ink)
        if(entry.original.isNotBlank()&&!entry.original.equals(entry.title,true))Text(entry.original,color=Muted)
        Text(listOf(entry.year,entry.kind,entry.runtime,entry.rating.takeIf{it.isNotBlank()}?.let{"★ "+it}.orEmpty())
            .filter{it.isNotBlank()}.joinToString("   ·   "),color=accent,fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(top=8.dp))
    }
}

@Composable private fun PosterTile(e:CinemaEntry,onClick:()->Unit){Column(Modifier.width(132.dp).press23(onClick)){Art(e,Modifier.fillMaxWidth().height(185.dp).clip(RoundedCornerShape(16.dp)));Spacer(Modifier.height(7.dp));Text(e.title,maxLines=2,overflow=TextOverflow.Ellipsis,fontSize=14.sp,fontWeight=FontWeight.Medium);Text(listOf(e.year,if(e.streams.isNotEmpty())"Видеоссылка" else e.kind).filter{it.isNotBlank()}.joinToString(" · "),fontSize=11.sp,color=Ink.copy(alpha=.72f))}}
@Composable private fun FilmTile(f:Film,onClick:()->Unit){Card(onClick=onClick,modifier=Modifier.width(if(window16().tablet)(window16().space/3-7).coerceIn(212,348).dp else 180.dp),colors=CardDefaults.cardColors(containerColor=Panel)){Column(Modifier.padding(9.dp)){Art(f.entry(),Modifier.fillMaxWidth().aspectRatio(1.78f).clip(RoundedCornerShape(10.dp)),true);Spacer(Modifier.height(6.dp));Text(f.title,maxLines=2);if(f.duration>0)LinearProgressIndicator(progress={(f.position.toFloat()/f.duration.toFloat()).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth());Text("С "+displayTime(f.position),fontSize=12.sp,color=Ink.copy(alpha=.72f))}}}
@Composable private fun ResultTile(e:CinemaEntry,onClick:()->Unit){
 Row(Modifier.fillMaxWidth().clickable(onClick=onClick).padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
 Art(e,Modifier.width(78.dp).height(110.dp).clip(RoundedCornerShape(12.dp)))
 Column(Modifier.weight(1f).padding(start=15.dp)){Text(e.title,fontSize=17.sp,fontWeight=FontWeight.SemiBold,maxLines=2);Text(listOf(e.year,e.kind,e.rating).filter{it.isNotBlank()}.joinToString(" · "),fontSize=12.sp,color=Muted);Spacer(Modifier.height(7.dp));Text(if(e.streams.isNotEmpty())"▶  Есть видеоссылка" else e.source,fontSize=12.sp,color=MaterialTheme.colorScheme.primary,maxLines=2)}
 Text("›",color=Muted,fontSize=22.sp)
 };HorizontalDivider(color=Line.copy(alpha=.6f))
}
@Composable internal fun SettingRow(t:String,s:String,onClick:()->Unit){
 Row(Modifier.fillMaxWidth().clickable(onClick=onClick).padding(vertical=15.dp,horizontal=4.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(t,fontWeight=FontWeight.SemiBold,fontSize=16.sp);Spacer(Modifier.height(3.dp));Text(s,fontSize=12.sp,color=Muted)};Text("›",fontSize=25.sp,color=MaterialTheme.colorScheme.primary)}
 HorizontalDivider(color=Line.copy(alpha=.6f))
}

@Composable private fun Rail(title:String,entries:List<CinemaEntry>,select:(CinemaEntry)->Unit){
    Section(title,Modifier.padding(horizontal=20.dp))
    val rowState=rememberLazyListState()
    Warm23(rowState,entries)
    LazyRow(state=rowState,contentPadding=PaddingValues(horizontal=20.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)){
        items(entries){e->PosterTile(e){select(e)}}
    }
}

internal fun streamName(url:String):String{
    val file=Uri.parse(url).lastPathSegment.orEmpty()
    val height=Regex("-(\\d{3,4})[.]mp4").find(file)?.groupValues?.get(1)
    return when{
        file.endsWith(".m3u8",true)->"HLS · Авто"
        file.endsWith(".mpd",true)->"DASH · Авто"
        file.endsWith(".webm")||file.endsWith(".mov")->listOf(if(file.endsWith(".webm"))"WebM" else "MOV",Regex("[.](\\d{3,4}p)[.]").find(file)?.groupValues?.get(1)?:"Оригинал").joinToString(" · ")
        height!=null->"MP4 · "+height+"p"
        file.endsWith(".mp4",true)->"MP4"
        else->"Видео"
    }
}

@Composable private fun WideRail(title:String,entries:List<CinemaEntry>,select:(CinemaEntry)->Unit){
    Section(title,Modifier.padding(horizontal=20.dp))
    val rowState=rememberLazyListState()
    Warm23(rowState,entries)
    LazyRow(state=rowState,contentPadding=PaddingValues(horizontal=20.dp),horizontalArrangement=Arrangement.spacedBy(14.dp)){
        items(entries,key={it.id}){e->
            Column(Modifier.width(228.dp).clickable{select(e)}){
                Box(Modifier.fillMaxWidth().aspectRatio(1.78f).clip(RoundedCornerShape(18.dp))){
                    Art(e,Modifier.fillMaxSize(),true)
                    Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent,Night.copy(alpha=.6f)))))
                    Icon(Icons.Default.PlayArrow,null,Modifier.align(Alignment.BottomStart).padding(10.dp).size(27.dp))
                    Text(e.runtime,Modifier.align(Alignment.BottomEnd).padding(12.dp),fontWeight=FontWeight.SemiBold,fontSize=12.sp)
                }
                Spacer(Modifier.height(7.dp))
                Text(e.title,maxLines=1,overflow=TextOverflow.Ellipsis,fontWeight=FontWeight.SemiBold)
                Text(e.year+"  ·  "+e.source,color=Muted,fontSize=12.sp)
            }
        }
    }
}
