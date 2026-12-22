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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import org.json.JSONObject
import org.json.JSONArray
import kotlin.math.*

internal data class ControlList(val label:String,val titles:List<String>,val current:Int){
    fun caption():String{
        val value=titles.getOrNull(current)?.trim().orEmpty()
        if(value.isBlank())return label
        return when(label){
            "Сезон","Серия"->{
                val number=value.takeWhile{it.isDigit()}
                if(number.isNotEmpty()) "$label $number" else value.take(22)
            }
            "Субтитры"->"Субтитры · "+value.take(14)
            else->value.take(20)
        }
    }
}
internal data class CinemaState(val pos:Long=0,val duration:Long=0,val playing:Boolean=false,
    val menus:List<ControlList> = emptyList(),val height:Int=0,val rate:Float=1f,val volume:Float=1f,
    val ready:Boolean=false,val ended:Boolean=false,val width:Int=0,val buffer:Int=0,
    val dropped:Int= -1,val frames:Int= -1,val bitrate:Long=0,val estimate:Long=0,
    val error:Int=0,val seeking:Boolean=false){
    fun details():List<String>{
        val summary=mutableListOf<String>()
        if(width>0&&height>0)summary.add("Видео   $width × $height")
        summary.add("Буфер   $buffer с")
        if(bitrate>0)summary.add("Битрейт   %.2f Мбит/с".format(bitrate/1e6))
        if(estimate>0)summary.add("Оценка сети   %.2f Мбит/с".format(estimate/1e6))
        if(dropped>=0&&frames>=0)summary.add("Пропущено кадров   $dropped из $frames")
        return summary
    }

    companion object{
        fun from(data:JSONObject):CinemaState?{
            val sample=PlaybackSample.read(data)?:return null
            val list=data.optJSONArray("tracks")?:JSONArray()
            val menus=(0 until min(list.length(),8)).mapNotNull{index->
                val obj=list.optJSONObject(index)?:return@mapNotNull null
                val names=obj.optJSONArray("items")?:return@mapNotNull null
                val key=obj.optString("key").takeIf{it in listOf("Звук","Сезон","Серия","Субтитры","Качество")}?:return@mapNotNull null
                ControlList(key,(0 until min(names.length(),120)).map{names.optString(it).take(42)},obj.optInt("index",-1))
            }
            return CinemaState(sample.position,sample.duration,sample.playing,menus,
                data.optInt("height").coerceIn(0,8640),data.optDouble("rate",1.0).toFloat().coerceIn(.5f,2f),
                data.optDouble("volume",1.0).toFloat().coerceIn(0f,1f),data.optInt("ready")>=2,sample.ended,
                data.optInt("width").coerceIn(0,16384),data.optInt("buffer").coerceIn(0,43200),
                data.optInt("dropped",-1),data.optInt("frames",-1),data.optLong("bitrate"),data.optLong("estimate"),
                data.optInt("error").coerceIn(0,4),data.optBoolean("seeking"))
        }
    }
}
internal fun displayTime(ms:Long):String{
    val n=ms.coerceAtLeast(0)/1000
    return (if(n>=3600)(n/3600).toString()+":" else "")+(n/60%60).toString().padStart(2,'0')+":"+(n%60).toString().padStart(2,'0')
}

