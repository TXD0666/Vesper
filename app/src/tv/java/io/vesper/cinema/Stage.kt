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

internal suspend fun FocusRequester.acquire13(){
    // Lazy rows attach the focus target during measurement, after initial composition.
    repeat(8){
        withFrameNanos{}
        try{requestFocus();return}catch(_:IllegalStateException){}
    }
}
internal val ink13=Color(0xff08080b)
internal val soft13=Color(0xffcac7d3)
@Composable internal fun Chip13(title:String,m:Modifier=Modifier,white:Boolean=false,icon:ImageVector?=null,act:()->Unit){
    var focus by remember{mutableStateOf(false)}
    val color=when{focus->Prism.current;white->Prism.current.copy(alpha=.84f);else->Color(0xff242329)}
    val fg=if(white||focus)Color.Black else Color.White
    Row(m.heightIn(min=40.dp).onFocusChanged{focus=it.isFocused}.clip(CircleShape).background(color)
        .border(if(focus)2.5.dp else 1.dp,if(focus)Color.White else Color.White.copy(.16f),CircleShape)
        .clickable(onClick=act).padding(horizontal=15.dp,vertical=8.dp),
        horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
        if(icon!=null)Icon(icon,title,Modifier.size(19.dp),tint=fg)
        if(title.isNotEmpty()){
            if(icon!=null)Spacer(Modifier.width(6.dp))
            Text(title,color=fg,fontWeight=FontWeight.Bold,fontSize=14.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
    }
}
@Composable internal fun Title13(t:String){Text(t,fontSize=23.sp,lineHeight=27.sp,fontWeight=FontWeight.ExtraBold)}
@Composable internal fun MovieTile(e:CinemaEntry,m:Modifier=Modifier,select:()->Unit){
    var focus by remember{mutableStateOf(false)}
    val zoom=animateFloatAsState(if(focus&&!Continuum23.reduced)1.035f else 1f,tween(140),label="poster focus")
    Column(m.graphicsLayer{scaleX=zoom.value;scaleY=zoom.value}.onFocusChanged{focus=it.isFocused}.clip(RoundedCornerShape(12.dp))
        .background(if(focus)Prism.current else ink13).clickable(onClick=select).padding(4.dp)){
        val ctx=LocalContext.current
        val urls=remember(e){listOf(e.poster,e.backdrop).distinct().filter{it.startsWith("https://")}}
        var index by remember(e){mutableIntStateOf(0)}
        val req=remember(urls,index){urls.getOrNull(index)?.let{poster23(ctx,it,true)}}
        Box(Modifier.fillMaxWidth().aspectRatio(.70f).clip(RoundedCornerShape(9.dp)).background(Brush.linearGradient(listOf(Color(0xff141728),Color(0xff30243d)))),contentAlignment=Alignment.Center){
            Text(e.title,Modifier.padding(10.dp),textAlign=TextAlign.Center,maxLines=4,fontSize=16.sp,lineHeight=19.sp,fontWeight=FontWeight.Bold)
            if(req!=null)AsyncImage(req,e.title,Modifier.fillMaxSize(),contentScale=ContentScale.Crop,onError={if(index<urls.size)index++})
            Score19(e,Modifier.align(Alignment.TopStart))
        }
        Column(Modifier.padding(6.dp)){
            Text(e.title,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis,color=if(focus)Color.Black else Color.White,fontSize=14.sp)
            Text(e.year+if(e.rating.isNotBlank())"    ★ "+e.rating else "",color=if(focus)Color.Black else soft13,fontSize=12.sp)
        }
    }
}
@Composable internal fun Strip13(title:String,rows:List<CinemaEntry>,select:(CinemaEntry)->Unit){
    if(rows.isEmpty())return
    Column(Modifier.fillMaxWidth().padding(top=14.dp)){
        Title13(title)
        val list23=androidx.compose.foundation.lazy.rememberLazyListState()
        Warm23(list23,rows,tv=true)
        LazyRow(state=list23,horizontalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(vertical=8.dp)){
            items(rows.size){val e=rows[it];MovieTile(e,Modifier.width(140.dp)){select(e)}}
        }
    }
}
@Composable internal fun Side13(current:String,onSelect:(String)->Unit){
    val entries=listOf("Главная" to Icons.Default.Home,"Поиск" to Icons.Default.Search,"Каталог" to Icons.Default.List,
        "Рейтинги" to Icons.Default.Star,"Моё" to Icons.Default.FavoriteBorder,"LINK" to Icons.Default.Phone,"Настройки" to Icons.Default.Settings)
    var expanded by remember{mutableStateOf(false)}
    Column(Modifier.fillMaxHeight().width(if(expanded)192.dp else 60.dp).background(Color.Black.copy(.96f))
        .onFocusChanged{expanded=it.hasFocus}.focusGroup().padding(horizontal=8.dp,vertical=25.dp),
        verticalArrangement=Arrangement.SpaceEvenly){
        for((title,icon) in entries){
            var focused by remember{mutableStateOf(false)}
            Row(Modifier.fillMaxWidth().height(43.dp).onFocusChanged{focused=it.isFocused}.clip(CircleShape)
                .background(if(focused)Prism.current else if(title==current)Prism.current.copy(.14f) else Color.Transparent)
                .clickable{onSelect(title)},verticalAlignment=Alignment.CenterVertically){
                Icon(icon,title,Modifier.padding(horizontal=11.dp).size(22.dp),tint=if(focused)Color.Black else if(title==current)Prism.current else Color.White)
                if(expanded)Text(title,fontSize=15.sp,color=if(focused)Color.Black else Color.White,fontWeight=FontWeight.Bold,maxLines=1)
            }
        }
    }
}
@Composable internal fun Clock13(){
    var time by remember{mutableStateOf(clockAt(System.currentTimeMillis()))}
    LaunchedEffect(Unit){while(isActive){delay(10000);time=clockAt(System.currentTimeMillis())}}
    Text(time,fontSize=21.sp,fontWeight=FontWeight.Black)
}
@Composable internal fun Background13(e:CinemaEntry,home:Boolean=false){
    Crossfade(e,animationSpec=tween(if(LocalOptics.current.effects)550 else 0),label="hero"){item->
        Box(Modifier.fillMaxSize()){
            var fallback by remember(item.id){mutableStateOf(false)}
            val image=if(fallback||item.backdrop.isBlank())item.poster else item.backdrop
            Box(Modifier.matchParentSize().background(Brush.linearGradient(listOf(Color.Black,Prism.current.copy(.13f),Prism.current.copy(.28f)))))
            val ctx=LocalContext.current
            val request=remember(image){coil.request.ImageRequest.Builder(ctx).data(image).size(1450,820).allowHardware(home).build()}
            var pixels by remember(image){mutableStateOf<android.graphics.Bitmap?>(null)}
            if(image.isBlank()||(home&&Gallery15.pinned>=0))Sky15(Gallery15.id,Modifier.matchParentSize()) else AsyncImage(model=request,contentDescription=null,modifier=Modifier.fillMaxHeight().fillMaxWidth(.77f).align(Alignment.TopEnd).reiPoster(item.id,pixels),alignment=BiasAlignment(0.55f,-0.43f),
                onSuccess={if(!home)pixels=(it.result.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap},
                contentScale=ContentScale.Crop,onError={if(!fallback)fallback=true})
            Box(Modifier.matchParentSize().background(Brush.horizontalGradient(0f to Color.Black,.23f to Color.Black,.46f to Color.Black.copy(.76f),.59f to Color.Black.copy(.61f),.79f to Color.Black.copy(.05f),1f to Color.Transparent))
                .background(Brush.verticalGradient(0f to Color.Black.copy(.44f),.23f to Color.Transparent,.61f to Color.Transparent,1f to Color.Black)))
            Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(Prism.current.copy(.105f),Color.Transparent))))
        }
    }
}
@Composable internal fun Mode13(index:Int,sheet:ImageBitmap,m:Modifier,select:()->Unit){
    val mood=Mood.entries.getOrNull(index)
    val color=mood?.tint?:ice
    var focus by remember{mutableStateOf(false)}
    val animate=LocalOptics.current.effects
    val scale by animateFloatAsState(if(focus)1.048f else 1f,tween(if(animate)165 else 0),label="mode")
    val phase=if(focus&&animate)rememberInfiniteTransition(label="drift").animateFloat(0f,1f,infiniteRepeatable(tween(4200,easing=LinearEasing)),label="flow") else null
    val shape=RoundedCornerShape(14.dp)
    Box(m.fillMaxHeight().zIndex(if(focus)2f else 1f).graphicsLayer{scaleX=scale;scaleY=scale}
        .onFocusChanged{focus=it.isFocused}.then(if(focus)Modifier.shadow13(color)else Modifier).clip(shape).background(ink13)
        .border(if(focus)2.5.dp else 1.dp,if(focus)Color.White else Color.White.copy(.14f),shape).clickable(onClick=select)){
        if(index==3)Collide(Modifier.matchParentSize())else NightArt(sheet,index+1,Modifier.matchParentSize())
        if(phase!=null)Canvas(Modifier.matchParentSize()){
            val t=phase.value
            repeat(45){i->
                val k=(t+(i*.618f))%1f
                val x=(i*173%97)/97f
                val angle=k*6.283f+i
                val pos=when(index){
                    0->Offset((.38f+x*.24f)*size.width,(1-k)*size.height)
                    1->Offset(x*size.width+sin(angle)*9f,(.84f-k*.8f)*size.height)
                    else->center+Offset(cos(angle)*size.height*.45f*(1-k),sin(angle)*size.height*.18f*(1-k))
                }
                drawCircle(if(i%2==0)color else Color.White,if(index==1)12.dp.toPx() else (i%2+.65f).dp.toPx(),pos,alpha=sin(k*3.141f)*if(index==1).018f else .73f)
            }
        }
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color.Transparent,Color.Black.copy(.88f)))))
        Text(mood?.title?:"DUEL",modifier=Modifier.align(Alignment.BottomStart).padding(11.dp),fontSize=if(index<2)16.sp else 20.sp,
            fontWeight=FontWeight.Black,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}
