package io.vesper.cinema

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import kotlinx.coroutines.*

@Composable internal fun chapters22(movie:CinemaEntry):List<Chapter22>{
    var rows by remember(movie.drawKey){mutableStateOf(emptyList<Chapter22>())}
    LaunchedEffect(movie.drawKey,movie.imdb){
        rows=withContext(Dispatchers.IO){Directory22.load(movie)}
    }
    return rows
}

@Composable private fun Chip22(label:String,on:Boolean=false,modifier:Modifier=Modifier,compact:Boolean=false,act:()->Unit){
    var focus by remember{mutableStateOf(false)}
    val shape=RoundedCornerShape(14.dp)
    Box(modifier.heightIn(min=44.dp).clip(shape).background(when{focus->Color.White;on->Color(0xFF553421);else->Color(0xFF27272A)})
        .onFocusChanged{focus=it.isFocused}.clickable(onClick=act).padding(horizontal=if(compact)8.dp else 14.dp,vertical=10.dp),contentAlignment=Alignment.Center){
        Text(label,color=if(focus)Color.Black else if(on)Color(0xFFFFC5A2) else Color.White,fontWeight=FontWeight.SemiBold,fontSize=if(compact)13.sp else 14.sp,maxLines=2)
    }
}

@Composable internal fun EpisodeSheet22(
    movie:CinemaEntry,rows:List<Chapter22>,grid:Grid22?,current:Part22?,onDismiss:()->Unit,
    play:(Part22)->Unit,sleep:Boolean=false,toggleSleep:(()->Unit)?=null,other:(()->Unit)?=null
){
    val context=LocalContext.current
    val tv=context.isTv
    val prefs=remember{context.getSharedPreferences("player_options",0)}
    var auto by remember{mutableStateOf(prefs.getBoolean("auto22",true))}
    var skipIntro by remember{mutableStateOf(prefs.getBoolean("skipIntro221",false))}
    var marks by remember(movie.drawKey){mutableStateOf(Memory22.read(context,movie))}
    val known=remember(rows){rows.associateBy{it.part}}
    val seasons=remember(rows,grid?.groups,marks){
        (rows.map{it.part.season}+grid?.groups.orEmpty().keys+marks.map{it.part.season}).distinct().sorted()
    }
    var season by remember{mutableIntStateOf(current?.season?:seasons.firstOrNull()?:1)}
    LaunchedEffect(seasons){if(season !in seasons&&seasons.isNotEmpty())season=seasons.first()}
    val available=grid?.groups?.get(season).orEmpty()
    val parts=remember(rows,season,grid?.groups,marks){
        val live=available.map{Part22(season,it)}
        if(live.isNotEmpty())live else (rows.map{it.part}+marks.map{it.part}).filter{it.season==season}.distinct().sorted()
    }
    val start=parts.indexOf(current).coerceAtLeast(0)
    val rail=rememberLazyListState(initialFirstVisibleItemIndex=seasons.indexOf(season).coerceAtLeast(0))
    val list=rememberLazyListState(initialFirstVisibleItemIndex=start)
    LaunchedEffect(season,parts){if(parts.isNotEmpty())list.scrollToItem(start)}
    val dim=Color(0xFFC1C1C9)
    val shape=RoundedCornerShape(24.dp)
    Dialog(onDismissRequest=onDismiss,properties=DialogProperties(usePlatformDefaultWidth=false)){
        Box(Modifier.fillMaxSize().background(Color.Black.copy(.30f)).clickable(onClick=onDismiss)
            .displayCutoutPadding().padding(10.dp),contentAlignment=Alignment.CenterEnd){
            Column(Modifier.widthIn(max=if(tv)510.dp else 418.dp).fillMaxHeight().clip(shape).background(Color(0xFF131316))
                .border(1.dp,Color.White.copy(.14f),shape).clickable{}.padding(14.dp,6.dp)){
                Row(verticalAlignment=Alignment.CenterVertically){
                    Text(movie.title,Modifier.weight(1f).padding(start=4.dp),fontWeight=FontWeight.Bold,color=Color.White,fontSize=20.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                    Chip22(if(skipIntro)"Интро · авто" else "Интро · вручную",skipIntro,compact=true){
                        skipIntro=!skipIntro
                        prefs.edit().putBoolean("skipIntro221",skipIntro).apply()
                    }
                    IconButton(onDismiss){Icon(Icons.Default.Close,"Закрыть",tint=Color.White)}
                }
                if(seasons.isNotEmpty())LazyRow(state=rail,horizontalArrangement=Arrangement.spacedBy(7.dp)){
                    items(seasons,key={it}){n->Chip22("Сезон $n",n==season){season=n}}
                }
                Spacer(Modifier.height(6.dp))
                LazyColumn(Modifier.weight(1f).fillMaxWidth(),state=list,verticalArrangement=Arrangement.spacedBy(6.dp)){
                    if(grid!=null&&available.isEmpty()&&season in grid.groups&&parts.isEmpty()){
                        item{Chip22("Открыть сезон с первой серии"){play(Part22(season,1))}}
                    }
                    if(parts.isEmpty())item{
                        Text("Список серий пока недоступен. Его можно проверить в плеере источника.",color=dim,modifier=Modifier.padding(10.dp))
                    }
                    if(grid==null&&parts.isNotEmpty())item("info"){
                        Text("По каталогу · Наличие серий зависит от источника",fontSize=13.sp,color=dim,modifier=Modifier.padding(6.dp))
                    }
                    items(parts,key={it.season*10000+it.number}){part->
                        val chapter=known[part]
                        val mark=marks.firstOrNull{it.part==part}
                        val isCurrent=part==current
                        var focus by remember{mutableStateOf(false)}
                        val block=RoundedCornerShape(14.dp)
                        val canPlay=grid==null||grid.nested||season in grid.groups
                        Column(Modifier.fillMaxWidth().clip(block).background(when{focus->Color.White;isCurrent->Color(0xFF3B302A);else->Color(0xFF1F1F23)})
                            .onFocusChanged{focus=it.isFocused}.clickable(enabled=canPlay){play(part)}.padding(10.dp)){
                            val fg=if(focus)Color.Black else Color.White
                            val sub=if(focus)Color.DarkGray else dim
                            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                                if(!chapter?.image.isNullOrBlank())AsyncImage(model=chapter?.image,contentDescription=null,
                                    modifier=Modifier.size(92.dp,54.dp).clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(.3f)),contentScale=ContentScale.Crop)
                                Column(Modifier.weight(1f)){
                                    Row(verticalAlignment=Alignment.CenterVertically){
                                        Text("Серия "+part.number,Modifier.weight(1f),fontSize=16.sp,fontWeight=FontWeight.Bold,color=fg)
                                        if(mark?.done==true)Icon(Icons.Default.Check,"Просмотрено",tint=fg,modifier=Modifier.size(18.dp))
                                        else if(isCurrent)Icon(Icons.Default.PlayArrow,"Текущая серия",tint=if(focus)fg else ember21,modifier=Modifier.size(19.dp))
                                    }
                                    val info=listOfNotNull(chapter?.title?.takeIf{it.isNotBlank()},chapter?.minutes?.takeIf{it>0}?.let{"$it мин"},
                                        mark?.resume?.takeIf{it>0}?.let{displayTime(it)},if(!canPlay)"Нет у источника" else null)
                                    if(info.isNotEmpty())Text(info.joinToString(" · "),fontSize=13.sp,lineHeight=17.sp,color=sub,maxLines=2,overflow=TextOverflow.Ellipsis)
                                }
                            }
                            if(mark!=null&&mark.duration>0&&!mark.done)LinearProgressIndicator(progress={mark.at.toFloat()/mark.duration},
                                modifier=Modifier.fillMaxWidth().padding(top=7.dp).height(3.dp),color=ember21,trackColor=Color.Gray)
                            if((focus||isCurrent)&&!chapter?.overview.isNullOrBlank())
                                Text(chapter!!.overview,Modifier.padding(top=6.dp),fontSize=13.sp,lineHeight=17.sp,maxLines=3,overflow=TextOverflow.Ellipsis,color=sub)
                        }
                    }
                    if(parts.isNotEmpty())item{
                        val all=parts.all{part->marks.any{it.part==part&&it.done}}
                        Chip22(if(all)"Снять отметки сезона" else "Отметить сезон просмотренным",modifier=Modifier.fillMaxWidth()){
                            val time=System.currentTimeMillis()
                            Memory22.save(context,movie,parts.map{Mark22(it,0L,0L,time,!all)})
                            marks=Memory22.read(context,movie)
                        }
                    }
                    if(rows.isNotEmpty())item{Text("Метаданные · TVmaze (CC BY-SA) / Cinemeta",fontSize=12.sp,color=dim,modifier=Modifier.padding(6.dp))}
                }
                LazyRow(Modifier.padding(vertical=5.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    item{Chip22(if(auto)"Автопереход вкл." else "Автопереход выкл.",auto,compact=true){auto=!auto;prefs.edit().putBoolean("auto22",auto).apply()}}
                    if(toggleSleep!=null)item{Chip22(if(sleep)"Отменить сон" else "Сон после серии",sleep,compact=true,act=toggleSleep)}
                    if(other!=null)item{Chip22("Плеер сайта",compact=true,act=other)}
                }
            }
        }
    }
}

