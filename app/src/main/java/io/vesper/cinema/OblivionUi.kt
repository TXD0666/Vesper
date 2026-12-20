package io.vesper.cinema

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.*

internal val Mood.tint get()=when(this){
    Mood.BEER->Color(0xFFFFC374)
    Mood.VODKA->Color(0xFFABD9FF)
    Mood.OBLIVION->Color(0xFFD4B6FF)
}
private val pearl=Color(0xFFE2E0E9)
private val gray=Color(0xFFAAA8B5)
private val linen=Color.White.copy(alpha=.14f)
private val rounded=RoundedCornerShape(22.dp)

@Composable internal fun NightArt(sheet:ImageBitmap,index:Int,modifier:Modifier){
    Canvas(modifier){
        val w=sheet.width/2
        val h=sheet.height/2
        val ratio=size.width/size.height
        val width=min(w-4,((h-4)*ratio).roundToInt()).coerceAtLeast(1)
        val height=min(h-4,((w-4)/ratio).roundToInt()).coerceAtLeast(1)
        val sx=(index%2)*w+((w-width)*(if(index==0).81f else .50f)).toInt()
        val sy=(index/2)*h+((h-height)*(if(index==1).38f else if(index==3).52f else .48f)).toInt()
        drawImage(sheet,IntOffset(sx,sy),IntSize(width,height),IntOffset.Zero,IntSize(size.width.roundToInt(),size.height.roundToInt()),filterQuality=FilterQuality.Medium)
    }
}
@Composable internal fun OrbitMark(tint:Color){
    val effects=LocalOptics.current.effects
    val phase=if(effects)rememberInfiniteTransition(label="orbit").animateFloat(0f,6.283185f,
        infiniteRepeatable(tween(5400,easing=LinearEasing)),label="pulse") else null
    Canvas(Modifier.size(42.dp)){
        val v=phase?.value?:0f
        val pulse=.5f+.5f*sin(v)
        val w=size.width
        val r=w*(.182f+.009f*pulse)
        val hot=lerp(tint,Color.White,.57f)
        drawCircle(Brush.radialGradient(listOf(tint.copy(.40f),tint.copy(.23f+.15f*pulse),Color.Transparent)),w*.52f)
        rotate(-17f){
            for(i in 4 downTo 1){
                drawCircle(if(i==1)hot else tint.copy(.11f),r,style=Stroke(w*.026f*i))
                val thickness=w*.015f*i
                drawOval(if(i==1)tint else tint.copy(.18f),Offset(w*.035f,w*.423f),Size(.93f*w,.154f*w),style=Stroke(thickness))
            }
            drawCircle(Color.Black,r-w*.013f)
            val arc=Path().apply{
                moveTo(w*.035f,w*.50f)
                cubicTo(w*.24f,w*.46f,w*.34f,w*.57f,w*.52f,w*.56f)
                cubicTo(w*.68f,w*.55f,w*.74f,w*.47f,w*.965f,w*.50f)
            }
            drawPath(arc,Brush.horizontalGradient(listOf(Color.Transparent,tint,hot,tint,Color.Transparent)),style=Stroke(w*.024f))
        }
    }
}