private fun Modifier.shadow13(c:Color)=this.then(Modifier.graphicsLayer{
    shadowElevation=18.dp.toPx();ambientShadowColor=c;spotShadowColor=c;shape=RoundedCornerShape(14.dp)
}).then(Modifier.background(c,RoundedCornerShape(15.dp)).padding(2.dp))
@OptIn(ExperimentalFoundationApi::class)
@Composable internal fun Spotlight(e:CinemaEntry,first:FocusRequester,title:String,roll:()->Unit,play:()->Unit,details:()->Unit,longRoll:()->Unit){
    val meta=listOf(e.rating.takeIf{it!=""}?.let{"★  "+it}.orEmpty(),e.year,e.genre.substringBefore(','),e.runtime).filter{it.isNotBlank()}.joinToString("    ·    ")
    Text(e.title,fontSize=when{e.title.length>32->29.sp;e.title.length>18->36.sp;else->48.sp},fontWeight=FontWeight.Black,lineHeight=41.sp,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.fillMaxWidth(.77f))
    Text(meta,Modifier.padding(vertical=5.dp),fontWeight=FontWeight.SemiBold,fontSize=16.sp,maxLines=1,color=Prism.current)
    val story=e.overview.takeIf{it.russian()&&it.length>40}?:listOf(e.original,e.genre).filter{it.isNotBlank()}.joinToString("   ·   ")
    if(story!="")Text(story,Modifier.fillMaxWidth(.61f),lineHeight=19.sp,maxLines=2,fontSize=15.sp,color=soft13,overflow=TextOverflow.Ellipsis)
    Spacer(Modifier.height(9.dp))
    Row(horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
        Chip13(title,Modifier.focusRequester(first),true,Icons.Default.PlayArrow,play)
        Chip13("О фильме",act=details)
        var focus by remember{mutableStateOf(false)}
        Box(Modifier.size(38.dp).onFocusChanged{focus=it.isFocused}.clip(CircleShape).background(if(focus)Prism.current else Color.Black.copy(.64f)).border(1.dp,Color.White,CircleShape).combinedClickable(onClick=roll,onLongClickLabel="Рулетка",onLongClick=longRoll),contentAlignment=Alignment.Center){Dice(if(focus)Color.Black else Color.White,Modifier.size(22.dp))}
    }
}