@Composable internal fun SeriesCard22(movie:CinemaEntry,last:Film?,play:(Part22)->Unit){
    val c=LocalContext.current
    val rows=chapters22(movie)
    val marks=remember(last,movie,Link.revision){Memory22.read(c,movie)}
    val current=last?.let{Part22(it.webSeason,it.webEpisode)}?.takeIf{it.valid}?:marks.firstOrNull()?.part
    var open by remember(movie){mutableStateOf(false)}
    val progress=last?.position?.takeIf{it>0}?.let{"  ·  "+displayTime(it)}.orEmpty()
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        Chip22(if(rows.isEmpty())"Сезоны и серии" else "Серии  ·  "+rows.size){open=true}
        if(current!=null)Chip22(current.label+progress,true){play(current)}
    }
    if(open)EpisodeSheet22(movie,rows,null,current,{open=false},{open=false;play(it)})
}

@Composable internal fun EpisodeOverlay22(next:Part22?,seconds:Int,skip:String,cancel:()->Unit,advance:()->Unit,jump:()->Unit,controlsShown:Boolean=false){
    val title=skipTitle222(skip)
    if(next==null&&title.isEmpty())return
    Box(Modifier.fillMaxSize().displayCutoutPadding().padding(18.dp)
        .padding(bottom=if(controlsShown)88.dp else 0.dp),contentAlignment=Alignment.BottomEnd){
        if(next!=null)Column(Modifier.widthIn(max=352.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xF5101012)).padding(14.dp),
            verticalArrangement=Arrangement.spacedBy(8.dp)){
            if(skip=="credits")Chip22(title,act=jump)
            Text(next.label,color=Color.White,fontWeight=FontWeight.Bold,fontSize=17.sp)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Chip22("Смотреть через $seconds с",true,act=advance)
                Chip22("Отмена",act=cancel)
            }
        }else if(title.isNotEmpty())Chip22(title,act=jump)
    }
}

