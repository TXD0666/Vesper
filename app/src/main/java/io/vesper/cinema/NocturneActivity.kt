package io.vesper.cinema

import android.content.Intent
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

private val Night=Color(0xFF050608)
private val Panel=Color(0xFF10131A)
private val Raised=Color(0xFF151923)
private val Line=Color(0xFF232838)
private val Ice=Color(0xFFB8C7EE)
private val Ink=Color(0xFFF2F4F8)
private val Muted=Color(0xFFA7AEBC)
private val Violet=Color(0xFF6B638C)
class NocturneActivity:ComponentActivity(){
 private var refresh by mutableIntStateOf(0)
 override fun onResume(){super.onResume();refresh++}
 override fun onCreate(state:Bundle?){super.onCreate(state);window.statusBarColor=0xff050608.toInt();window.navigationBarColor=0xff050608.toInt();setContent{
 var optics by remember{mutableStateOf(OpticsConfig.read(this@NocturneActivity))}
 CompositionLocalProvider(LocalOptics provides optics){MaterialTheme(colorScheme=darkColorScheme(primary=optics.accent,onPrimary=Night,background=optics.background,surface=Panel,onSurface=Ink,secondary=Violet,onBackground=Ink,outline=Line),typography=Typography(bodyLarge=TextStyle(fontSize=16.sp,fontWeight=FontWeight.Normal,lineHeight=24.sp),bodyMedium=TextStyle(fontSize=14.sp,fontWeight=FontWeight.Normal,lineHeight=20.sp),labelLarge=TextStyle(fontSize=14.sp,fontWeight=FontWeight.SemiBold))){Cinema(refresh){next->optics=next;OpticsConfig.save(this@NocturneActivity,next)}}}
 }}
}
@Composable private fun Cinema(refresh:Int,onOptics:(OpticsConfig)->Unit){
 val optics=LocalOptics.current
 val context=LocalContext.current
 val library=remember{Library(context)}
 val scope=rememberCoroutineScope()
 var tab by remember{mutableIntStateOf(0)}
 var selected by remember{mutableStateOf<CinemaEntry?>(null)}
 var selectedFilm by remember{mutableStateOf<Film?>(null)}
 var query by remember{mutableStateOf("")}
 var filter by remember{mutableStateOf("Все")}
 var onlyPlayable by remember{mutableStateOf(false)}
 var batch by remember{mutableStateOf(SearchBatch(emptyList()))}
 var homeBatch by remember{mutableStateOf(SearchBatch(RebornIndex.featured))}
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
 var testOpen by remember{mutableStateOf(false)}
 val sources=remember(sourceRefresh,refresh){NexusStore.all(context)}
 val films=remember(refresh,localRefresh){library.all()}
 val watchlist=remember(refresh,localRefresh){CatalogVault.watchlist(context)}
 val pick=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
 if(uri!=null){try{context.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);val name=context.contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{if(it.moveToFirst())it.getString(0)else null}?:"Локальное видео";library.upsert(Film(title=name,url=uri.toString(),note="Локальный файл"));localRefresh++;tab=2}catch(e:Exception){notice="Не удалось сохранить доступ к файлу"}}}
 fun goSite(url:String){if(Obsidian.classify(url)==1)try{context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}catch(e:Exception){notice="Не найден браузер"}}
 fun openPlayer(f:Film,alts:List<String> = emptyList()){context.startActivity(Intent(context,PlayerActivity::class.java).putExtra("id",f.id).putStringArrayListExtra("alternatives",ArrayList((alts+f.alternatives).filter{it!=f.url}.distinct())))}
 fun launchSource(){tab=3;selected=null;selectedFilm=null;sourceDialog=true}
 fun play(e:CinemaEntry){if(resolving||e.streams.isEmpty())return;resolving=true;scope.launch{
 try{val links=CinemaCatalog.orderedStreams(e);val url=links.firstOrNull()?:return@launch;val existing=library.all().firstOrNull{it.catalogId==e.id||it.url in links};val f=(existing?:Film(title=e.title,url=url,note=e.source)).copy(url=url,title=e.title,poster=e.poster,backdrop=e.backdrop,original=e.original,year=e.year,kind=e.kind,catalogId=e.id,alternatives=links.filter{it!=url});library.upsert(f);localRefresh++;openPlayer(f,links.filter{it!=url})}finally{resolving=false}
 }}
 LaunchedEffect(refresh,token,sourceRefresh){val cached=withContext(Dispatchers.IO){CatalogVault.read(context,"",token.isNotBlank())};if(cached.isNotEmpty())homeBatch=SearchBatch(cached);homeBatch=CinemaCatalog.search(context,"")}
 LaunchedEffect(selected?.id,sourceRefresh){val e=selected?:return@LaunchedEffect;if(e.streams.isNotEmpty())return@LaunchedEffect;detailChecking=true;try{val result=CinemaCatalog.search(context,e.title);val rich=result.entries.firstOrNull{r->r.year==e.year&&RebornIndex.rank(r,e.title)>=86&&r.poster.isNotBlank()};val resolved=CinemaCatalog.connect(if(rich!=null)e.copy(poster=rich.poster,backdrop=rich.backdrop,overview=rich.overview.ifBlank{e.overview})else e,result.entries);if(selected?.id==e.id)selected=resolved}finally{detailChecking=false}}
 LaunchedEffect(query,token,refresh,sourceRefresh){if(query.trim().length<2){batch=SearchBatch(emptyList());loading=false}else{loading=true;batch=SearchBatch(RebornIndex.find(query.trim()));delay(450);try{batch=CinemaCatalog.search(context,query.trim())}finally{loading=false}}}
 BackHandler(selected!=null||selectedFilm!=null||tab!=0){if(selected!=null||selectedFilm!=null){selected=null;selectedFilm=null}else tab=0}
 val titles=listOf("Главная","Поиск","Медиатека","Источники","Настройки")
 
 Scaffold(containerColor=optics.background,topBar={
 Row(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
 if(selected!=null||selectedFilm!=null)IconButton(onClick={selected=null;selectedFilm=null}){Icon(Icons.Default.ArrowBack,"Назад",tint=MaterialTheme.colorScheme.primary)}
 else Text("▽",fontSize=30.sp,color=MaterialTheme.colorScheme.primary,modifier=Modifier.padding(end=10.dp))
 Column(Modifier.weight(1f)){Text("V E S P E R",fontWeight=FontWeight.SemiBold,fontSize=18.sp,letterSpacing=2.sp);Text("E C L I P S E   R E B O R N",fontSize=10.sp,color=Ink.copy(alpha=.72f),letterSpacing=2.sp)}
 IconButton(onClick={addDialog=true}){Icon(Icons.Default.Add,"Добавить",tint=MaterialTheme.colorScheme.primary)}
 }
 },bottomBar={
 GlassNavigation(tab,titles){i->tab=i;selected=null;selectedFilm=null}
 }){pad->
 val detail=selected;val film=selectedFilm
 when{
 detail!=null->LazyColumn(Modifier.padding(pad).fillMaxSize(),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
 item{Hero(detail,onClick=null)}
 item{Text(detail.title,fontSize=31.sp,fontWeight=FontWeight.Bold);Text(listOf(detail.original,detail.year,detail.kind,detail.rating.takeIf{it.isNotBlank()}?.let{"★ "+it}.orEmpty()).filter{it.isNotBlank()}.distinct().joinToString(" · "),color=Ink.copy(alpha=.72f),fontSize=13.sp)}
 item{if(detail.streams.isNotEmpty())Button(onClick={play(detail)},enabled=!resolving,modifier=Modifier.fillMaxWidth().height(52.dp),shape=CircleShape){if(resolving){CircularProgressIndicator(Modifier.size(20.dp),strokeWidth=2.dp);Spacer(Modifier.width(10.dp))}else Icon(Icons.Default.PlayArrow,null);Text(if(resolving)"Проверяем источники…" else "Смотреть автоматически")}
 else Text(if(detailChecking)"OBSIDIAN · проверяем подключённые каталоги…" else "Встроенный поток не найден",color=Ink.copy(alpha=.72f),modifier=Modifier.padding(vertical=8.dp))}
 item{OutlinedButton(onClick={CatalogVault.toggle(context,detail);localRefresh++},modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.Favorite,null);Spacer(Modifier.width(8.dp));Text(if(watchlist.any{it.id==detail.id})"Убрать из списка просмотра" else "Хочу посмотреть")}}
 item{if(detail.page.isNotBlank())OutlinedButton(onClick={goSite(detail.page)},modifier=Modifier.fillMaxWidth()){Text("Открыть официальный каталог")}}
 item{Section("О фильме");Text(detail.overview.ifBlank{"Описание отсутствует"},color=Ink.copy(alpha=.72f),lineHeight=22.sp)}
 item{Section("Источники");Text(detail.source,color=MaterialTheme.colorScheme.primary,fontSize=13.sp);Text(if(detail.streams.isEmpty())"Только метаданные. Для просмотра нужен доступный видеосервис или личный каталог." else "Доступно вариантов: "+detail.streams.size+". При запуске проверим соединение.",color=Ink.copy(alpha=.72f),fontSize=13.sp)}
 items(detail.streams){url->Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth().clickable{if(!resolving)play(detail.copy(streams=listOf(url)))}){Column(Modifier.padding(15.dp)){Text(Uri.parse(url).host?:"HTTPS");Text("Выбрать вручную",fontSize=12.sp,color=Ink.copy(alpha=.72f))}}}
 }
 film!=null->LazyColumn(Modifier.padding(pad).fillMaxSize(),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
 item{Hero(film.entry(),null);Section(film.title)}
 item{Button(onClick={openPlayer(film)},modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.PlayArrow,null);Text(if(film.position>0)"Продолжить" else "Смотреть")}}
 item{OutlinedButton(onClick={val f=film.copy(favorite=!film.favorite);library.upsert(f);selectedFilm=f;localRefresh++},modifier=Modifier.fillMaxWidth()){Text(if(film.favorite)"Убрать из избранного" else "В избранное")}}
 item{TextButton(onClick={library.remove(film.id);selectedFilm=null;localRefresh++}){Text("Удалить из медиатеки")}}
 }
 tab==0->LazyColumn(Modifier.padding(pad).fillMaxSize(),contentPadding=PaddingValues(bottom=20.dp),verticalArrangement=Arrangement.spacedBy(20.dp)){
 val featured=homeBatch.entries.firstOrNull{it.backdrop.isNotBlank()}?:homeBatch.entries.firstOrNull{it.poster.isNotBlank()}?:RebornIndex.featured.first()
 item{Hero(featured){selected=featured}}
 item{Row(Modifier.padding(horizontal=20.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("Личный кинотеатр",fontSize=13.sp,color=MaterialTheme.colorScheme.primary);Text(NetworkStatus.describe(context),fontSize=11.sp,color=Ink.copy(alpha=.72f))};TextButton(onClick={tab=1}){Text("Найти фильм")}}}
 if(films.any{it.lastPlayed>0})item{Section("Продолжить просмотр",Modifier.padding(horizontal=20.dp));LazyRow(contentPadding=PaddingValues(horizontal=20.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){items(films.filter{it.lastPlayed>0}.sortedByDescending{it.lastPlayed}){f->FilmTile(f){selectedFilm=f}}}}
 item{Section("Кино на вечер",Modifier.padding(horizontal=20.dp));LazyRow(contentPadding=PaddingValues(horizontal=20.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)){items(homeBatch.entries.filter{it.kind!="Сериал"&&!it.id.startsWith("open-")}.take(24),key={it.id}){e->PosterTile(e){selected=e}}}}
 val more=homeBatch.entries.filter{it.kind=="Сериал"}
 if(more.isNotEmpty())item{Section("Сериалы",Modifier.padding(horizontal=20.dp));LazyRow(contentPadding=PaddingValues(horizontal=20.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)){items(more.take(30)){e->PosterTile(e){selected=e}}}}
 item{Column(Modifier.padding(horizontal=20.dp)){Text("OBSIDIAN ENGINE",fontSize=11.sp,letterSpacing=3.sp,color=MaterialTheme.colorScheme.primary);Text(if(token.isBlank())"Локальный индекс и TVmaze активны. Подключи TMDB для полного каталога и постеров фильмов." else "TMDB · каталог активирован",color=Ink.copy(alpha=.72f),fontSize=12.sp);if(homeBatch.failures.isNotEmpty())Text("Недоступны: "+homeBatch.failures.joinToString(),fontSize=12.sp,color=Ink.copy(alpha=.72f))}}
 }
 tab==1->LazyColumn(Modifier.padding(pad).fillMaxSize(),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
 item{Section("Найди своё кино");OutlinedTextField(value=query,onValueChange={query=it},modifier=Modifier.fillMaxWidth(),singleLine=true,shape=CircleShape,leadingIcon={Icon(Icons.Default.Search,null)},placeholder={Text("Название фильма или сериала")})}
 item{LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){items(listOf("Все","Фильм","Сериал","Мультфильм")){v->Pill(v,filter==v){filter=v}}}}
 item{Row(verticalAlignment=Alignment.CenterVertically){Switch(checked=onlyPlayable,onCheckedChange={onlyPlayable=it});Spacer(Modifier.width(10.dp));Text("Только с видеоссылками",fontSize=13.sp,color=Ink.copy(alpha=.72f))}}
 if(query.trim().length<2)item{Section("Кино на вечер");LazyRow(horizontalArrangement=Arrangement.spacedBy(10.dp)){items(homeBatch.entries.filter{it.kind!="Сериал"}.take(12)){e->PosterTile(e){selected=e}}}}
 if(loading)item{Row(verticalAlignment=Alignment.CenterVertically){CircularProgressIndicator(Modifier.size(22.dp),strokeWidth=2.dp);Spacer(Modifier.width(10.dp));Text("OBSIDIAN · поиск источников",color=Ink.copy(alpha=.72f))}}
 val found=batch.entries.filter{(filter=="Все"||it.kind==filter)&&(!onlyPlayable||it.streams.isNotEmpty())}
 if(!loading&&found.isEmpty())item{Text(if(query.length<2)"Введи название. Поиск на русском и английском: Wikidata, локальный индекс, TVmaze и TMDB." else "Ничего не найдено",color=Ink.copy(alpha=.72f))}
 if(batch.failures.isNotEmpty())item{Text("Нет ответа: "+batch.failures.joinToString(),color=Ink.copy(alpha=.72f),fontSize=12.sp)}
 items(found,key={it.id}){e->ResultTile(e){selected=e}}
 }
 tab==2->LazyColumn(Modifier.padding(pad).fillMaxSize(),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
 item{Section("Твоя медиатека");LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){items(listOf("Все","Избранное","История","Хочу посмотреть","Локальные")){v->FilterChip(selected=libraryFilter==v,onClick={libraryFilter=v},label={Text(v)})}}}
 val filtered=when(libraryFilter){"Избранное"->films.filter{it.favorite};"История"->films.filter{it.lastPlayed>0}.sortedByDescending{it.lastPlayed};"Локальные"->films.filter{Obsidian.classify(it.url)==2};"Хочу посмотреть"->emptyList();else->films}
 if(libraryFilter=="Хочу посмотреть"||libraryFilter=="Все"){if(watchlist.isNotEmpty())item{Section("Хочу посмотреть");LazyRow(horizontalArrangement=Arrangement.spacedBy(10.dp)){items(watchlist,key={it.id}){e->PosterTile(e){selected=e}}}}}
 if(filtered.isEmpty()&&(libraryFilter!="Все"&&libraryFilter!="Хочу посмотреть"||watchlist.isEmpty()))item{Text("Пока пусто. Добавь видео или выбери фильм из каталога.",color=Ink.copy(alpha=.72f));Button(onClick={addDialog=true}){Text("Добавить")}}
 items(filtered,key={it.id}){f->Card(onClick={selectedFilm=f},colors=CardDefaults.cardColors(containerColor=Panel)){Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=Alignment.CenterVertically){Art(f.entry(),Modifier.width(55.dp).height(78.dp).clip(RoundedCornerShape(8.dp)));Column(Modifier.weight(1f).padding(horizontal=12.dp)){Text(f.title,fontWeight=FontWeight.SemiBold);Text(f.note,fontSize=12.sp,color=Ink.copy(alpha=.72f));if(f.duration>0)LinearProgressIndicator(progress={ (f.position.toFloat()/f.duration.toFloat()).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth())};if(f.favorite)Icon(Icons.Default.Favorite,null,tint=MaterialTheme.colorScheme.primary)}}}
 }
 tab==3->LazyColumn(Modifier.padding(pad).fillMaxSize(),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
 item{Section("NEXUS");Text(NetworkStatus.describe(context),color=MaterialTheme.colorScheme.primary);Text("Каталоги и воспроизведение",color=Muted)}
 item{Button(onClick={sourceDialog=true},shape=CircleShape,modifier=Modifier.fillMaxWidth().height(50.dp)){Icon(Icons.Default.Add,null);Text("Подключить источник")}}
 item{Section("Каталоги");SettingRow("TMDB",if(token.isBlank())"Подключить токен для постеров и фильмов" else "Токен задан"){tokenDialog=true};SettingRow("TVmaze / Wikidata","Поиск метаданных"){tab=1}}
 item{Section("Медиаисточники");SettingRow("Открытые фильмы Blender","Лицензированный контент · проверка плеера"){testOpen=!testOpen}}
 if(testOpen)items(CinemaCatalog.openFilms,key={it.id}){e->ResultTile(e){selected=e}}
 items(sources,key={it.url}){s->Row(Modifier.fillMaxWidth().padding(vertical=9.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f).clickable{if(s.kind=="website")goSite(s.url)else{tab=1;query=""}}){Text(s.name,fontWeight=FontWeight.SemiBold);Text(s.kind+" · "+(Uri.parse(s.url).host?:"HTTPS"),color=Muted,fontSize=12.sp)};TextButton(onClick={NexusStore.remove(context,s);sourceRefresh++}){Text("Убрать")}};HorizontalDivider(color=Line)}
 if(sources.isEmpty())item{Text("Подключи свой разрешённый JSON-каталог или M3U-плейлист. Поиск будет автоматически проверять его вместе с другими каталогами.",color=Muted)}
 item{Text("Каталоги метаданных не являются источниками видео. Сайты открываются в браузере.",color=Muted,fontSize=12.sp)}
 }
 else->LazyColumn(Modifier.padding(pad).fillMaxSize(),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
 item{Section("Настройки");Text("VESPER 0.4.0 · ECLIPSE REBORN",color=MaterialTheme.colorScheme.primary)}
 item{Section("OBSIDIAN OPTICS");Text("Тема и графика",color=Ink.copy(alpha=.72f));LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){items(listOf("Obsidian","Abyss","Phantom","Mercury","Crimson")){v->FilterChip(selected=optics.theme==v,onClick={onOptics(optics.copy(theme=v))},label={Text(v)})}};LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){items(listOf("Cinematic","Balanced","Performance")){v->FilterChip(selected=optics.mode==v,onClick={onOptics(optics.copy(mode=v))},label={Text(v)})}};Text("Размытие и волны отключаются в Performance. Android 12+ — аппаратное размытие.",color=Ink.copy(alpha=.72f),fontSize=12.sp)}
 item{SettingRow("TMDB",if(token.isBlank())"Подключить личный API Read Access Token" else "Токен сохранён на устройстве"){tokenDialog=true}}
 item{SettingRow("Сеть и диагностика",NetworkStatus.describe(context)){launchSource()}}
 item{SettingRow("Очистить кэш каталога","История и избранное останутся"){CatalogVault.clearCache(context);notice="Кэш метаданных очищен"}}
 item{SettingRow("Локальная медиатека","История · ссылки · локальные файлы"){tab=2}}
 item{SettingRow("Открыть TMDB","Получение токена"){goSite("https://www.themoviedb.org/settings/api")}}
 item{Section("OBSIDIAN");Text(if(Obsidian.nativeAvailable)"Rust JNI · подключён" else "Android fallback",color=MaterialTheme.colorScheme.primary);Text("Без собственного сервера и телеметрии VESPER. Внешние каталоги получают поисковые запросы. TMDB: This product uses the TMDB API but is not endorsed or certified by TMDB. TVmaze: CC BY-SA. Wikidata: CC0.",color=Ink.copy(alpha=.72f),fontSize=12.sp)}
 }
 }
 }
 if(sourceDialog)NexusSheet(onDismiss={sourceDialog=false},onAdd={s->NexusStore.add(context,s);sourceRefresh++;sourceDialog=false;tab=3})
 if(notice.isNotBlank())AlertDialog(onDismissRequest={notice=""},title={Text("VESPER")},text={Text(notice)},confirmButton={TextButton(onClick={notice=""}){Text("OK")}})
 if(addDialog)AlertDialog(onDismissRequest={addDialog=false},title={Text("Добавить")},text={Column{TextButton(onClick={addDialog=false;pick.launch(arrayOf("video/*"))}){Text("Файл с телефона")};TextButton(onClick={addDialog=false;linkDialog=true}){Text("Прямая HTTPS-ссылка")};TextButton(onClick={addDialog=false;launchSource()}){Text("Онлайн-каталог")}}},confirmButton={TextButton(onClick={addDialog=false}){Text("Закрыть")}})
 if(linkDialog){var name by remember{mutableStateOf("")};var url by remember{mutableStateOf("")};AlertDialog(onDismissRequest={linkDialog=false},title={Text("Прямое видео")},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){OutlinedTextField(name,{name=it},label={Text("Название")});OutlinedTextField(url,{url=it},label={Text("HTTPS URL")},singleLine=true)}},confirmButton={TextButton(onClick={if(Obsidian.classify(url.trim())==1){library.upsert(Film(title=name.ifBlank{"Видео"},url=url.trim(),note="HTTPS"));localRefresh++;tab=2;linkDialog=false}},enabled=Obsidian.classify(url.trim())==1){Text("Добавить")}},dismissButton={TextButton(onClick={linkDialog=false}){Text("Отмена")}})}
 if(tokenDialog){var value by remember{mutableStateOf(token)};AlertDialog(onDismissRequest={tokenDialog=false},title={Text("TMDB API")},text={Column{Text("Вставь API Read Access Token (Bearer), не пароль. Хранится локально. Пустое значение отключает интеграцию.");OutlinedTextField(value,{value=it},singleLine=true,visualTransformation=PasswordVisualTransformation(),label={Text("Read Access Token")})}},confirmButton={TextButton(onClick={CinemaCatalog.setToken(context,value);token=value.trim();tokenDialog=false}){Text("Сохранить")}},dismissButton={TextButton(onClick={tokenDialog=false}){Text("Отмена")}})}
}
@Composable private fun Section(t:String,modifier:Modifier=Modifier){Text(t,modifier=modifier.padding(bottom=6.dp),fontSize=22.sp,fontWeight=FontWeight.SemiBold,color=Ink)}
@Composable private fun Waves(modifier:Modifier=Modifier){
 if(!LocalOptics.current.effects)return
 val waveColor=MaterialTheme.colorScheme.primary
 val transition=rememberInfiniteTransition(label="waves");val phase by transition.animateFloat(initialValue=0f,targetValue=6.283f,animationSpec=infiniteRepeatable(tween(11000,easing=LinearEasing)),label="phase")
 Canvas(modifier){for(i in 0..21){val y=size.height*(.16f+i*.024f);val s=kotlin.math.sin(phase+i*.11f)*size.height*.08f;val path=Path().apply{moveTo(-size.width*.1f,y);cubicTo(size.width*.22f,y-size.height*.48f+s,size.width*.54f,y+size.height*.65f-s,size.width*1.1f,y-size.height*.14f)};drawPath(path,waveColor.copy(alpha=.025f+i*.004f),style=Stroke(.8f))}}
}
@Composable private fun Art(e:CinemaEntry,modifier:Modifier=Modifier,wide:Boolean=false){
 val accent=MaterialTheme.colorScheme.primary
 Box(modifier.background(Brush.linearGradient(listOf(Raised,Violet.copy(alpha=.34f),Night))),contentAlignment=Alignment.Center){
 val img=if(wide)e.backdrop.ifBlank{e.poster}else e.poster
 Waves(Modifier.fillMaxSize())
 if(!wide)Text(e.original.ifBlank{e.title}.take(60),fontSize=15.sp,color=accent,fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(12.dp),maxLines=3)
 if(img.startsWith("https://"))AsyncImage(model=img,contentDescription=e.title,contentScale=ContentScale.Crop,modifier=Modifier.fillMaxSize())
 }
}
@Composable private fun Hero(e:CinemaEntry,onClick:(()->Unit)?){
 val optics=LocalOptics.current;val accent=MaterialTheme.colorScheme.primary
 Box(Modifier.fillMaxWidth().height(390.dp).then(if(onClick!=null)Modifier.clickable{onClick()}else Modifier)){
 Art(e,Modifier.fillMaxSize(),true)
 Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Night.copy(alpha=.04f),.45f to Color.Transparent,.8f to Night.copy(alpha=.84f),1f to Night)))
 Column(Modifier.align(Alignment.BottomStart).padding(horizontal=22.dp,vertical=22.dp)){
 Text("V E S P E R  /  D I S C O V E R",fontSize=10.sp,letterSpacing=2.sp,color=accent)
 Spacer(Modifier.height(9.dp));Text(e.title,fontSize=34.sp,lineHeight=36.sp,fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis)
 Spacer(Modifier.height(5.dp));Text(listOf(e.year,e.kind,e.rating.takeIf{it.isNotBlank()}?.let{"★ "+it}.orEmpty()).filter{it.isNotBlank()}.joinToString(" · "),color=Ink.copy(alpha=.8f),fontSize=14.sp)
 if(onClick!=null){Spacer(Modifier.height(15.dp));Box(Modifier.clip(CircleShape).clickable{onClick()}.border(1.dp,accent.copy(alpha=.4f),CircleShape)){
 if(optics.glass&&(e.backdrop.isNotBlank()||e.poster.isNotBlank()))Art(e,Modifier.matchParentSize().blur(22.dp),true)
 Row(Modifier.background(accent.copy(alpha=.28f)).padding(horizontal=23.dp,vertical=13.dp),verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.PlayArrow,null,tint=Ink);Spacer(Modifier.width(6.dp));Text("Подробнее",color=Ink,fontWeight=FontWeight.SemiBold)}
 }}
 }
 }
}
@Composable private fun PosterTile(e:CinemaEntry,onClick:()->Unit){Column(Modifier.width(132.dp).clickable(onClick=onClick)){Art(e,Modifier.fillMaxWidth().height(185.dp).clip(RoundedCornerShape(16.dp)));Spacer(Modifier.height(7.dp));Text(e.title,maxLines=2,overflow=TextOverflow.Ellipsis,fontSize=14.sp,fontWeight=FontWeight.Medium);Text(listOf(e.year,if(e.streams.isNotEmpty())"Смотреть" else e.kind).filter{it.isNotBlank()}.joinToString(" · "),fontSize=11.sp,color=Ink.copy(alpha=.72f))}}
@Composable private fun FilmTile(f:Film,onClick:()->Unit){Card(onClick=onClick,modifier=Modifier.width(180.dp),colors=CardDefaults.cardColors(containerColor=Panel)){Column(Modifier.padding(9.dp)){Art(f.entry(),Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(10.dp)),true);Spacer(Modifier.height(6.dp));Text(f.title,maxLines=2);if(f.duration>0)LinearProgressIndicator(progress={(f.position.toFloat()/f.duration.toFloat()).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth());Text("Продолжить",fontSize=12.sp,color=Ink.copy(alpha=.72f))}}}
@Composable private fun ResultTile(e:CinemaEntry,onClick:()->Unit){
 Row(Modifier.fillMaxWidth().clickable(onClick=onClick).padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
 Art(e,Modifier.width(78.dp).height(110.dp).clip(RoundedCornerShape(12.dp)))
 Column(Modifier.weight(1f).padding(start=15.dp)){Text(e.title,fontSize=17.sp,fontWeight=FontWeight.SemiBold,maxLines=2);Text(listOf(e.year,e.kind,e.rating).filter{it.isNotBlank()}.joinToString(" · "),fontSize=12.sp,color=Muted);Spacer(Modifier.height(7.dp));Text(if(e.streams.isNotEmpty())"▷ Есть видеоссылки" else e.source,fontSize=12.sp,color=MaterialTheme.colorScheme.primary,maxLines=2)}
 Text("›",color=Muted,fontSize=22.sp)
 };HorizontalDivider(color=Line.copy(alpha=.6f))
}
@Composable private fun SettingRow(t:String,s:String,onClick:()->Unit){
 Row(Modifier.fillMaxWidth().clickable(onClick=onClick).padding(vertical=15.dp,horizontal=4.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(t,fontWeight=FontWeight.SemiBold,fontSize=16.sp);Spacer(Modifier.height(3.dp));Text(s,fontSize=12.sp,color=Muted)};Text("›",fontSize=25.sp,color=MaterialTheme.colorScheme.primary)}
 HorizontalDivider(color=Line.copy(alpha=.6f))
}
