package io.vesper.cinema
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.dp
import kotlin.math.*
import kotlin.random.Random

internal val champagne19=Color(0xffffd59b)
internal fun editionPen19()=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{
    textSize=51f
    textAlign=android.graphics.Paint.Align.CENTER
    typeface=android.graphics.Typeface.create("sans-serif-medium",0)
}

// Local coordinates are shared by the masthead and the REI cold start.
internal fun DrawScope.signature19(hole:ImageBitmap,path:Path,pen:android.graphics.Paint,accent:Color,
    phase:Float=0f,reveal:Float=1f,split:Float=0f){
    drawImage(hole,dstOffset=IntOffset(-32,-42),dstSize=IntSize(350,350),filterQuality=FilterQuality.Medium)
    val star=Offset(143+116*cos(phase),133+116*sin(phase))
    drawCircle(Brush.radialGradient(listOf(accent.copy(.7f),Color.Transparent),star,16f),16f,star)
    drawCircle(Color.White,3.8f,star)
    translate(321f,40f){
        clipRect(-12f,-18f,713f*reveal,122f){
            if(split>.001f){
                translate(-4f,0f){drawPath(path,Color.Cyan.copy(split),style=Stroke(9f))}
                translate(4f,0f){drawPath(path,Color.Magenta.copy(split),style=Stroke(9f))}
            }
            drawPath(path,accent.copy(.12f),style=Stroke(15f))
            drawPath(path,Color(0xfffffaf3),style=Stroke(9f))
            drawCircle(champagne19,6f,Offset(45f,23f))
        }
        pen.color=champagne19.copy(alpha=(2f*reveal-1f).coerceIn(0f,1f)).toArgb()
        drawIntoCanvas{canvas->
            val title="CONTINUUM"
            for(i in title.indices)canvas.nativeCanvas.drawText(title,i,i+1,36f+76f*i,187f,pen)
        }
    }
}