@Composable internal fun arrivals22(films:List<Film>):List<CinemaEntry>{
    val c=LocalContext.current
    var fresh by remember(films){mutableStateOf(emptyList<CinemaEntry>())}
    LaunchedEffect(films){
        val since=today191(java.util.Calendar.getInstance().apply{add(java.util.Calendar.DAY_OF_MONTH,-30)})
        val series=films.filter{it.kind=="Сериал"&&it.webEpisode>0&&it.lastPlayed>0}.sortedByDescending{it.lastPlayed}.take(6)
        for(f in series){
            val entry=f.entry()
            if(withContext(Dispatchers.IO){recentEpisode22(Directory22.load(entry),Memory22.read(c,entry),since)})
                fresh=(fresh+entry).distinctBy{it.drawKey}
        }
    }
    return fresh
}

@Composable internal fun EpisodeConnection221(
    part:Part22?,provider:String,issue:String,stage:String,
    retry:()->Unit,change:(()->Unit)?,site:(()->Unit)?,cancel:()->Unit
){
    val focus=remember{FocusRequester()}
    val tv=LocalContext.current.isTv
    val error=issue.isNotBlank()
    androidx.activity.compose.BackHandler(onBack=cancel)
    LaunchedEffect(tv,error,provider){if(tv)focus.requestFocus()}
    Box(Modifier.fillMaxSize().background(Color(0xFF09090B)).displayCutoutPadding(),
        contentAlignment=Alignment.Center){
        Spacer(Modifier.matchParentSize().pointerInput(Unit){awaitPointerEventScope{while(true)awaitPointerEvent().changes.forEach{it.consume()}}})
        Column(Modifier.widthIn(max=480.dp).verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)){
            Text(provider,color=Color(0xFFCCCCD4),fontWeight=FontWeight.SemiBold,fontSize=14.sp)
            Text(part?.label?:"Сериал",color=Color.White,fontWeight=FontWeight.Bold,fontSize=22.sp)
            if(!error)LinearProgressIndicator(Modifier.width(140.dp),color=ember21,trackColor=Color.DarkGray)
            Text(issue.ifBlank{stage},color=Color(0xFFE5E5EA),fontSize=15.sp,
                textAlign=androidx.compose.ui.text.style.TextAlign.Center)
            val first=Modifier.fillMaxWidth().focusRequester(focus)
            if(error)Chip22("Повторить",true,first,act=retry)
            if(change!=null)Chip22("Другой источник",modifier=Modifier.fillMaxWidth(),act=change)
            if(error&&site!=null)Chip22("Плеер сайта",modifier=Modifier.fillMaxWidth(),act=site)
            Chip22(if(error)"Назад" else "Отмена",modifier=if(error)Modifier.fillMaxWidth() else first,act=cancel)
        }
    }
}