@OptIn(ExperimentalFoundationApi::class)
@Composable internal fun EclipseControls(
    state:CinemaState,title:String,site:String,accent:Color,next:Boolean,
    send:(String,Number,Int)->Unit,back:()->Unit,original:()->Unit,switch:()->Unit,
    pip:()->Unit,intermission:Int,onIntermission:(Int)->Unit,remoteKey:Int=0,waitingQuality:String=""
){
    val now by rememberUpdatedState(state)
    val context=LocalContext.current as android.app.Activity
    var visible by remember{mutableStateOf(true)}
    var locked by remember{mutableStateOf(false)}
    var menu by remember{mutableStateOf("")}
    var tick by remember{mutableIntStateOf(0)}
    var preview by remember{mutableStateOf<Long?>(null)}
    var tip by remember{mutableStateOf("")}
    var sleep by remember{mutableIntStateOf(0)}
    var sleepDeadline by remember{mutableLongStateOf(0)}
    val prefs191=remember{context.getSharedPreferences("player_options",0)}
    var subSize by remember{mutableIntStateOf(prefs191.getInt("webSubSize",100))}
    var subColor by remember{mutableIntStateOf(prefs191.getInt("webSubColor",0))}
    var boost by remember{mutableStateOf(false)}
    val active by rememberUpdatedState(locked)
    fun emit(action:String,v:Number=0,group:Int=0){tick++;send(action,v,group)}
    fun seek(t:Long){emit("seek",t.coerceIn(0,now.duration))}
    fun jump(sign:Int){seek(now.pos+10000L*sign);tip=if(sign<0)"−10 с" else "+10 с"}
    LaunchedEffect(preview?.div(750L)){
        if(preview!=null)delay(85)
        send("preview",preview?:-1L,0)
    }
    fun captions191(size:Int,color:Int){
        subSize=size;subColor=color
        prefs191.edit().putInt("webSubSize",size).putInt("webSubColor",color).apply()
        emit("caption",size,color)
    }
    LaunchedEffect(remoteKey){if(remoteKey>0){visible=true;tick++}}
    LaunchedEffect(tick,state.playing,visible,menu,preview){
        if(visible&&state.playing&&menu.isBlank()&&preview==null){delay(3450);visible=false}
    }
    LaunchedEffect(tip){if(tip.isNotEmpty()){delay(980);tip=""}}
    LaunchedEffect(sleepDeadline){
        if(sleepDeadline>0){delay((sleepDeadline-android.os.SystemClock.elapsedRealtime()).coerceAtLeast(1));emit("pause");sleep=0;sleepDeadline=0;visible=true}
    }
    BackHandler(menu.isNotEmpty()||locked){menu="";locked=false;visible=true}
    @Composable fun action(t:String,click:()->Unit){
        Text(t,Modifier.clip(CircleShape).clickable(onClick=click).padding(horizontal=13.dp,vertical=12.dp),
            color=Color.White,fontWeight=FontWeight.SemiBold,fontSize=14.sp,maxLines=1)
    }
    @Composable fun jumpButton(direction:Int){
        Box(Modifier.size(51.dp).clip(CircleShape).background(Color.Black.copy(.64f))
            .border(1.dp,Color.White.copy(.36f),CircleShape).clickable{jump(direction)}
            .semantics{contentDescription=if(direction<0)"Назад 10 секунд" else "Вперёд 10 секунд"},contentAlignment=Alignment.Center){
            Text(if(direction<0)"−10" else "+10",fontSize=16.sp,fontWeight=FontWeight.Bold,color=Color.White)
        }
    }
    Box(Modifier.fillMaxSize()){
        Box(Modifier.matchParentSize().pointerInput(Unit){
            detectTapGestures(onTap={visible=!visible;tick++},onDoubleTap={if(!active){
                if(it.x in size.width*.33f..size.width*.67f){emit("fit");tip="Масштаб"}
                else jump(if(it.x<size.width/2)-1 else 1)
            }},
                onPress={
                    val previous=now.rate
                    try{val released=kotlinx.coroutines.withTimeoutOrNull(450){tryAwaitRelease()}
                        if(released==null&&!active&&now.playing){boost=true;emit("rate",2);tryAwaitRelease()}
                    }finally{if(boost){boost=false;emit("rate",previous)}}
                })
        }.pointerInput(Unit){
            var origin=Offset.Zero
            var start=0L
            var volume=1f
            var light=.5f
            var horizontal:Boolean?=null
            detectDragGestures(onDragStart={
                origin=it;start=now.pos;volume=now.volume;horizontal=null
                light=context.window.attributes.screenBrightness.takeIf{v->v>=0}?:.5f
            },onDragEnd={preview?.let{seek(it)};preview=null},onDragCancel={preview=null}){c,_->
                if(!active){
                    c.consume()
                    val diff=c.position-origin
                    if(horizontal==null)horizontal=abs(diff.x)>abs(diff.y)
                    if(horizontal==true)preview=(start+(diff.x/size.width*180000).toLong()).coerceIn(0,now.duration)
                    else if(origin.x<size.width/2){
                        val v=(light-diff.y/size.height).coerceIn(.02f,1f)
                        context.window.attributes=context.window.attributes.apply{screenBrightness=v}
                        tip="Яркость  "+(v*100).roundToInt()+"%"
                    }else{
                        val v=(volume-diff.y/size.height).coerceIn(0f,1f)
                        emit("volume",v);tip="Звук  "+(v*100).roundToInt()+"%"
                    }
                }
            }
        })
        if(visible&&locked)Box(Modifier.align(Alignment.TopEnd).padding(18.dp).background(Color.Black.copy(.7f),CircleShape)){action("Разблокировать"){locked=false;tick++}}
        androidx.compose.animation.AnimatedVisibility(visible&&!locked,enter=fadeIn(tween(160)),exit=fadeOut(tween(240))){
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(.88f),.34f to Color.Transparent,.57f to Color.Transparent,1f to Color.Black.copy(.94f)))){
                Row(Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically){
                    IconButton(onClick=back){Icon(Icons.Default.ArrowBack,"Назад",tint=Color.White)}
                    Column(Modifier.weight(1f)){
                        Text("ECLIPSE    /    "+site.uppercase(),color=accent,fontWeight=FontWeight.Bold,fontSize=10.sp,letterSpacing=2.sp)
                        Text(title,color=Color.White,fontSize=16.sp,maxLines=1,overflow=TextOverflow.Ellipsis,fontWeight=FontWeight.Bold)
                    }
                    if(!context.isTv&&Link.paired(context)!="")action(if(Mirror.live)"Стоп ТВ" else "На ТВ"){Mirror.show(context)}
                    action("Плеер сайта",original)
                    IconButton(onClick={locked=true;visible=false}){Icon(Icons.Default.Lock,"Блокировка",tint=Color.White)}
                    IconButton(onClick={menu="Настройки"}){Icon(Icons.Default.MoreVert,"Настройки",tint=Color.White)}
                }
                Row(Modifier.align(Alignment.Center),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(26.dp)){
                    jumpButton(-1)
                    IconButton(onClick={emit(if(!now.ready&&!now.playing)"start" else "toggle");visible=true},
                        modifier=Modifier.size(62.dp).background(accent,CircleShape)){
                        if(now.playing)Canvas(Modifier.size(23.dp)){for(x in listOf(.2f,.58f))drawRoundRect(Color.Black,Offset(x*size.width,0f),Size(size.width*.22f,size.height),CornerRadius(3f))}
                        else Icon(Icons.Default.PlayArrow,"Смотреть",tint=Color.Black,modifier=Modifier.size(38.dp))
                    }
                    jumpButton(1)
                }
                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal=22.dp,vertical=3.dp)){
                    Box(Modifier.fillMaxWidth().height(36.dp),contentAlignment=Alignment.Center){
                    Canvas(Modifier.fillMaxWidth().padding(horizontal=10.dp).height(18.dp)){
                        val range=state.duration.coerceAtLeast(1L).toFloat()
                        val x=size.width*((preview?:state.pos)/range).coerceIn(0f,1f)
                        val buffered=size.width*((state.pos+state.buffer*1000L)/range).coerceIn(0f,1f)
                        fun line(to:Float,c:Color)=drawLine(c,Offset(0f,center.y),Offset(to,center.y),3.dp.toPx(),StrokeCap.Round)
                        line(size.width,Color.White.copy(.34f));line(buffered,Color.White.copy(.38f));line(x,accent)
                        drawCircle(accent,if(preview!=null)8.dp.toPx() else 5.dp.toPx(),Offset(x,center.y))
                    }
                    Slider((preview?:state.pos).toFloat(),{preview=it.toLong()},valueRange=0f..state.duration.coerceAtLeast(1L).toFloat(),
                       onValueChangeFinished={preview?.let{seek(it)};preview=null},modifier=Modifier.fillMaxWidth().height(36.dp).alpha(0f),
                       colors=SliderDefaults.colors(thumbColor=accent,activeTrackColor=accent,inactiveTrackColor=Color.White.copy(.25f)))
                    }
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Text(displayTime(preview?:state.pos)+" / "+displayTime(state.duration),color=Color.White,fontSize=13.sp,modifier=Modifier.padding(start=8.dp,end=12.dp))
                        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()),verticalAlignment=Alignment.CenterVertically){
                            val resolution=state.menus.indexOfFirst{it.label=="Качество"}
                            Text((if(waitingQuality.isEmpty())"Качество" else "→ "+waitingQuality)+if(state.height>0)" · "+state.pixels192 else "",color=Color.White,fontWeight=FontWeight.SemiBold,fontSize=14.sp,maxLines=1,
                                modifier=Modifier.clip(CircleShape).combinedClickable(onClick={menu="Качество"},onLongClick={menu="Диагностика"}).padding(horizontal=13.dp,vertical=12.dp))
                            for((i,m) in state.menus.withIndex())if(i!=resolution)action(m.caption()){menu="g"+i}
                            action(state.rate.toString()+"×"){menu="Скорость"}
                        }
                        if(next)action("Источник",switch)
                    }
                }
            }
        }
        val bubble=when{boost->"Ускорение  ×2";preview!=null->displayTime(preview?:0);else->tip}
        if(bubble.isNotEmpty())Text(bubble,Modifier.align(Alignment.TopCenter).padding(top=62.dp).background(Color.Black.copy(.86f),CircleShape).padding(12.dp),color=accent)
        if(menu.isNotEmpty()){
            val group=if(menu=="Качество")state.menus.indexOfFirst{it.label=="Качество"}.takeIf{it>=0} else menu.removePrefix("g").toIntOrNull()
            val options=group?.let{state.menus.getOrNull(it)}
            Row(Modifier.fillMaxSize().background(Color.Black.copy(.46f)).clickable{menu=""},horizontalArrangement=Arrangement.End){
                Column(Modifier.fillMaxHeight().widthIn(min=242.dp,max=328.dp).background(Color(0xFD101010)).clickable{}.verticalScroll(rememberScrollState()).padding(16.dp)){
                    Text(options?.label?:menu,Modifier.padding(12.dp),color=accent,fontSize=20.sp,fontWeight=FontWeight.Bold)
                    when{
                        options!=null->{
                            if(options.label=="Качество"&&state.height>0){
                                val pixels=if(state.width>0)state.width.toString()+" × "+state.height else state.height.toString()+"p"
                                Text("Сейчас   ·   "+pixels,color=Color.White,modifier=Modifier.padding(horizontal=12.dp,vertical=6.dp),fontWeight=FontWeight.SemiBold)
                            }
                            if(options.label=="Качество"&&waitingQuality.isNotBlank())
                                Text("Запрошено · "+waitingQuality,Modifier.padding(horizontal=12.dp),color=Color.LightGray)
                            options.titles.forEachIndexed{i,t->action((if(i==state.confirmed192(options))"✓   " else "")+t){emit("track",i,group);menu=""}}
                            if(options.label=="Качество"){
                                action("Диагностика"){menu="Диагностика"}
                                action("Плеер сайта",original)
                                if(next)action("Другой источник",switch)
                            }
                            if(options.label=="Субтитры")action("Оформление субтитров"){menu="Оформление субтитров"}
                        }
                        menu=="Диагностика"->{
                            Text(site,color=Color.White,modifier=Modifier.padding(12.dp))
                            state.details().forEach{Text(it,Modifier.padding(horizontal=12.dp,vertical=7.dp),color=Color.White)}
                        }
                        menu=="Оформление субтитров"->{
                            Text("Для встроенных текстовых дорожек видео",Modifier.padding(12.dp),color=Color.White)
                            listOf(80,100,125,150,175).forEach{n->action((if(n==subSize)"✓   " else "")+"$n%"){captions191(n,subColor)}}
                            listOf("Белый","Золотой","Голубой").forEachIndexed{i,name->action((if(i==subColor)"✓   " else "")+name){captions191(subSize,i)}}
                        }
                        menu=="Качество"->{
                            Text(if(state.height>0)"Сейчас · "+state.pixels192 else "Разрешение не указано",color=Color.White,fontWeight=FontWeight.Bold,modifier=Modifier.padding(horizontal=12.dp))
                            Text("Источник не передал варианты качества. Открой настройки его плеера или выбери другой источник.",Modifier.padding(12.dp),color=Color(0xffd1d1dc),lineHeight=20.sp)
                            action("Диагностика"){menu="Диагностика"}
                            action("Открыть плеер сайта",original)
                            if(next)action("Другой источник",switch)
                        }
                        menu=="Скорость"->listOf(.5f,.75f,1f,1.25f,1.5f,2f).forEach{v->action(v.toString()+"×"){emit("rate",v);menu=""}}
                        menu=="Антракт"||menu=="Таймер сна"->listOf(0,15,30,45,60,90).forEach{m->action(if(m==0)"Отключить" else "$m мин"){
                            if(menu=="Антракт")onIntermission(m)else{sleep=m;sleepDeadline=if(m==0)0 else android.os.SystemClock.elapsedRealtime()+60000L*m};menu=""}}
                        else->{
                            val finishAt=System.currentTimeMillis()+((state.duration-state.pos)/state.rate.coerceAtLeast(.5f)).toLong()
                            Text("До титров · "+displayTime(state.duration-state.pos)+"   /   "+clockAt(finishAt),color=accent)
                            action("Диагностика"){menu="Диагностика"}
                            action("Оформление субтитров"){menu="Оформление субтитров"}
                            action("Что я пропустил?   −3 мин"){seek(now.pos-180000);menu=""}
                            action("Масштаб · заполнить / вписать"){emit("fit",0,0);menu=""}
                            action("Картинка в картинке"){visible=false;menu="";pip()}
                            action("Таймер сна"+if(sleep>0)"  ·  $sleep мин" else ""){menu="Таймер сна"}
                            action("Антракт"+if(intermission>0)"  ·  $intermission мин" else ""){menu="Антракт"}
                            if(!context.isTv&&Link.paired(context)!="")action(if(Mirror.live)"Стоп ТВ" else "На ТВ"){Mirror.show(context)}
                    action("Плеер сайта",original)
                            if(next)action("Другой источник",switch)
                        }
                    }
                    action("Готово"){menu=""}
                }
            }
        }
    }
}