@Composable private fun CoverImage(entry:CinemaEntry,accent:(Color)->Unit){
    val ctx=androidx.compose.ui.platform.LocalContext.current
    val urls=remember(entry){listOf(entry.backdrop,entry.poster).filter{it.startsWith("https://")}.distinct()}
    var index by remember(urls){mutableIntStateOf(0)}
    val url=urls.getOrNull(index)?:return
    val request=remember(url){coil.request.ImageRequest.Builder(ctx).data(url).size(1120,800).allowHardware(false).build()}
    val painter=coil.compose.rememberAsyncImagePainter(request)
    val state=painter.state
    LaunchedEffect(state,url){
        if(state is coil.compose.AsyncImagePainter.State.Error){index++;return@LaunchedEffect}
        val bmp=((state as? coil.compose.AsyncImagePainter.State.Success)?.result?.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap?:return@LaunchedEffect
        val palette=IntArray(576){i->bmp.getPixel((2*(i%24)+1)*bmp.width/48,(2*(i/24)+1)*bmp.height/48)}
        accent(Color(posterAccent(palette)))
    }
    val poster=url==entry.poster&&url!=entry.backdrop
    if(window16().tablet){
        Box(Modifier.fillMaxSize()){
            Image(painter,null,Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(.77f).graphicsLayer{alpha=if(poster).32f else 1f},contentScale=ContentScale.Crop)
            Box(Modifier.matchParentSize().background(Brush.horizontalGradient(0f to Color.Black,.23f to Color.Black,.62f to Color.Transparent)))
            if(poster)Image(painter,entry.title,Modifier.align(Alignment.CenterEnd).padding(end=72.dp).fillMaxHeight(.94f).aspectRatio(.68f).clip(RoundedCornerShape(18.dp)),contentScale=ContentScale.Crop)
        }
        return
    }
    Box(Modifier.fillMaxWidth().fillMaxHeight(.85f)){
        if(poster){
            Image(painter,null,Modifier.matchParentSize().graphicsLayer{alpha=.32f;scaleX=1.28f;scaleY=1.28f},contentScale=ContentScale.Crop)
            Image(painter,entry.title,Modifier.align(Alignment.TopCenter).padding(top=18.dp).fillMaxHeight(.96f).aspectRatio(.70f)
                .clip(RoundedCornerShape(16.dp)),contentScale=ContentScale.Crop)
        }else Image(painter,entry.title,Modifier.matchParentSize(),contentScale=ContentScale.Crop)
    }
}
@Composable internal fun Dice(color:Color,modifier:Modifier=Modifier){
    Canvas(modifier.rotate(-14f)){
        val w=size.width
        drawRoundRect(color,Offset(.07f*w,.07f*w),Size(w*.86f,w*.86f),CornerRadius(.22f*w),style=Stroke(w*.085f))
        for(i in 0..4){
            val x=if(i==4).5f else if(i%2==0).30f else .70f
            val y=if(i==4).5f else if(i<2).30f else .70f
            drawCircle(color,w*.066f,Offset(x*w,y*w))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable internal fun EveningHome(
    mood:Mood,film:CinemaEntry,rolling:Boolean,returning:Boolean,
    change:(Mood)->Unit,roll:()->Unit,details:()->Unit,recall:()->Unit,search:()->Unit,
    chosen:EveningPick,presets:List<EveningPick>,edit:(EveningPick)->Unit,select:(EveningPick)->Unit,
    go:(String)->Unit,start:()->Unit,available:Boolean,preview:String,longRoll:()->Unit
){
    val sheet=ImageBitmap.imageResource(R.drawable.nocturne)
    val context14=androidx.compose.ui.platform.LocalContext.current
    val link14=remember(Link.revision){Link.paired(context14)}
    var showTv by remember{mutableStateOf(false)}
    if(showTv)VesperSheet("CONNECT   /   TV",{showTv=false},true){
        if(link14==""){
            Text("Открой LINK на телевизоре и нажми «Включить LINK». Отсканируй личный QR камерой телефона и выбери «Связать с приложением VESPER».")
            Text("Оба устройства должны быть в одной доверенной сети Wi-Fi. При VPN разреши доступ к локальной сети.",color=lavender)
        }else ConnectPanel14(link14)
    }
    val config=LocalConfiguration.current
    val win=window16()
    val height=config.screenHeightDp
    val small=config.screenWidthDp<365
    var artTint by remember(film.id){mutableStateOf(mood.tint)}
    val accent by animateColorAsState(if(LocalOptics.current.effects)artTint else Color.White,tween(520),label="evening")
    val haptic=LocalHapticFeedback.current
    val heroHeight=if(win.tablet)(height*.41f).coerceIn(286f,440f).dp else (height*.435f).coerceIn(308f,448f).dp
    val bannerHeight=(height*.094f).coerceIn(70f,102f).dp
    val edge=if(small)16.dp else 20.dp
    Column(Modifier.fillMaxWidth()){
        Box(Modifier.fillMaxWidth().heightIn(min=heroHeight).pointerInput(film.id,rolling,available){
            var total=0f
            detectHorizontalDragGestures(onDragStart={total=0f},onDragEnd={if(abs(total)>size.width*.18f&&!rolling)roll()}){_,dx->total+=dx}
        }){
            Crossfade(film,modifier=Modifier.matchParentSize().clip(RectangleShape),animationSpec=tween(390),label="cover"){entry->
                Box(Modifier.fillMaxSize()){
                    Box(Modifier.matchParentSize().background(Brush.radialGradient(listOf(mood.tint.copy(.24f),Color.Black))))
                    Canvas(Modifier.matchParentSize()){
                        val seed=entry.id.hashCode().and(255)
                        val w=size.width;val h=size.height
                        repeat(90){i->
                            val x=(i*173+seed)%101/101f
                            val y=(i*i+17*i+seed)%103/103f
                            drawCircle(Color.White,(i%3+1)*.34f.dp.toPx(),Offset(x*w,y*h),alpha=.16f+(i%7)*.07f)
                        }
                        repeat(64){i->
                            val a=i/64f
                            val ribbon=Path().apply{
                                moveTo(0f,h*(.50f+a*.23f))
                                cubicTo(w*.27f,h*(.18f+a*.15f),w*.63f,h*(.64f-.22f*a),w,h*(.06f+a*.27f))
                            }
                            drawPath(ribbon,Brush.horizontalGradient(listOf(Color.Transparent,accent,Color.White,accent)),alpha=.035f+a*.15f,style=Stroke(1.1.dp.toPx()))
                        }
                    }
                    if(Gallery15.pinned>=0||entry.poster.isBlank()&&entry.backdrop.isBlank())Sky15(Gallery15.id,Modifier.matchParentSize()) else CoverImage(entry){if(entry.id==film.id)artTint=it}
                    Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to Color.Black.copy(.60f),.2f to Color.Transparent,.39f to Color.Black.copy(.06f),.64f to Color.Black.copy(.78f),.845f to Color.Black,1f to Color.Black)))
                    Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(Color.Black.copy(.38f),Color.Transparent))))
                }
            }

            Row(Modifier.fillMaxWidth().padding(start=edge,end=10.dp,top=6.dp),verticalAlignment=Alignment.CenterVertically){
                Row(Modifier.weight(1f).combinedClickable(onClick={go("LOUNGE")},onLongClick={go("CHAOS")}),verticalAlignment=Alignment.CenterVertically){Venus15(accent,Modifier.width(145.dp))}
                IconButton(onClick={showTv=true},modifier=Modifier.semantics{contentDescription="Подключить телевизор"}){
                    Canvas(Modifier.size(23.dp,19.dp)){
                        val color=if(link14!="")accent else Color.White
                        drawRoundRect(color,Offset(0f,1.dp.toPx()),Size(size.width,size.height*.74f),CornerRadius(3.dp.toPx()),style=Stroke(1.7.dp.toPx()))
                        drawLine(color,Offset(size.width*.28f,size.height),Offset(size.width*.72f,size.height),1.7.dp.toPx())
                    }
                }
                IconButton(onClick=search){Icon(Icons.Default.Search,"Поиск",Modifier.size(26.dp))}
            }
            Column(Modifier.align(Alignment.BottomStart).widthIn(max=if(win.tablet)510.dp else androidx.compose.ui.unit.Dp.Infinity).fillMaxWidth().padding(horizontal=edge).padding(top=120.dp,bottom=5.dp)){
                Row(verticalAlignment=Alignment.CenterVertically){
                    Dice(accent,Modifier.size(16.dp))
                    Text((chosen.mood?.badge?:chosen.name).uppercase(),maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(start=9.dp),letterSpacing=2.sp,fontSize=11.sp,fontWeight=FontWeight.Bold,color=accent)
                    if(available&&film.rating.isNotBlank()){
                        Text("   ★  "+film.rating,Modifier.padding(start=8.dp),fontSize=13.sp,fontWeight=FontWeight.Bold,color=accent)
                    }
                    if(available&&preview.isNotEmpty()){
                        Spacer(Modifier.weight(1f))
                        Text(preview,Modifier.background(Color.Black.copy(.66f),CircleShape).padding(horizontal=9.dp,vertical=4.dp),
                            color=pearl,fontSize=11.sp,maxLines=1)
                    }
                }
                Text(if(available)film.title else "Нет совпадений",Modifier.padding(top=6.dp).clickable(enabled=available,onClick=details),fontSize=if(film.title.length>20)26.sp else if(small)30.sp else 34.sp,
                    lineHeight=36.sp,maxLines=2,overflow=TextOverflow.Ellipsis,fontWeight=FontWeight.Bold,letterSpacing=(-.8).sp)
                Text(if(!available)"Измени фильтры этого режима" else listOf(film.year,film.genre.substringBefore(',').ifBlank{film.kind},film.runtime).filter{it.isNotBlank()}.joinToString("   ·   "),
                    Modifier.padding(top=5.dp),fontSize=13.sp,color=pearl,maxLines=1,overflow=TextOverflow.Ellipsis)
                Row(Modifier.fillMaxWidth().padding(top=16.dp),horizontalArrangement=Arrangement.spacedBy(9.dp)){
                    Button(onClick={if(available)start() else edit(chosen)},enabled=!rolling,modifier=Modifier.weight(1.15f).heightIn(min=48.dp),
                        colors=ButtonDefaults.buttonColors(containerColor=accent,contentColor=Color.Black),shape=CircleShape,contentPadding=PaddingValues(horizontal=7.dp,vertical=10.dp)){
                        Icon(if(available)Icons.Default.PlayArrow else Icons.Default.Settings,null,Modifier.size(19.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if(rolling)"Выбираю…" else if(available)"Смотреть" else "Фильтры",fontSize=if(small)12.sp else 13.sp,fontWeight=FontWeight.Bold)
                    }
                    OutlinedButton(onClick=details,enabled=available&&!rolling,modifier=Modifier.weight(1f).heightIn(min=48.dp),shape=CircleShape,border=BorderStroke(1.dp,Color.White.copy(.36f)),
                        colors=ButtonDefaults.outlinedButtonColors(contentColor=Color.White,containerColor=Color.White.copy(.065f)),contentPadding=PaddingValues(horizontal=5.dp,vertical=9.dp)){
                        Text("О фильме",fontSize=13.sp)
                    }
                    Box(contentAlignment=Alignment.Center,modifier=Modifier.size(48.dp).clip(CircleShape).background(accent.copy(.15f)).border(1.dp,accent.copy(.38f),CircleShape).combinedClickable(enabled=!rolling,onLongClickLabel="Рулетка",onLongClick=longRoll,onClick=roll).semantics{contentDescription="Случайный фильм"}){
                        Dice(accent,Modifier.size(22.dp))
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal=edge)){
            Text("Как проходит вечер?",Modifier.padding(top=18.dp,bottom=13.dp),fontSize=22.sp,letterSpacing=(-.45).sp,fontWeight=FontWeight.Bold)
            if(win.tablet){
                val tall=if(win.modes==4)(win.space/7).coerceIn(126,185).dp else 116.dp
                (0..3).toList().chunked(win.modes).forEach{group->
                    Row(Modifier.fillMaxWidth().padding(bottom=10.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        group.forEach{idx->
                            val mode=Mood.entries.getOrNull(idx)
                            val tint=mode?.tint?:accent
                            val preset=presets.firstOrNull{mode!=null&&it.mood==mode}
                            val active=mode!=null&&chosen.mood==mode
                            Box(Modifier.weight(1f).height(tall).clip(rounded).background(Color(0xff100f16))
                                .border(if(active)2.dp else 1.dp,tint.copy(if(active).95f else .38f),rounded)
                                .combinedClickable(onClick={if(mode==null)go("DUEL") else change(mode)},onLongClick={if(preset!=null)edit(preset) else go("DUEL")})){
                                if(mode==null)Collide(Modifier.matchParentSize())
                                else NightArt(sheet,idx+1,Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(.77f))
                                Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(Color.Black,Color.Transparent)))
                                    .background(Brush.verticalGradient(listOf(Color.Transparent,Color.Black.copy(.74f)))))
                                Text(mode?.title?:"DUEL",Modifier.align(Alignment.BottomStart).padding(14.dp),color=if(mode==Mood.OBLIVION)tint else Color.White,
                                    fontSize=17.sp,lineHeight=20.sp,fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis)
                                if(preset!=null)IconButton(onClick={edit(preset)},modifier=Modifier.align(Alignment.TopEnd).size(48.dp)){
                                    Icon(Icons.Default.Settings,"Фильтры "+preset.name,Modifier.background(Color.Black.copy(.68f),CircleShape).padding(7.dp).size(18.dp),tint=tint)
                                }
                            }
                        }
                    }
                }
            }else{
            Mood.entries.forEach{item->
                val active=chosen.mood==item
                val profile=presets.first{it.mood==item}
                val glow=item.tint
                Box(Modifier.fillMaxWidth().height(bannerHeight).drawBehind{
                    if(active)drawRoundRect(Brush.radialGradient(listOf(glow.copy(.24f),Color.Transparent),center=Offset(size.width*.72f,size.height*.52f),radius=size.width*.47f),
                        topLeft=Offset(-18f,-26f),size=Size(size.width+36f,size.height+52f),cornerRadius=CornerRadius(74f))
                }.clip(rounded).background(Color(0xFF070708))
                    .border(if(active)1.3.dp else 1.dp,if(active)glow.copy(.88f) else glow.copy(.28f),rounded)
                    .semantics{selected=active}.combinedClickable(role=Role.RadioButton,onLongClick={edit(profile)}){
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove);change(item)
                    }){
                    NightArt(sheet,item.ordinal+1,Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(.54f))
                    Box(Modifier.matchParentSize().background(Brush.horizontalGradient(0f to glow.copy(if(active).16f else .052f),.25f to Color(0xFF080809),.45f to Color(0xFF080809),.66f to Color.Black.copy(.18f),.86f to Color.Transparent,1f to Color.Black.copy(.45f))))
                    Row(Modifier.align(Alignment.CenterStart).padding(start=16.dp,end=12.dp).fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                        Column(Modifier.weight(.67f)){
                            Text(item.title,color=if(item==Mood.OBLIVION)glow else Color.White,fontWeight=FontWeight.Bold,
                                fontSize=if(small)15.sp else 17.sp,letterSpacing=if(item==Mood.OBLIVION)2.2.sp else (-.25).sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                            Text(if(profile.rule!=PickRule.defaults(item))profile.rule.summary else when(item){Mood.BEER->"Комедии и экшен";Mood.VODKA->"Больше экшена";Mood.OBLIVION->"За гранью реальности"},
                                color=if(active)glow else Color.White.copy(.69f),fontSize=11.sp,modifier=Modifier.padding(top=2.dp),maxLines=1,overflow=TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.weight(.17f))
                        IconButton(onClick={edit(profile)},modifier=Modifier.size(44.dp).clip(CircleShape).background(Color.Black.copy(.50f))){
                            Canvas(Modifier.size(19.dp).semantics{contentDescription="Фильтры "+item.title}){
                                for(k in 1..3){
                                    val y=size.height*k/4f
                                    drawLine(glow,Offset(0f,y),Offset(size.width,y),1.35.dp.toPx())
                                    drawCircle(glow,2.4.dp.toPx(),Offset(size.width*(if(k==2).68f else .31f),y))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(9.dp))
            }
            ArenaBanner{go("DUEL")}
            }
            Spacer(Modifier.height(10.dp))
            ChartLink{go("CHARTS")}
            Spacer(Modifier.height(10.dp))
            Options{
                Pill("ARCHIVE · На вечер",false){go("LOUNGE")}
                Pill("Наугад",chosen.name=="Наугад"){go("INFINITY")}
                for(p in presets.filter{it.mood==null}){
                    Pill(p.name,p==chosen){if(p==chosen)edit(p) else select(p)}
                }
                Pill("INCOGNITO",false){go("BLIND14")}
                Pill("ORACLE",false){go("ORACLE")}
                Pill("План вечера",false){go("План")}
                Pill("＋ Свой режим",false){edit(EveningPick("",PickRule()))}
            }
            Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clip(CircleShape).clickable(onClick=recall),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center){
                Canvas(Modifier.size(19.dp)){
                    val w=size.width
                    repeat(2){i->
                        val x=i*.43f*w
                        drawPath(Path().apply{moveTo(x+.5f*w,w*.18f);lineTo(x+.07f*w,w*.5f);lineTo(x+.5f*w,w*.82f);close()},accent)
                    }
                }
                Text("Вспомнить прошлое",Modifier.padding(start=9.dp),fontWeight=FontWeight.Medium,color=pearl,fontSize=14.sp)
            }
            if(returning)Text("С возвращением. Нам есть что тебе рассказать.",color=accent,fontSize=13.sp,modifier=Modifier.clickable(onClick=recall).padding(bottom=12.dp))

        }
    }
}

@Composable internal fun FilterSheet(filter:ShelfFilter,apply:(ShelfFilter)->Unit,close:()->Unit){
    var f by remember(filter){mutableStateOf(filter)}
    VesperSheet("Подобрать кино",close){
        Text("Что смотрим",color=gray)
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(7.dp)){
            for(v in listOf("Все","Фильм","Сериал","Мультфильм"))Pill(v,f.kind==v){f=f.copy(kind=v)}
        }
        Text("Порядок",color=gray)
        val sorting=listOf("По популярности","По рейтингу","Сначала новые","Сначала старые","Сначала короткие","По названию")
        sorting.chunked(2).forEach{pair->
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){pair.forEach{v->Pill(v,f.sort==v){f=f.copy(sort=v)}}}
        }
        Text("Годы выхода",color=gray)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            for(index in 0..1)OutlinedTextField(if(index==0)f.from else f.to,{text->
                val year=text.filter(Char::isDigit).take(4)
                f=if(index==0)f.copy(from=year) else f.copy(to=year)
            },Modifier.weight(1f),shape=rounded,label={Text(if(index==0)"От" else "До")},singleLine=true,
                keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
        }
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            listOf(1990,2000,2010,2020).forEach{y->Pill(y.toString()+"-е",f.from==y.toString()&&f.to==(y+9).toString()){f=f.copy(from=y.toString(),to=(y+9).toString())}}
        }
        Row(verticalAlignment=Alignment.CenterVertically){Text("С прямой видеоссылкой",Modifier.weight(1f));Switch(f.playable,{f=f.copy(playable=it)})}
        Row(verticalAlignment=Alignment.CenterVertically){Text("Ещё не смотрели",Modifier.weight(1f));Switch(f.unwatched,{f=f.copy(unwatched=it)})}
        val valid=listOf(f.from,f.to).all{it.isBlank()||it.length==4&&it>="1888"}&&(f.from.isBlank()||f.to.isBlank()||f.from<=f.to)
        if(!valid)Text("Проверь годы и порядок дат",color=Color(0xFFFF9E9E))
        Row(verticalAlignment=Alignment.CenterVertically){
            TextButton(onClick={apply(ShelfFilter())}){Text("Сбросить")}
            Button(onClick={apply(f)},modifier=Modifier.weight(1f),enabled=valid){Text("Показать")}
        }
    }
}

