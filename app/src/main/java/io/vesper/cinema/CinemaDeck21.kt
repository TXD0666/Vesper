package io.vesper.cinema

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

internal val ember21=Color(0xFFFFA978)
internal val tvActions21=listOf("play","Звук","Субтитры","Качество","Источник","Ещё")

/** One shared strip. With the strip closed, left/right remain immediate seek keys. */
internal fun actions22(series:Boolean)=if(series)tvActions21.toMutableList().apply{add(1,"Серии")}else tvActions21
internal class DeckKeys21 {
    var series=false
    private val actions get()=actions22(series)
    var selected by mutableIntStateOf(-1)
        private set
    fun close(){selected=-1}
    fun key(code:Int,repeated:Boolean,run:(String)->Unit):Boolean{
        if(selected<0){
            if(code!=20)return false
            selected=0
            return true
        }
        when(code){
            4,19->close()
            20->Unit
            21->selected=(selected-1).coerceAtLeast(0)
            22->selected=(selected+1).coerceAtMost(actions.lastIndex)
            23,66->if(!repeated){val name=actions.getOrElse(selected){"play"};close();run(name)}
            else->return false
        }
        return true
    }
}

@Composable private fun Symbol21(name:String,ink:Color,side:Int){
    Box(Modifier.size(side.dp),contentAlignment=Alignment.Center){
        Canvas(Modifier.fillMaxSize()){
            val u=size.minDimension/24f
            val pen=Stroke(width=1.65f*u,cap=StrokeCap.Round,join=StrokeJoin.Round)
            fun pt(x:Int,y:Int)=Offset(x*u,y*u)
            fun line(x:Int,y:Int,a:Int,b:Int)=drawLine(ink,pt(x,y),pt(a,b),pen.width,StrokeCap.Round)
            fun rect(x:Int,y:Int,w:Int,h:Int)=drawRoundRect(ink,pt(x,y),Size(w*u,h*u),CornerRadius(2*u),style=pen)
            when(name){
                "play"->drawPath(Path().apply{moveTo(6*u,3*u);lineTo(21*u,12*u);lineTo(6*u,21*u);close()},ink)
                "pause"->for(i in listOf(5,14))drawRoundRect(ink,pt(i,3),Size(5*u,18*u),CornerRadius(u))
                "back"->{line(3,12,21,12);line(3,12,11,4);line(3,12,11,20)}
                "prev","next"->scale(if(name=="prev")1f else -1f,1f){
                    drawArc(ink,-94f,306f,false,Offset(2*u,3*u),Size(20*u,20*u),style=Stroke(u*1.35f,cap=StrokeCap.Round))
                    line(12,3,15,1);line(12,3,15,5)
                }
                "Звук"->{
                    drawPath(Path().apply{moveTo(2*u,9*u);lineTo(6*u,9*u);lineTo(11*u,5*u);lineTo(11*u,19*u);lineTo(6*u,15*u);lineTo(2*u,15*u);close()},ink,style=pen)
                    for(r in listOf(6,10))drawArc(ink,-43f,86f,false,pt(11-r,12-r),Size(2*r*u,2*r*u),style=pen)
                }
                "Субтитры"->{rect(2,4,20,16);line(6,11,8,11);line(11,11,18,11);line(6,15,13,15);line(16,15,18,15)}
                "Серии"->{rect(2,9,20,12);line(5,6,19,6);line(8,3,16,3);drawPath(Path().apply{moveTo(10*u,12*u);lineTo(15*u,15*u);lineTo(10*u,18*u);close()},ink)}
                "speed"->{
                    drawArc(ink,140f,260f,false,pt(2,3),Size(20*u,20*u),style=pen)
                    line(12,13,17,8);drawCircle(ink,2*u,pt(12,13))
                    line(5,13,6,13);line(7,8,8,9);line(12,6,12,7);line(18,13,19,13)
                }
                "Качество"->{rect(2,4,20,15);line(9,22,15,22)}
                "Источник"->{for(y in listOf(6,12,18)){line(8,y,21,y);drawCircle(ink,u*1.4f,pt(3,y))}}
                "fit"->for(i in listOf(1,-1))for(j in listOf(1,-1)){
                    line(12+9*i,12+8*j,12+4*i,12+8*j);line(12+9*i,12+8*j,12+9*i,12+3*j)}
                "tv"->{rect(2,4,20,14);line(9,21,15,21)}
                "lock"->{rect(5,10,14,11);drawArc(ink,180f,180f,false,pt(8,3),Size(8*u,10*u),style=pen);line(8,8,8,10);line(16,8,16,10);line(12,14,12,16)}
                else->for(x in listOf(5,12,19))drawCircle(ink,1.8f*u,pt(x,12))
            }
        }
        val mark=when(name){"prev","next"->"10";else->""}
        if(mark.isNotEmpty())Text(mark,Modifier.offset(y=if(mark=="10")1.dp else 0.dp),color=ink,fontSize=(side*.36f).sp,lineHeight=(side*.4f).sp,fontWeight=FontWeight.Bold,maxLines=1)
    }
}