@Composable internal fun CinemaLoading(title:String,tint:Color,back:()->Unit,original:()->Unit,art:String="",step:String="Подключаемся к источнику…"){
    Box(Modifier.fillMaxSize().background(Color.Black).clickable{}){
        if(art.startsWith("https://"))coil.compose.AsyncImage(model=art,contentDescription=null,modifier=Modifier.fillMaxSize(),contentScale=androidx.compose.ui.layout.ContentScale.Crop,alpha=.27f)
        Column(Modifier.align(Alignment.Center),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)){
            val rotation=if(LocalOptics.current.effects&&motionAllowed(LocalContext.current)&&Rei.enabled)
                rememberInfiniteTransition(label="loading").animateFloat(0f,360f,infiniteRepeatable(tween(3700,easing=LinearEasing)),label="ring") else null
            Box(Modifier.size(88.dp)){
                Image(painterResource(R.drawable.orbit19),null,Modifier.fillMaxSize())
                Canvas(Modifier.fillMaxSize()){rotate(rotation?.value?:0f){
                    drawArc(Color.White,-12f,85f,false,style=Stroke(1.25.dp.toPx(),cap=StrokeCap.Round))
                    drawCircle(Color.White,2.dp.toPx(),Offset(size.width,center.y))
                }}
            }
            Text("E C L I P S E",color=tint,fontSize=12.sp)
            Text(title,color=Color.White,fontSize=24.sp,fontWeight=FontWeight.Bold,maxLines=2)
            Text(step,color=Color.White,fontSize=14.sp)
        }
        IconButton(onClick=back,modifier=Modifier.align(Alignment.TopStart).padding(10.dp)){Icon(Icons.Default.ArrowBack,"Назад",tint=Color.White)}
        TextButton(onClick=original,modifier=Modifier.align(Alignment.BottomEnd).padding(14.dp)){Text("Плеер сайта")}
    }
}
