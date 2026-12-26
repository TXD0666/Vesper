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
import kotlin.math.*

internal val lavender=Color(0xFFD8BCFF)
internal val mist=Color(0xFFB8B6C5)
internal val ice=Color(0xFF92D6FF)
internal val coral=Color(0xFFFF9281)
internal val tile=RoundedCornerShape(22.dp)
internal val nightPanel=Color(0xFF111115)

@Composable internal fun Kicker(t:String,c:Color=lavender){
    Text(t,color=c,fontSize=11.sp,fontWeight=FontWeight.Bold,letterSpacing=2.sp)
}
@Composable internal fun Note(t:String){Text(t,color=mist,fontSize=13.sp,lineHeight=19.sp)}
@Composable internal fun H2(t:String){Text(t,color=Color.White,fontSize=20.sp,fontWeight=FontWeight.Bold)}
@Composable internal fun Solid(t:String,enabled:Boolean=true,tint:Color=lavender,click:()->Unit){
    Button(click,Modifier.fillMaxWidth().heightIn(min=52.dp),enabled=enabled,
        colors=ButtonDefaults.buttonColors(containerColor=tint,contentColor=Color.Black)){Text(t,fontSize=16.sp,fontWeight=FontWeight.Bold)}
}
@Composable internal fun LineChoice(label:String,value:Boolean,change:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth().clickable{change(!value)},verticalAlignment=Alignment.CenterVertically){
        Text(label,Modifier.weight(1f).padding(end=8.dp),fontSize=15.sp,lineHeight=20.sp,color=Color(0xfffaf8ff))
        Switch(value,change)
    }
}
@Composable internal fun Options(content:@Composable RowScope.()->Unit){
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(7.dp),verticalAlignment=Alignment.CenterVertically,content=content)
}
@Composable internal fun HubFrame(title:String,tag:String,close:()->Unit,body:@Composable ColumnScope.()->Unit){
    BackHandler(onBack=close)
    Column(Modifier.fillMaxSize().background(Color.Black).systemBarsPadding()){
        Row(Modifier.fillMaxWidth().padding(8.dp),verticalAlignment=Alignment.CenterVertically){
            IconButton(onClick=close){Icon(Icons.Default.ArrowBack,"Назад")}
            Kicker("VESPER   /   "+tag)
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start=19.dp,end=19.dp,bottom=28.dp),verticalArrangement=Arrangement.spacedBy(13.dp)){
            Text(title,color=Color.White,fontSize=30.sp,lineHeight=34.sp,fontWeight=FontWeight.Bold,letterSpacing=(-.7).sp)
            body()
        }
    }
}

@Composable internal fun Collide(modifier:Modifier){
    val particles=remember{val r=kotlin.random.Random(99);List(180){listOf(r.nextFloat(),r.nextFloat(),r.nextFloat())}}
    Canvas(modifier){
        val w=size.width;val h=size.height
        val middle=Offset(w*.54f,h*.5f)
        for(i in listOf(-1,1)){
            val tint=if(i==-1)Color(0xFF74BBFF) else Color(0xFFFF7252)
            val rad=h*.48f
            val core=middle+Offset(rad*i,-h*.075f*i)
            drawCircle(Brush.radialGradient(listOf(tint,tint.copy(.34f),Color.Transparent),core,rad*1.72f),rad*1.72f,core)
            drawCircle(Brush.radialGradient(0f to Color.Black,.8f to Color(0xff080811),.95f to tint.copy(.65f),1f to Color.White,center=core,radius=rad),rad,core)
            for(j in 1..4)drawCircle(tint.copy(.5f/j),rad*(1+j*.035f),core,style=Stroke(.8.dp.toPx()))
        }
        particles.forEach{(x,y,z)->
            val p=Offset(x*w,y*h)
            val col=if(x<.54f)ice else coral
            drawLine(col.copy(z*.87f),p,p+(p-middle)*(.09f*z),.25f+z*z*2f)
        }
        drawCircle(Brush.radialGradient(listOf(Color.White,lavender.copy(.6f),Color.Transparent),middle,h*.36f),h*.36f,middle)
        drawLine(Color.White,middle-Offset(-h*.13f,h*.53f),middle+Offset(-h*.13f,h*.53f),1.2.dp.toPx())
    }
}
@Composable internal fun ArenaBanner(click:()->Unit){
    Box(Modifier.fillMaxWidth().height(78.dp).clip(tile).background(Color(0xFF0D0B13)).border(1.dp,Brush.horizontalGradient(listOf(ice.copy(.5f),coral.copy(.65f))),tile).clickable(onClick=click)){
        Collide(Modifier.fillMaxHeight().fillMaxWidth(.62f).align(Alignment.CenterEnd))
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(.26f to Color(0xff0a0a11),.7f to Color.Transparent,1f to Color.Black.copy(.35f))))
        Column(Modifier.align(Alignment.CenterStart).padding(start=16.dp)){
            Text("DUEL",color=Color.White,fontSize=19.sp,fontWeight=FontWeight.Black,letterSpacing=3.sp)
            Note("Турнир фильмов")
        }
        Text("›",Modifier.align(Alignment.CenterEnd).padding(end=14.dp),fontSize=25.sp,color=Color.White)
    }
}

