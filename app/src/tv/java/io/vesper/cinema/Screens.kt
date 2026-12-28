package io.vesper.cinema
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

@Composable internal fun Detail13(start:CinemaEntry,watch:Boolean,mode:String,films:List<Film>,saved:List<CinemaEntry>,store:EclipsePrefs,consume:()->Unit,save:(CinemaEntry)->Unit,back:()->Unit){
    val c=LocalContext.current
    val accent=Prism.current.toArgb()
    val net=networkEpoch()
    val movie=remember(start){Atlas.localized(start)}
    val last=films.firstOrNull{sameWork(it.entry(),movie)}
    var search by remember{mutableIntStateOf(0)}
    var checks by remember{mutableStateOf(listOf<CheckResult>())}
    var working by remember{mutableStateOf(true)}
    var selected by remember{mutableStateOf("")}
    var story by remember{mutableStateOf(movie.overview)}
    val opts=remember{NexusPrefs.read(c)}
    var diagnostics by remember{mutableStateOf(false)}
    val ranked=remember(checks,opts,net,last){Routes20.web(c,orderWeb(checks.mapNotNull{it.option},opts.voice,opts.preferred.ifBlank{opts.enabled.firstOrNull{it.pageAllowed(last?.url.orEmpty())}?.key.orEmpty()}),opts.preferred)}
    val choice=ranked.firstOrNull{it.hit.provider.key==selected}?:ranked.firstOrNull()
    val focus=remember{FocusRequester()}
    var direct by remember(movie){mutableStateOf(emptyList<String>())}
    var frames by remember(movie){mutableStateOf(movie.places.filter{officialEmbed(it.embed)})}
    var extraBusy by remember(movie){mutableStateOf(true)}
    fun studio(d:Destination){
        consume()
        c.startActivity(Intent(c,StudioPlayerActivity::class.java).putExtra("title",movie.title)
            .putExtra("service",d.name).putExtra("external",d.url).putExtra("embed",d.embed))
    }
    LaunchedEffect(movie,net,search){
        extraBusy=true
        direct=emptyList()
        frames=movie.places.filter{officialEmbed(it.embed)}
        if(movie.kind!="Сериал"||movie.streams.isNotEmpty())coroutineScope{
            launch{
                val common=Commons.movies.firstOrNull{sameWork(it,movie)}
                val base=Direct20.forMovie(if(common==null)movie else movie.enrich(common))
                val found=if(base.streams.isNotEmpty())base else withContext(Dispatchers.IO){runCatching{PublicCinema.archive(movie)}.getOrNull()}
                if(found!=null)CinemaCatalog.orderedStreams(c,found){url->direct=(direct+url).distinct()}
            }
            if(movie.id.startsWith("mos-"))launch{
                val result=withContext(Dispatchers.IO){runCatching{PublicCinema.studio(movie)}.getOrNull()}
                frames=(frames+result?.places.orEmpty()).filter{officialEmbed(it.embed)}.distinctBy{it.embed}
            }
        }
        extraBusy=false
    }
    fun play(native:Boolean=direct.isNotEmpty(),chosen:String?=null,web:WebOption?=choice,part:Part22?=null){
        consume()
        val link=if(native)null else web?.hit?.page
        if(link!=null){
            val f=(last?:Film(title=movie.title,url=link)).copy(url=link,title=movie.title,original=movie.original,year=movie.year,kind=movie.kind,
                poster=movie.poster,backdrop=movie.backdrop,catalogId=movie.id,alternatives=ranked.map{it.hit.page}.filter{it!=link})
            c.startActivity(Intent(c,WebTheaterActivity::class.java).putStringArrayListExtra("pages",ArrayList(listOf(link)+f.alternatives))
                .putExtra("title",movie.title).putExtra("mood",mode).putExtra("accent",accent).putExtra("film",f.pick22(c,part).json().toString()))
        }else if(direct.isNotEmpty()){
            val links=Direct20.choices(chosen?:direct.first(),direct)
            val f=(last?.takeIf{it.url in direct}?:Film(title=movie.title,url=direct.first(),year=movie.year,kind=movie.kind,catalogId=movie.id,poster=movie.poster)).copy(url=links.first(),alternatives=links.drop(1),position=last?.position?:0L)
            Library(c).upsert(f)
            c.startActivity(Intent(c,PlayerActivity::class.java).putExtra("id",f.id).putExtra("resume",f.position).putExtra("mood",mode).putExtra("accent",accent))
        }else if(frames.isNotEmpty())studio(frames.first()) else search++
    }
    LaunchedEffect(focus){focus.acquire13()}
    LaunchedEffect(Unit){
        if(story.length<50||!story.russian())withContext(Dispatchers.IO){runCatching{Atlas.wiki(movie)}.getOrNull()}?.let{story=it.overview}
    }
    LaunchedEffect(search,net){
        working=true;checks=emptyList()
        withTimeoutOrNull(15500L){WebCatalog.inspect(movie,opts.enabled,search>0,Routes20.network(c),opts.preferred){checks=checks+it}}
        for(p in opts.enabled)if(checks.none{it.provider==p})checks=checks+CheckResult(p,"Таймаут подключения")
        working=false
    }
    LaunchedEffect(watch,working,choice?.hit?.page,frames,direct,extraBusy){
        if(watch){
            if((working||extraBusy)&&choice==null&&direct.isEmpty()&&frames.isEmpty())return@LaunchedEffect
            if(working)delay(1400)
            if(choice!=null||direct.isNotEmpty()||frames.isNotEmpty())play() else consume()
        }
    }
    Box(Modifier.fillMaxSize()){
        Background13(movie)
        Column(Modifier.fillMaxHeight().fillMaxWidth(.77f).background(Brush.horizontalGradient(listOf(Color.Black.copy(.76f),Color.Transparent)))
            .verticalScroll(rememberScrollState()).padding(34.dp,24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Venus15(Prism.current,Modifier.width(128.dp))
            Text(movie.title,fontSize=38.sp,fontWeight=FontWeight.Black,lineHeight=41.sp,maxLines=2)
            Text(listOf(movie.original,movie.year,movie.kind,movie.runtime,if(movie.rating!="")"★ "+movie.rating else "").filter{it!=""}.joinToString("   ·   "),color=Prism.current)
            if(story!="")Text(story,Modifier.fillMaxWidth(.86f),fontSize=17.sp,lineHeight=21.sp,maxLines=3,overflow=TextOverflow.Ellipsis)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                val title=when{choice==null&&direct.isEmpty()&&frames.isEmpty()&&(working||extraBusy)->if(watch)"Отменить запуск" else "Ищем видео…"
                    choice==null&&direct.isEmpty()&&frames.isEmpty()->"Повторить"
                    last!=null&&resumeEligible(last.position,last.duration)->"С "+displayTime(last.position)
                    else->"Смотреть"}
                Chip13(title,Modifier.focusRequester(focus),true,Icons.Default.PlayArrow){if(choice==null&&direct.isEmpty()&&frames.isEmpty()&&(working||extraBusy))consume() else play()}
                Chip13(if(saved.any{sameWork(it,movie)})"Убрать из моих" else "Хочу посмотреть"){save(movie)}
                Chip13("Назад",act=back)
            }
            if(last!=null&&resumeEligible(last.position,last.duration))Memory15(last){pos->
                consume()
                if(!replay15(c,last,pos,accent,opts.enabled))android.widget.Toast.makeText(c,"Источник выключен",0).show()
            }
            if(movie.kind=="Сериал")SeriesCard22(movie,last){part->
                val web=choice?.takeIf{it.hit.provider.eclipse}?:ranked.firstOrNull{it.hit.provider.eclipse}
                if(web!=null)play(false,web=web,part=part)
                else android.widget.Toast.makeText(c,if(working)"Идёт проверка источников" else "Для выбора серий нужен совместимый источник",0).show()
            }
            ServicesPanel18(movie)
            if(frames.isNotEmpty()||direct.isNotEmpty())LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                items(direct.size){idx->
                    val url=direct[idx]
                    val ed=Direct20.info(url)
                    Chip13(if(ed==null)streamName(url) else ed.label+" · "+ed.summary){play(true,url)}
                }
                items(frames.size){i->Chip13(frames[i].name){studio(frames[i])}}
            }
            if(!working&&choice==null&&direct.isEmpty()&&frames.isEmpty()&&checks.any{connectionIssue(it.status)})
                Text("Если фильм открывается на телефоне, включи LINK и выбери «Через телефон».",color=Prism.current,fontSize=14.sp)
            Text(if(direct.isNotEmpty()||frames.isNotEmpty())"Видеоссылок · "+direct.size+"    Веб-плееров · "+(ranked.size+frames.size) else if(working)"Проверяем источники   ·   "+checks.size+" / "+opts.enabled.size else if(opts.enabled.isEmpty())"Источники выключены в настройках" else "NEXUS · "+ranked.size+" из "+opts.enabled.size+"   /   "+(if(vpn18(c))"VPN активен" else "Без VPN"),color=soft13,fontSize=14.sp)
            LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                items(ranked.size){i->val p=ranked[i].hit.provider;Chip13((if(choice?.hit?.provider==p)"✓  " else "")+p.label){selected=p.key;consume();if(direct.isNotEmpty())play(false,web=ranked[i])}}
            }
            Text("Пульт   ·   OK пауза    ← → 10 секунд    ↑ меню    ↓ панель",fontSize=13.sp,color=soft13)
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Chip13(if(diagnostics)"Скрыть проверку" else "PULSE   /   Диагностика"){diagnostics=!diagnostics}
                if(!working)Chip13("Обновить"){search++}
            }
            if(diagnostics){
                Text(NetworkStatus.describe(c),color=Prism.current)
                checks.forEach{r->Text(r.provider.label+"     "+(if(r.option?.hit?.page?.let{Routes20.played(Routes20.network(c),it)}==true)"Видео запускалось" else r.status)+" · "+r.elapsed+" мс",fontSize=15.sp)}
            }
            val less=store.loadList("less").any{sameWork(it,movie)}
            val more=store.loadList("more").any{sameWork(it,movie)}
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Chip13(if(more)"✓ Больше такого" else "Больше такого",white=more){if(less)store.toggleList("less",movie);store.toggleList("more",movie)}
                Chip13(if(less)"Вернуть похожие" else "Меньше такого"){if(more)store.toggleList("more",movie);store.toggleList("less",movie)}
                Chip13(if(store.allows(movie))"Скрыть фильм" else "Вернуть фильм"){store.block(movie.stamp,movie.title)}
            }
        }
    }
}

