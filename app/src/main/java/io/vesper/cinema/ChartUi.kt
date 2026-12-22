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

import kotlinx.coroutines.*
import androidx.compose.runtime.saveable.rememberSaveable
import java.text.SimpleDateFormat
import java.util.Locale

@Composable internal fun ChartLink(open:()->Unit){
    Row(Modifier.fillMaxWidth().clip(tile).background(Brush.linearGradient(listOf(Color(0xff302511),Color(0xff151410),Color(0xff302413))))
        .clickable(onClick=open).padding(16.dp),verticalAlignment=Alignment.CenterVertically){
        Text("★",color=Color(0xffffcd68),fontSize=28.sp)
        Column(Modifier.weight(1f).padding(horizontal=14.dp)){
            Text("Рейтинги",color=Color.White,fontWeight=FontWeight.Bold,fontSize=18.sp)
            Text("IMDb 250   ·   Фильмы   ·   Сериалы",color=Color(0xffe6cda6),fontSize=12.sp)
        }
        Text("›",color=Color.White,fontSize=25.sp)
    }
}

@Composable internal fun ChartsPage(book:ChartBook,update:(ChartBook)->Unit,allowed:List<CinemaEntry>,
    seen:Set<String>,deck:InfinityDeck,close:()->Unit,open:(CinemaEntry)->Unit,duel:(List<CinemaEntry>)->Unit){
    val ctx=LocalContext.current
    var c by rememberSaveable{mutableStateOf(Chart.IMDB)}
    var rules by rememberSaveable{mutableStateOf(PickRule(kind="Всё").json().toString())}
    val filter=remember(rules){PickRule.from(JSONObject(rules))}
    var editing by remember{mutableStateOf(false)}
    var working by remember{mutableStateOf(false)}
    var msg by remember{mutableStateOf("")}
    val scope=rememberCoroutineScope()
    val gold=Color(0xffffcd68)
    val rows=remember(book,c,allowed,seen,rules){
        val byTitle=allowed.associateBy{it.drawKey}
        book.lists[c].orEmpty().mapNotNull{row->
            val entry=byTitle[row.movie.drawKey]?:return@mapNotNull null
            val movie=entry.copy(rating=row.movie.rating,source=row.movie.source)
            if(filter.accepts(movie,seen))row.copy(movie=movie)else null
        }
    }
    val state=rememberLazyListState()
    fun refresh(){
        val chart=c
        working=true;msg=""
        scope.launch{
            try{update(Charts.refresh(ctx,chart,book));msg="Рейтинг обновлён"}
            catch(x:CancellationException){throw x}
            catch(_:Exception){msg="Не удалось обновить весь список. Сохранена прежняя версия."}
            finally{working=false}
        }
    }
    LaunchedEffect(c,rules){state.scrollToItem(0)}
    BackHandler(onBack=close)
    Column(Modifier.fillMaxSize().background(Color.Black).systemBarsPadding()){
        Row(Modifier.padding(6.dp),verticalAlignment=Alignment.CenterVertically){
            IconButton(onClick=close){Icon(Icons.Default.ArrowBack,"Назад")}
            Text("Рейтинги",Modifier.weight(1f),fontSize=25.sp,fontWeight=FontWeight.Bold)
            TextButton(onClick={editing=true}){Text("Фильтры",color=gold)}
            IconButton(onClick={refresh()},enabled=!working){
                if(working)CircularProgressIndicator(Modifier.size(18.dp),color=gold,strokeWidth=2.dp)
                else Icon(Icons.Default.Refresh,"Обновить список",tint=gold)
            }
        }
        Row(Modifier.padding(horizontal=16.dp).horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            Chart.entries.forEach{item->Pill(item.label,item==c){if(!working){c=item;msg=""}}}
        }
        LazyColumn(Modifier.weight(1f),state=state,contentPadding=PaddingValues(17.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            item{
                val stamp=book.stamps[c]?.let{SimpleDateFormat("dd.MM.yyyy",Locale.ROOT).format(java.util.Date(it))}?:"из сборки"
                Note(c.credit+"  ·  "+stamp+"  ·  "+rows.size+" из "+c.limit)
                if(msg.isNotEmpty())Note(msg)
                if(filter!=PickRule(kind="Всё"))Text(filter.summary+"   ×",Modifier.clickable{rules=PickRule(kind="Всё").json().toString()}.padding(top=7.dp),color=gold,fontSize=13.sp)
                Spacer(Modifier.height(13.dp))
                Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    Button(onClick={deck.choose(EclipsePrefs(ctx).recommend(rows.map{it.movie}))?.let(open)},enabled=rows.isNotEmpty(),modifier=Modifier.weight(1.3f).height(48.dp),
                        colors=ButtonDefaults.buttonColors(containerColor=gold,contentColor=Color.Black)){
                        Dice(Color.Black,Modifier.size(18.dp));Text("   Случайный",fontWeight=FontWeight.Bold)
                    }
                    OutlinedButton(onClick={duel(rows.map{it.movie})},enabled=rows.size>=4,modifier=Modifier.weight(1f).height(48.dp)){Text("DUEL",letterSpacing=2.sp)}
                }
                if(rows.isEmpty())Note("Совпадений нет. Измени годы или жанры.")
            }
            itemsIndexed(rows){i,row->
                val e=row.movie
                Row(Modifier.fillMaxWidth().clip(tile).background(if(i<3)Color(0xff19150f) else nightPanel)
                    .clickable{open(e)}.padding(9.dp),verticalAlignment=Alignment.CenterVertically){
                    Text(row.number.toString(),Modifier.width(39.dp),color=if(i<3)gold else mist,fontWeight=FontWeight.Bold,fontSize=15.sp)
                    Art(e,Modifier.size(62.dp,88.dp).clip(RoundedCornerShape(12.dp)))
                    Column(Modifier.weight(1f).padding(start=12.dp,end=4.dp)){
                        Text(e.title,fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis,fontSize=16.sp,lineHeight=19.sp)
                        Text(e.year+"  ·  "+e.genre.substringBefore(','),color=mist,fontSize=12.sp,maxLines=1)
                        Text("★  "+e.rating,color=gold,fontWeight=FontWeight.Bold,fontSize=14.sp)
                    }
                }
            }
        }
    }
    if(editing){
        var temp by remember{mutableStateOf(filter)}
        VesperSheet("Фильтры рейтинга",{editing=false},true){
            Solid("Применить"){rules=temp.json().toString();editing=false}
            RuleFields(temp){temp=it}
            TextButton(onClick={temp=PickRule(kind="Всё")}){Text("Сбросить")}
        }
    }
}