@Composable internal fun Venus15(c:Color,modifier:Modifier=Modifier){
    val orbit=ImageBitmap.imageResource(R.drawable.orbit19)
    val pen=remember{editionPen19()}
    val path=remember{venusPath()}
    var phase by remember{mutableFloatStateOf(0f)}
    val animate=Continuum23.moving&&!Continuum23.reduced&&Rei.enabled&&LocalOptics.current.effects&&motionAllowed(LocalContext.current)
    LaunchedEffect(animate){
        if(animate){
            var last=withFrameNanos{it}
            while(true){
                val now=withFrameNanos{it}
                phase=(phase+6.283185f*(now-last).coerceIn(0L,64000000L)/37000000000f)%6.283185f
                last=now
            }
        }
    }
    Canvas(modifier.aspectRatio(3.83f)){
        val s=size.width/1010
        scale(s,s,Offset.Zero){signature19(orbit,path,pen,c,phase)}
    }
}
internal val motifs15=listOf("VENUS","NOCTURNE","SINGULARITY","AFTER HOURS","ORACLE","PURGATORY","GENESIS","VESPER")
internal val cycles15=listOf("Рассвет","Полдень","Сумерки","Полночь")
internal val hues15=listOf(0xffffb787,0xff85dbff,0xffc096ff,0xff738aff).map{Color(it)}
internal fun artTitle(i:Int)=motifs15[i%8]+"  ·  "+cycles15[i/8]
internal fun cycle15(h:Int)=when(h){in 6..11->0;in 12..17->1;in 18..22->2;else->3}
internal fun next15(used:Set<Int>,hour:Int,r:Random=Random.Default):Int{
    val rest=(0..31).filterNot{it in used}.ifEmpty{(0..31).toList()}
    return rest.filter{it/8==cycle15(hour)}.ifEmpty{rest}.random(r)
}
internal object Gallery15{
    var pinned by mutableIntStateOf(-1)
    var current by mutableIntStateOf(0)
    private var ready=false
    fun init(c:android.content.Context){
        if(ready)return
        val p=c.getSharedPreferences("gallery15",0)
        pinned=p.getInt("pin",-1)
        val used=p.getString("seen","").orEmpty().split(",").mapNotNull{it.toIntOrNull()}.toSet().takeIf{it.size<32}.orEmpty()
        current=next15(used,java.util.Calendar.getInstance().get(11))
        if(pinned<0)p.edit().putString("seen",(used+current).joinToString(",")).apply()
        ready=true
    }
    fun pin(c:android.content.Context,i:Int){pinned=i;c.getSharedPreferences("gallery15",0).edit().putInt("pin",i).apply()}
    val id get()=if(pinned>=0)pinned else current
}
@Composable internal fun Sky15(i:Int,modifier:Modifier=Modifier){
    Canvas(modifier){
        val w=size.width;val h=size.height;val u=min(w,h);val k=i%8
        val rng=Random(170+i);val tone=hues15[i/8]
        val center=Offset(w*(if(w>h*1.6f).67f else .51f),h*(.34f+.035f*(i/8)))
        val r=u*(.115f+.018f*(i/8))
        val black=Color(0xff04040a)
        drawRect(Brush.verticalGradient(listOf(black,tone.copy(.21f),tone.copy(.59f),black),endY=h*.93f))
        drawRect(Brush.radialGradient(listOf(tone.copy(.74f),Color.Transparent),center,u*.65f))
        repeat(150){drawCircle(Color.White.copy(rng.nextFloat()*.75f),u*(.0007f+rng.nextFloat()*.0019f),Offset(w*rng.nextFloat(),h*.63f*rng.nextFloat()))}
        fun ring(radius:Float,alpha:Float=1f){drawCircle(tone.copy(alpha),radius,center,style=Stroke(u*.002f))}
        when(k){
            0,1,7->{
                drawCircle(Brush.linearGradient(listOf(Color.White,tone),center-Offset(0f,r),center+Offset(0f,r)),r,center)
                if(k!=1)drawCircle(black,r*.97f,center+Offset(if(k==7)0f else r*.39f,-r*.08f))
                if(k==7)repeat(6){ring(r*(1.06f+it*.07f),.5f/(it+1))}
            }
            2->{
                drawCircle(black,r,center);ring(r)
                rotate(-17f,center){repeat(40){j->
                    val q=Offset(r*(1.3f+j*.08f),r*(.06f+j*.004f))
                    drawOval(lerp(Color.White,tone,j/40f).copy(.82f-j*.019f),center-q,Size(q.x*2,q.y*2),style=Stroke(.004f*u))
                }}
            }
            3->repeat(20){j->drawRect(tone.copy(.9f),Offset(center.x-r,center.y-r+j*r/10),Size(2*r,r*.055f))}
            4->{repeat(9){ring(r*(.35f+it*.135f),1f-it*.09f)};drawCircle(black,r*.3f,center)
                drawPath(Path().apply{moveTo(center.x-r*2,center.y+r*1.3f);lineTo(center.x,center.y-1.9f*r);lineTo(center.x+2*r,center.y+r*1.3f);close()},Color.White,style=Stroke(.003f*u))}
            5->{drawRect(Color.White,center-Offset(.35f*r,r),Size(.7f*r,1.8f*r));repeat(19){j->val a=r*(.36f+j*j*.008f);drawRect(black,Offset(center.x-a,center.y+.8f*r+j*h*.026f),Size(a*2,h*.021f))}}
            6->repeat(400){j->val a=j*.061f;val d=r*j/154;drawCircle(Color.White.copy(.65f),u*.003f,center+Offset(cos(a)*d,sin(a)*d*.67f))}
        }
        if(k!=5)repeat(4){j->
            val y=h*(.57f+.09f*j)
            val color=lerp(tone,black,.66f+.105f*j)
            if(k==3){
                repeat(34){n->val a=Offset(w*n/33,y-rng.nextFloat()*.24f*h);drawRect(color,a,Size(w/30,h));repeat(8){if(rng.nextBoolean())drawRect(tone.copy(.6f),a+Offset(w*.012f,it*h*.025f+.01f*h),Size(w*.005f,h*.007f))}}
            }else if(k==1){
                if(j==0){drawRect(black,Offset(0f,y),Size(w,h));repeat(220){val q=rng.nextFloat();drawLine(tone.copy(rng.nextFloat()*.65f),Offset(center.x+(rng.nextFloat()-.5f)*r*(q+1),y+q*h*.43f),Offset(center.x+(rng.nextFloat()-.5f)*r*(q+1),y+q*h*.43f),u*.002f)}}
            }else drawPath(Path().apply{moveTo(0f,h);for(n in 0..55)lineTo(w*n/55,y-h*(.07f*sin(n*.28f+j+i)+rng.nextFloat()*.07f));lineTo(w,h);close()},color)
        }
    }
}

internal fun venusPath()=Path().apply{
                    moveTo(0f,0f);lineTo(45f,100f);lineTo(90f,0f)
                    for(x in listOf(130f,491f))for(y in listOf(2f,50f,98f)){moveTo(x,y);lineTo(x+if(y==50f)67f else 75f,y)}
                    moveTo(326f,2f);lineTo(273f,2f);cubicTo(238f,2f,238f,50f,273f,50f);lineTo(302f,50f);cubicTo(336f,50f,336f,98f,302f,98f);lineTo(246f,98f)
                    for(x in listOf(373f,607f)){moveTo(x,100f);lineTo(x,2f);lineTo(x+50f,2f);cubicTo(x+83f,2f,x+83f,52f,x+50f,52f);lineTo(x,52f)}
                    moveTo(640f,52f);lineTo(681f,100f)
                }