@Composable internal fun Browse13(title:String,all:List<CinemaEntry>,book:ChartBook,q:String,edit:(String)->Unit,open:(CinemaEntry)->Unit){
    val ctx=LocalContext.current
    val preferences191=remember{EclipsePrefs(ctx)}
    val search=title=="Поиск"
    val ratings=title=="Рейтинги"
    var chart by remember{mutableStateOf(Chart.IMDB)}
    var year by remember{mutableIntStateOf(0)}
    var genre by remember{mutableStateOf("")}
    var more by remember{mutableStateOf(emptyList<CinemaEntry>())}
    var loading by remember{mutableStateOf(false)}
    val focus=remember{FocusRequester()}
    LaunchedEffect(Unit){focus.acquire13()}
    LaunchedEffect(q){
        if(!search)return@LaunchedEffect
        more=emptyList();loading=false
        if(q.trim().length<2)return@LaunchedEffect
        loading=true;delay(580)
        try{more=CinemaCatalog.search(ctx,q).entries}finally{loading=false}
    }
    var target by remember{mutableStateOf<CinemaEntry?>(null)}
    var preview by remember{mutableStateOf<CinemaEntry?>(null)}
    LaunchedEffect(target){
        if(target!=null)delay(650)
        preview=target
    }
    var season18 by remember{mutableStateOf(emptyList<CinemaEntry>())}
    LaunchedEffect(genre){
        if(!ratings&&genre=="Аниме"&&season18.isEmpty())season18=withContext(Dispatchers.IO){runCatching{Anima18.fetch(0)}.getOrDefault(emptyList())}
    }
    val rows=remember(q,more,all,year,genre,chart,season18){
        val entries=if(ratings)book.lists[chart].orEmpty().map{Charts.bilingual(it.movie)} else if(genre=="Аниме")mergeCatalog(all+season18) else all
        val list=if(search&&q.isNotBlank())mergeCatalog(entries.filter{RebornIndex.rank(it,q)>=60||it.year==q||it.people.contains(q,true)}.sortedByDescending{RebornIndex.rank(it,q)}+more)else entries
        list.filter{(year==0||year==it.year.toIntOrNull()||year<0&&(it.year.toIntOrNull()?:0) in -year..(-year+9))&&(genre==""||genre in it.tags)}
    }
    Column(Modifier.fillMaxSize().padding(20.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
        if(search)OutlinedTextField(q,edit,Modifier.fillMaxWidth().focusRequester(focus),singleLine=true,shape=CircleShape,label={Text("Название фильма или год")})
        else Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
            Title13(title)
            if(ratings)Chart.entries.forEachIndexed{i,v->Chip13(v.label,if(i==0)Modifier.focusRequester(focus)else Modifier,v==chart){chart=v}}
            Chip13("Наугад",if(!ratings)Modifier.focusRequester(focus)else Modifier){preferences191.recommend(rows).randomOrNull()?.let(open)?:android.widget.Toast.makeText(ctx,"Нет совпадений по настройкам «Мой вкус»",android.widget.Toast.LENGTH_SHORT).show()}
        }
        GenreRail18(genre){genre=it}
        LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){
            val years=listOf(0,-2020,-2010,-2000,-1990,-1980)+(yearNow downTo 1920)
            items(years.size){i->val y=years[i];Chip13(when{y==0->"Все годы";y<0->(-y).toString()+"-е";else->y.toString()},white=year==y){year=y}}
        }
        val selected=preview
        val prism=prismColor(selected,remember{EclipsePrefs(ctx)}.bool("prism",true))
        CompositionLocalProvider(Prism provides prism){
        Box(Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(14.dp)).background(ink13),contentAlignment=Alignment.CenterStart){
            if(selected==null&&genre=="Аниме")Anime19(Modifier.fillMaxSize()) else if(selected!=null){
                Background13(selected)
                Column(Modifier.fillMaxWidth(.77f).padding(horizontal=16.dp)){
                    Text(selected.title,maxLines=1,fontSize=19.sp,fontWeight=FontWeight.Bold,overflow=TextOverflow.Ellipsis)
                    Text(listOf(selected.year,selected.genre,selected.runtime,if(selected.rating!="")"★ "+selected.rating else "").filter{it.isNotBlank()}.joinToString("   ·   "),color=prism,maxLines=1,fontSize=14.sp)
                }
            }else Text((if(ratings)chart.credit+"   ·   " else "")+rows.size+"   "+(if(loading)"Ищем…" else "в подборке"),Modifier.padding(start=16.dp),color=soft13,fontSize=15.sp)
        }
        key(q,year,genre,chart){LazyVerticalGrid(GridCells.Fixed(5),horizontalArrangement=Arrangement.spacedBy(9.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            items(rows.size){i->
                val e=rows[i]
                MovieTile(e,Modifier.onFocusChanged{if(it.isFocused)target=e else if(target==e)target=null}){open(e)}
            }
        }
        }}
    }
}