@Composable internal fun EveningHistory(
    sessions:List<Session>,films:List<Film>,goBack:()->Unit,clear:()->Unit,open:(Film,String,Boolean)->Unit
){
    var ask by remember{mutableStateOf(false)}
    var selected by remember{mutableStateOf<Session?>(null)}
    val groups=remember(sessions){sessions.groupBy{it.evening}}
    val locale=remember{Locale("ru","RU")}
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(start=18.dp,end=18.dp,top=10.dp,bottom=32.dp)){
        item{
            Row(verticalAlignment=Alignment.CenterVertically){
                IconButton(onClick=goBack){Icon(Icons.Default.ArrowBack,"Назад")}
                Text("VESPER   /   ПАМЯТЬ",Modifier.weight(1f),letterSpacing=2.sp,fontSize=11.sp,color=Mood.OBLIVION.tint)
                if(sessions.isNotEmpty())IconButton(onClick={ask=true}){Icon(Icons.Default.Delete,"Удалить улики")}
            }
            Text("Вспомнить прошлое",fontSize=28.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(vertical=12.dp))
            if(sessions.isEmpty())Text("Здесь появится время первого кадра каждого сеанса в плеере VESPER. Вечер заканчивается в 06:00.",color=gray)
        }
        for((date,entries) in groups){
            val rows=entries.sortedBy{it.start}
            val modes=rows.mapNotNull{it.category}.distinct()
            item(key=date){
                val title=SimpleDateFormat("d MMMM yyyy",locale).format(SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).parse(date)!!)
                Text(title,Modifier.padding(top=20.dp,bottom=9.dp),fontSize=18.sp,fontWeight=FontWeight.SemiBold)
                val accent=rows.last().category?.tint?:pearl
                Column(Modifier.fillMaxWidth().clip(rounded).background(Brush.linearGradient(listOf(accent.copy(.17f),Color(0xFF0D0C10))))
                    .border(1.dp,accent.copy(.24f),rounded).padding(17.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    Text("BLACKOUT  /  ОТЧЁТ",fontSize=10.sp,color=accent,letterSpacing=2.sp)
                    Text(when{
                        modes.size==3->"От пива до астрала за один вечер."
                        Mood.OBLIVION in modes->"Вы вошли в астрал."
                        Mood.VODKA in modes->"Градус сюжета повышался."
                        Mood.BEER in modes->"Всё начиналось культурно."
                        else->"Ваш киновечер"
                    },fontWeight=FontWeight.Bold,fontSize=20.sp)
                    Text("Сеансов "+rows.size+"   ·   До титров "+rows.count{it.finished}+"   ·   "+span(rows.sumOf{it.watched}),fontSize=13.sp,color=pearl)
                    if(modes.isNotEmpty())Text(modes.joinToString("   →   "){it.badge},fontSize=12.sp,color=accent)
                }
            }
            itemsIndexed(rows,key={_,s->s.uid}){i,row->
                val color=row.category?.tint?:pearl
                val exists=films.any{it.id==row.filmId}
                Row(Modifier.fillMaxWidth().clickable(enabled=exists){selected=row}.padding(vertical=16.dp)){
                    Text(row.time,color=color,fontSize=15.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.width(58.dp))
                    Column(Modifier.weight(1f)){
                        Text(row.title,fontSize=17.sp,fontWeight=FontWeight.SemiBold)
                        Text(listOfNotNull(row.category?.badge,span(row.watched),if(row.duration>0)row.progress.toString()+"%" else null).joinToString("  ·  "),color=gray,fontSize=12.sp)
                        Text(commentary(row,rows.take(i)),color=color,fontSize=13.sp,modifier=Modifier.padding(top=6.dp))
                        if(!exists)Text("Удалено из медиатеки",fontSize=12.sp,color=gray)
                    }
                    if(exists)Text("›",color=gray,fontSize=22.sp)
                }
                HorizontalDivider(color=linen)
            }
        }
        if(sessions.isNotEmpty())item{TextButton(onClick={ask=true},modifier=Modifier.fillMaxWidth().padding(top=18.dp)){Text("Удалить улики")}}
    }
    selected?.let{s->films.firstOrNull{it.id==s.filmId}?.let{file->
        VesperSheet(file.title,{selected=null}){
            if(resumeEligible(file.position,file.duration))Button(onClick={selected=null;open(file,s.mood,false)},modifier=Modifier.fillMaxWidth()){Text("Продолжить с "+span(file.position))}
            if(file.position>300000)OutlinedButton(onClick={selected=null;open(file.copy(position=file.position-300000),s.mood,false)},modifier=Modifier.fillMaxWidth()){Text("Вернуться на пять минут")}
            OutlinedButton(onClick={selected=null;open(file,s.mood,true)},modifier=Modifier.fillMaxWidth()){Text("Смотреть с начала")}
        }
    }}
    if(ask)AlertDialog(onDismissRequest={ask=false},title={Text("Удалить улики?")},
        text={Text("Все вечера, история просмотра и позиции воспроизведения будут удалены с этого устройства. Фильмы, избранное и список просмотра сохранятся.")},
        confirmButton={TextButton(onClick={ask=false;clear()}){Text("Удалить")}},
        dismissButton={TextButton(onClick={ask=false}){Text("Отмена")}})
}