internal val featureGenres=listOf("Боевик","Комедия","Криминал","Мелодрама","Драма","Триллер","Ужасы","Фантастика","Приключения","Фэнтези","Детектив","Мультфильм")
@OptIn(ExperimentalLayoutApi::class,ExperimentalMaterial3Api::class)
@Composable internal fun RuleFields(rule:PickRule,change:(PickRule)->Unit){
    var full by remember{mutableStateOf(false)}
    H2("Жанры")
    Note("Нажимай для смены  ·  ✓ выбрать   × исключить   ○ любой")
    val all=(featureGenres+rule.include+rule.omit+genreNames.values).distinct()
    FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
        for(g in if(full)all else (featureGenres+rule.include+rule.omit).distinct()){
            val yes=g in rule.include;val no=g in rule.omit
            val color=when{yes->Color(0xff99f3c9);no->coral;else->mist}
            Text((if(yes)"✓  " else if(no)"×  " else "")+g,color=color,fontSize=13.sp,fontWeight=FontWeight.Medium,
                modifier=Modifier.clip(CircleShape).background(color.copy(if(yes||no).13f else .05f)).border(1.dp,color.copy(if(yes||no).56f else .15f),CircleShape)
                    .clickable{change(rule.cycle(g))}.padding(horizontal=13.dp,vertical=10.dp))
        }
        Pill(if(full)"Свернуть" else "Ещё  +",false){full=!full}
    }
    if(rule.include.size>1)LineChoice("Совпадают все выбранные жанры",rule.all){change(rule.copy(all=it))}
    val minYear=1888;val maxYear=yearNow
    val left=if(rule.from==0)minYear else rule.from.coerceIn(minYear,maxYear)
    val right=if(rule.to==0)maxYear else rule.to.coerceIn(left,maxYear)
    Row(verticalAlignment=Alignment.CenterVertically){
        H2("Год выпуска")
        Spacer(Modifier.weight(1f))
        Text(if(rule.from+rule.to==0)"Любой" else "$left — $right",color=lavender,fontWeight=FontWeight.Bold)
    }
    Options{
        Pill("Все",rule.from+rule.to==0){change(rule.copy(from=0,to=0))}
        for(y in listOf(1980,1990,2000,2010,2020,1970,1960))Pill("$y-е",rule.from==y&&rule.to==min(y+9,maxYear)){change(rule.copy(from=y,to=min(y+9,maxYear)))}
    }
    RangeSlider(value=left.toFloat()..right.toFloat(),onValueChange={r->
        change(rule.copy(from=r.start.roundToInt(),to=r.endInclusive.roundToInt()))
    },valueRange=minYear.toFloat()..maxYear.toFloat(),modifier=Modifier.height(36.dp))
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
        Pill("− 1",false){change(rule.copy(from=max(minYear,left-1)))}
        Pill("+ 1",false){change(rule.copy(from=min(right,left+1)))}
        Pill("− 1",false){change(rule.copy(to=max(left,right-1)))}
        Pill("+ 1",false){change(rule.copy(to=min(maxYear,right+1)))}
    }
    H2("Минимальный рейтинг")
    Options{for(x in listOf(0,50,60,65,70,75,80,85,90))Pill(if(x==0)"Любой" else "★ "+(x/10f),rule.rating==x){change(rule.copy(rating=x))}}
    H2("Длительность")
    Options{for(x in listOf(0,60,90,120,150,180))Pill(if(x==0)"Любая" else "До $x мин",rule.maxMinutes==x){change(rule.copy(maxMinutes=x))}}
    Options{for(x in listOf("Без сериалов","Только фильмы","Только сериалы","Всё"))Pill(x,rule.kind==x){change(rule.copy(kind=x))}}
    LineChoice("Ещё не смотрели",rule.unseen){change(rule.copy(unseen=it))}
    LineChoice("Только с прямой ссылкой",rule.direct){change(rule.copy(direct=it))}
    Note("Фильтры учитывают данные каталога. Доступность плеера проверяется перед просмотром.")
}