@Composable internal fun Connect13(){
    val c=LocalContext.current
    val scope=rememberCoroutineScope()
    var guest by remember{mutableStateOf(false)}
    val first=remember{FocusRequester()}
    LaunchedEffect(Link.address){first.acquire13()}
    Row(Modifier.fillMaxSize().padding(38.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(26.dp)){
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
            Title13(if(guest)"PARTY   /   Голосование" else "LINK   /   Личный пульт")
            Text(if(guest)"Покажи код гостям. Открой DUEL и выбирайте вместе. Один голос с каждого адреса." else "На телефоне открой VESPER → значок ТВ → Сканировать QR-код. Подключись к той же домашней сети.",lineHeight=22.sp)
            Text("Личный QR открывает пульт. RELAY запускается на телефоне. Веб-пульт использует HTTP без шифрования. Только доверенная сеть, до 6 часов.",fontSize=14.sp,color=soft13)
            if(Link.address==""){
                Chip13("Включить LINK",Modifier.focusRequester(first)){scope.launch{withContext(Dispatchers.IO){Link.open(c)}}}
                Text(Link.issue)
            }else{
                Chip13(if(guest)"Личный QR" else "QR для гостей",Modifier.focusRequester(first)){guest=!guest}
                Chip13("Отключить всех"){Link.close()}
                Text(Link.address,color=Prism.current)
                if(!guest)CodeTV18()
            }
        }
        if(Link.address!="")QR13(guest,260)
    }
}
@Composable internal fun Duel13(rows:List<CinemaEntry>,store:EclipsePrefs,select:(CinemaEntry)->Unit){
    val list=remember{rows.distinctBy{it.stamp}.filter{it.poster.isNotEmpty()}.sortedByDescending{it.title.russian()}}
    if(list.size<4){Text("Слишком мало фильмов",Modifier.padding(30.dp));return}
    val sizes=listOf(4,8,16,32).filter{it<=list.size}
    var veto by remember{mutableStateOf(true)}
    var game by remember{mutableStateOf(Contest.create(list,if(list.size>=8)8 else 4,"Классика"))}
    val focus=remember{FocusRequester()}
    var votes by remember{mutableStateOf(listOf(0,0))}
    val winner=game.waiting.first()
    DisposableEffect(Unit){onDispose{Link.game.begin(emptyList())}}
    LaunchedEffect(game){
        Link.game.begin(if(game.done)emptyList()else game.waiting.take(2).map{it.title})
        focus.acquire13()
        if(game.done){store.increment("duels");store.saveList("champions",(listOf(winner)+store.loadList("champions")).distinctBy{it.drawKey}.take(20));return@LaunchedEffect}
        while(isActive){votes=Link.game.counts();delay(500)}
    }
    Column(Modifier.fillMaxSize().padding(22.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.SpaceEvenly){
        Title13("DUEL    /    "+game.stage)
        Row(horizontalArrangement=Arrangement.spacedBy(64.dp),verticalAlignment=Alignment.CenterVertically){
            game.waiting.take(2).forEachIndexed{i,e->
                if(i==1)Text("VS",color=Prism.current,fontSize=26.sp,fontWeight=FontWeight.Black)
                Column(horizontalAlignment=Alignment.CenterHorizontally){
                    MovieTile(e,Modifier.width(172.dp).then(if(i==0)Modifier.focusRequester(focus)else Modifier)){
                        if(game.done)select(e)else game=game.vote(i)
                    }
                    if(!game.done)Text("Голосов  ·  "+votes[i],fontWeight=FontWeight.Bold,color=Prism.current)
                }
            }
        }
        if(!game.done)Text(if(Link.address=="")"Нажми OK на победителе. Для голосования гостей сначала включи LINK." else "Гости голосуют с телефона. Подтверди победителя кнопкой OK.",color=soft13)
        else Chip13("О фильме"){select(winner)}
        if(!game.done)Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
            if(game.log.isEmpty())Chip13("Размер   ·   "+game.size){
                game=Contest.create(list.shuffled(),sizes[(sizes.indexOf(game.size)+1)%sizes.size],"Классика")
            }
            Chip13("Решить по голосам"){
                val tally=Link.game.counts()
                game=game.vote(if(tally[0]==tally[1])kotlin.random.Random.nextInt(2)else if(tally[0]>tally[1])0 else 1)
            }
            if(veto&&game.reserve.size>=2)Chip13("Вето на пару"){veto=false;game=game.vote(-1)}
        }
    }
}
@Composable internal fun Options13(store:EclipsePrefs){
    val c=LocalContext.current
    val scope=rememberCoroutineScope()
    val focus=remember{FocusRequester()}
    var report by remember{mutableStateOf("")}
    var prefs by remember{mutableStateOf(NexusPrefs.read(c))}
    LaunchedEffect(Unit){focus.acquire13()}
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(26.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Title13("VESPER TV    /    0.23.0    CONTINUUM")
        Chip13("PULSE   /   Диагностика сети, кодеков и всех источников",Modifier.focusRequester(focus)){scope.launch{report="Проверяем…";report=runCatching{diagnose13(c)}.getOrDefault("Ошибка подключения")}}
        if(report!="")Text(report,color=soft13,fontSize=14.sp)
        ResetGuide18()
        TrinityPanel(true)
        TunnelPanel()
        fun toggle(key:String)=store.set(key,!store.bool(key))
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            Chip13("SAUNA  ·  "+if(store.bool("sauna",true))"Вкл" else "Выкл"){store.set("sauna",!store.bool("sauna",true))}
            Chip13("PRISM  ·  "+if(store.bool("prism",true))"Вкл" else "Выкл"){store.set("prism",!store.bool("prism",true))}
            val lite=store.bool("lite",c.getSystemService(android.app.ActivityManager::class.java).isLowRamDevice)
            Chip13(if(lite)"Лёгкая графика" else "Полная графика"){store.set("lite",!lite)}
            Chip13("AMBIENT  ·  "+if(store.bool("ambient",true))"Вкл" else "Выкл"){store.set("ambient",!store.bool("ambient",true))}
        }
        Text("Эпоха кино")
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
            epochs.take(4).forEachIndexed{i,s->Chip13(s,white=i==store.era){store.epoch(i)}}
        }
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            Chip13(if(store.bool("fresh14"))"Только новые для меня" else "Учитывать просмотренные"){toggle("fresh14")}

        }
        Text("Мой вкус")
        TastePanel191(store,true)
        Chip13("Сбросить предпочтения и скрытые фильмы"){
            store.saveList("more",emptyList());store.saveList("less",emptyList())
            store.excluded().filterKeys{it.contains("|")}.forEach{(key,value)->store.block(key,value)}
        }
        Text("NEXUS 3.0   /   Источники")
        var dialog191 by remember{mutableStateOf(false)}
        var sources191 by remember{mutableStateOf(NexusStore.all(c))}
        var removing191 by remember{mutableStateOf<NexusSource?>(null)}
        Chip13("Подключить медиатеку"){dialog191=true}
        if(dialog191)NexusSheet({dialog191=false}){source->
            NexusStore.add(c,source)
            sources191=NexusStore.all(c)
            dialog191=false
        }
        sources191.forEach{item->
            Chip13(item.name+"   ·   "+item.kind+"   /   Отключить"){removing191=item}
        }
        removing191?.let{item->
            androidx.compose.material3.AlertDialog(onDismissRequest={removing191=null},
                title={Text("Отключить "+item.name+"?")},
                confirmButton={Chip13("Отключить"){
                    NexusStore.remove(c,item)
                    sources191=NexusStore.all(c)
                    removing191=null
                }},dismissButton={Chip13("Отмена"){removing191=null}})
        }
        WebProvider.entries.forEach{p->
            val on=p in prefs.enabled
            val shield=store.bool("shield."+p.key,true)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Chip13(p.label+"   "+if(on)"✓" else "—"){prefs=prefs.copy(enabled=if(on)prefs.enabled-p else prefs.enabled+p);prefs.save(c)}
                Chip13("SHIELD   "+if(shield)"✓" else "—"){store.set("shield."+p.key,!shield)}
            }
        }
        Chip13("Озвучка   ·   "+prefs.voice){
            prefs=prefs.copy(voice=voiceLabels[(voiceLabels.indexOf(prefs.voice)+1)%voiceLabels.size]);prefs.save(c)
        }
        Access13()
        Text("Веб-плееры могут показывать рекламу. Не вводи платёжные данные на сайтах. Описания из Википедии · CC BY-SA. Рейтинги по данным Киноафиши.",color=soft13,fontSize=13.sp)
    }
}
@Composable internal fun Ambient13(){
    val motion=LocalOptics.current.effects
    val phase=if(motion)rememberInfiniteTransition(label="orbit").animateFloat(-1f,1f,infiniteRepeatable(tween(37000,easing=LinearEasing),RepeatMode.Reverse),label="sky") else null
    var i by remember{mutableIntStateOf(0)}
    LaunchedEffect(Unit){while(isActive){delay(19000);i++}}
    Box(Modifier.fillMaxSize().background(Color.Black).clickable{ }){
        Sky15(if(Gallery15.pinned>=0)Gallery15.id else (Gallery15.id+i)%32,Modifier.fillMaxSize().graphicsLayer{scaleX=1.16f;scaleY=1.16f;rotationZ=(phase?.value?:0f)*3.2f;alpha=.53f})
        Column(Modifier.align(if(i%2==0)Alignment.BottomStart else Alignment.BottomEnd).padding(48.dp)){
            Venus15(Prism.current,Modifier.width(270.dp))
            Clock13()
            Text(listOf("Космос ждёт. Пульт где-то рядом.","Вы всё ещё здесь, земляне?","Горизонт событий пройден. Вернуться можно любой кнопкой.","На планете Миллер прошло меньше секунды.")[i%4],color=Prism.current,fontSize=19.sp)
        }
    }
}