@Composable internal fun CinemaDeck21(
    s:CinemaState,title:String,tv:Boolean,focus:Int,cast:Boolean,source:Boolean,
    extras:List<String>,waiting:String,preview:Long?,drag:(Long?)->Unit,perform:(String)->Unit
){
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(
        0f to Color.Black.copy(.83f),.31f to Color.Black.copy(.08f),.55f to Color.Black.copy(.08f),1f to Color.Black.copy(.94f)
    )).displayCutoutPadding()){
        val big=maxWidth>=900.dp&&maxHeight>=490.dp
        val shortScreen=maxHeight<235.dp
        val compact=maxWidth<630.dp
        val side=if(tv)36.dp else if(big)32.dp else 16.dp
        val fg=Color.White
        val scale=if(big||tv)17 else 14
        val shadow=Shadow(Color.Black,Offset(0f,1.5f),5f)
        val serial="Серии" in extras
        val badge=if(waiting.isBlank())s.badge22() else ""
        val quality=if(waiting.isNotBlank())"Запрошено "+qualityName22(waiting) else "Качество"
        @Composable fun button(id:String,caption:String="",index:Int=-1,large:Int=0){
            val on=tv&&index>=0&&index==focus
            val ink=if(on)Color.Black else fg
            val graphic=if(id=="play"&&s.playing)"pause" else id
            val description=when(graphic){
                "play"->"Смотреть";"pause"->"Пауза";"prev"->"Назад 10 секунд";"next"->"Вперёд 10 секунд"
                "back"->"Назад";"lock"->"Блокировка";"fit"->"Масштаб";"tv"->"На ТВ";"speed"->"Скорость";else->id
            }
            val target=if(large>0)(large+22).dp else 48.dp
            Row(Modifier.height(target).widthIn(min=target)
                .clip(CircleShape).background(if(on)fg else if(large>0)Color.Black.copy(.36f) else Color.Transparent)
                .clickable{perform(id)}.semantics{contentDescription=description}
                .padding(horizontal=if(large>0)9.dp else if(tv)15.dp else if(compact)7.dp else 11.dp),
                horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
                if(id=="Качество"&&badge.isNotEmpty()){
                    Text(badge,Modifier.border(1.5.dp,ink,RoundedCornerShape(4.dp)).padding(horizontal=4.dp,vertical=1.dp),
                        fontSize=if(big||tv)13.sp else 11.sp,lineHeight=15.sp,color=ink,fontWeight=FontWeight.Bold,maxLines=1)
                }else if(id !in extras||id=="Серии")Symbol21(graphic,ink,if(large>0)large else if(tv||big)25 else 22)
                if(caption.isNotEmpty()){
                    if(id !in extras||id=="Серии")Spacer(Modifier.width(7.dp))
                    Text(caption,fontSize=scale.sp,color=ink,maxLines=1,fontWeight=FontWeight.SemiBold,style=LocalTextStyle.current.copy(shadow=if(on)null else shadow))
                }
            }
        }
        if(tv){
            Column(Modifier.align(Alignment.TopStart).padding(horizontal=side,vertical=28.dp)){
                Text("VESPER",color=fg,fontWeight=FontWeight.Bold,letterSpacing=5.sp,fontSize=13.sp)
                Text(title,color=fg,fontWeight=FontWeight.Bold,fontSize=31.sp,lineHeight=39.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
            }
        }else{
            Row(Modifier.fillMaxWidth().padding(horizontal=side-8.dp,vertical=if(big)12.dp else 3.dp),verticalAlignment=Alignment.CenterVertically){
                button("back")
                Text(title,Modifier.weight(1f).padding(horizontal=6.dp),color=fg,fontWeight=FontWeight.SemiBold,fontSize=if(big)23.sp else 18.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                if(cast)button("tv")
                button("lock");button("Ещё")
            }
            if(maxHeight>=235.dp)Row(Modifier.align(Alignment.Center).offset(y=(-10).dp),
                horizontalArrangement=Arrangement.spacedBy(if(big)46.dp else 24.dp),verticalAlignment=Alignment.CenterVertically){
                button("prev",large=if(big)43 else 34)
                button("play",large=if(big)52 else 42)
                button("next",large=if(big)43 else 34)
            }
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal=side,vertical=if(tv)22.dp else if(big)10.dp else 3.dp)){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                @Composable fun stamp(text:String)=Text(text,Modifier.background(Color.Black.copy(.5f),CircleShape).padding(horizontal=5.dp,vertical=2.dp),color=fg,fontWeight=FontWeight.SemiBold,fontSize=scale.sp,style=LocalTextStyle.current.copy(shadow=shadow))
                stamp(displayTime(preview?:s.pos))
                val range=s.duration.coerceAtLeast(1L).toFloat()
                Box(Modifier.weight(1f).height(38.dp).padding(horizontal=6.dp),contentAlignment=Alignment.Center){
                    Canvas(Modifier.fillMaxWidth().padding(horizontal=10.dp).height(18.dp)){
                        val x=size.width*((preview?:s.pos)/range).coerceIn(0f,1f)
                        fun line(to:Float,c:Color)=drawLine(c,Offset(0f,center.y),Offset(to,center.y),3.dp.toPx(),StrokeCap.Round)
                        line(size.width,fg.copy(.33f))
                        line(size.width*((s.pos+s.buffer*1000L)/range).coerceIn(0f,1f),fg.copy(.46f))
                        line(x,ember21);drawCircle(fg,if(preview!=null)8.dp.toPx() else 5.dp.toPx(),Offset(x,center.y))
                    }
                    Slider((preview?:s.pos).toFloat().coerceIn(0f,range),{drag(it.toLong())},enabled=s.duration>0,
                        valueRange=0f..range,onValueChangeFinished={drag(null)},modifier=Modifier.fillMaxWidth().height(38.dp).alpha(0f).semantics{contentDescription="Перемотка"})
                }
                stamp(if(s.duration>0)displayTime(s.duration) else "—")
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                val scroll=rememberScrollState()
                Row(Modifier.weight(1f).horizontalScroll(scroll),verticalAlignment=Alignment.CenterVertically,
                    horizontalArrangement=Arrangement.spacedBy(if(tv)10.dp else if(compact)4.dp else 6.dp)){
                    if(tv){
                        LaunchedEffect(focus){scroll.animateScrollTo(if(focus>2)scroll.maxValue else 0)}
                        actions22(serial).forEachIndexed{i,t->button(t,if(i==0)"" else if(t=="Качество")quality else t,i)}
                    }else{
                        if(shortScreen)button("play")
                        if(serial)button("Серии","Серии")
                        for(id in listOf("Звук","Субтитры"))if(s.menus.any{it.label==id})button(id,if(compact)"" else id)
                        button("Качество",quality)
                        button("speed",s.rate.toString().removeSuffix(".0").replace('.',',')+"x")
                        
                        if(source)button("Источник",if(big)"Источник" else "")
                    }
                }
                if(!tv)button("fit")
            }
        }
    }
}