@Composable internal fun RuleEditor(preset:EveningPick,all:List<EveningPick>,rows:List<CinemaEntry>,seen:Set<String>,
                                 close:()->Unit,apply:(String,PickRule?)->Unit){
    var r by remember(preset){mutableStateOf(preset.rule)}
    var name by remember(preset){mutableStateOf(preset.name)}
    val count=remember(rows,r,seen){rows.count{r.accepts(it,seen)}}
    val valid=name.isNotBlank()&&(preset.name.isNotEmpty()||all.none{it.name.equals(name.trim(),true)})
    VesperSheet(preset.name.ifBlank{"Свой режим"},close,expanded=true){
        if(preset.name.isEmpty())OutlinedTextField(name,{name=it.take(30)},singleLine=true,label={Text("Название")},modifier=Modifier.fillMaxWidth())
        Row(verticalAlignment=Alignment.CenterVertically){
            Text("Подходит  ·  $count",Modifier.weight(1f),color=if(count==0)coral else lavender)
            TextButton(onClick={r=preset.mood?.let(PickRule::defaults)?:PickRule()}){Text("Сбросить")}
            Button(onClick={apply(name.trim(),r)},enabled=valid){Text("Готово")}
        }
        RuleFields(r){r=it}
        Solid("Сохранить  ·  $count",valid,preset.mood?.tint?:lavender){apply(name.trim(),r)}
        if(preset.mood==null&&preset.name.isNotEmpty())TextButton(onClick={apply(name,null)}){Text("Удалить режим",color=coral)}
    }
}

@Composable internal fun PresetRow(presets:List<EveningPick>,current:String,select:(EveningPick)->Unit){
    Options{presets.forEach{p->Pill(p.mood?.badge?:p.name,current==p.name){select(p)}}}
}
@Composable internal fun FilmCard(e:CinemaEntry,click:()->Unit){
    Row(Modifier.fillMaxWidth().clip(tile).background(nightPanel).clickable(onClick=click).padding(10.dp),verticalAlignment=Alignment.CenterVertically){
        Art(e,Modifier.size(54.dp,76.dp).clip(RoundedCornerShape(12.dp)))
        Column(Modifier.weight(1f).padding(horizontal=12.dp)){
            Text(e.title,maxLines=2,overflow=TextOverflow.Ellipsis,fontWeight=FontWeight.Bold)
            Note(listOf(e.year,e.runtime,e.genre.substringBefore(',')).filter{it.isNotBlank()}.joinToString(" · "))
        }
        Text("›",fontSize=24.sp,color=lavender)
    }
}

