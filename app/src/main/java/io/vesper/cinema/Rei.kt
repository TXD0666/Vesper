package io.vesper.cinema

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.*

internal object Rei {
    var enabled by mutableStateOf(true)
    var chroma by mutableIntStateOf(8)
    var haptics by mutableStateOf(true)
    var preview by mutableIntStateOf(0)
    var started=false
    private val seen=LinkedHashSet<String>()
    fun claim(id:String):Boolean{
        val first=seen.add(id)
        if(seen.size>96)seen.remove(seen.first())
        return first
    }
    fun init(c:Context){
        if(started)return
        val p=c.getSharedPreferences("trinity",0)
        enabled=p.getBoolean("rei",true)
        chroma=p.getInt("chroma",8).coerceIn(0,16)
        haptics=p.getBoolean("haptics",true)
    }
}
internal fun motionAllowed(c:Context)=android.provider.Settings.Global.getFloat(c.contentResolver,
    android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,1f)>0f

private const val kana="アイウエオカキクケコサシスセソタチツテトナニヌネノハヒフヘホマミムメモヤユヨラリルレロワン星光夜夢零影宙空時月水天海"
private fun glyphPaint()=Paint(Paint.ANTI_ALIAS_FLAG).apply{ textAlign=Paint.Align.CENTER }
private fun Paint.alphabet()=if(hasGlyph("星")&&hasGlyph("ユ"))kana else "04781203569"
private fun unit(t:Float)=t.coerceIn(0f,1f)
private fun smooth(t:Float)=unit(t).let{it*it*(3-2*it)}

// Rasterize only the wordmark strokes, never the whole Compose hierarchy.
private fun logoMask():IntArray{
    val small=Bitmap.createBitmap(84,14,Bitmap.Config.ARGB_8888)
    android.graphics.Canvas(small).apply{
        scale(84f/690,14f/115)
        translate(4f,7f)
        drawPath(venusPath().asAndroidPath(),Paint(Paint.ANTI_ALIAS_FLAG).apply{
            color=android.graphics.Color.WHITE;style=Paint.Style.STROKE;strokeWidth=9f
        })
    }
    return IntArray(84*14).also{small.getPixels(it,0,84,0,0,84,14);small.recycle()}
}

@Composable internal fun ReiStage(body:@Composable ()->Unit){
    val c=LocalContext.current
    val token=Rei.preview
    val cold=remember{Rei.init(c);!Rei.started}
    val original=remember{token}
    var visible by remember(token){mutableStateOf(if(token==original)cold else true)}
    val canAnimate=Rei.enabled&&LocalOptics.current.effects&&motionAllowed(c)
    SideEffect{Rei.started=true}
    Box(Modifier.fillMaxSize()){
        body()
        if(visible&&canAnimate){
            val progress=remember(token){Animatable(0f)}
            LaunchedEffect(token){
                progress.animateTo(1f,tween(1220,easing=LinearEasing))
                visible=false
            }
            val mask=remember{logoMask()}
            val pen=remember{glyphPaint()}
            val abc=remember{pen.alphabet()}
            val mark=remember{venusPath()}
            val blue=Color(0xffc7ceff)
            Canvas(Modifier.matchParentSize().graphicsLayer{alpha=1f-smooth((progress.value-.795f)/.205f)}){
                val t=1.22f*progress.value
                drawRect(Color.Black)
                val width=min(size.width*.88f,size.height*.93f)
                val x=(size.width-width)/2
                val y=center.y-width/12
                val s=width/690
                val pulse=exp(-((t-.615f)/.109f).pow(2))
                val fade=1f-smooth((t-.86f)/.22f)
                drawCircle(Brush.radialGradient(listOf(Color(0xff5353dc).copy(.083f*pulse),Color.Transparent),center,width*.6f),width*.6f,center)
                if(t<.69f){
                    val step=width/84
                    pen.textSize=step
                    drawIntoCanvas{canvas->
                        for(i in mask.indices){
                            val col=i%84
                            val row=i/84
                            val z=t-.07f-col*.21f/84
                            val a=smooth(z/.14f)*(1f-smooth((z-.16f)/.205f))
                            val intensity=(mask[i] ushr 24)
                            if(a<=0f||(intensity==0&&i*377%97>9))continue
                            pen.color=blue.toArgb()
                            pen.alpha=(a*max(intensity,53)).toInt()
                            val n=(i*41+(t*(7+i%12)).toInt())%abc.length
                            canvas.nativeCanvas.drawText(abc,n,n+1,x+(col+.5f)*step,y+(row+.86f)*step,pen)
                        }
                    }
                }
                translate(x+4*s,y+7*s){scale(s,s,Offset.Zero){
                    val a=smooth((t-.16f)/.26f)*fade
                    clipRect(-14f,-30f,730f*smooth((t-.16f)/.385f),145f){
                        for(w in listOf(34f,20f,12f))drawPath(mark,blue.copy(a*(.026f+.044f*pulse)),style=Stroke(w))
                        val split=pulse*a*Rei.chroma*.01f
                        if(split>.001f){
                            translate(-3f,0f){drawPath(mark,Color.Cyan.copy(split),style=Stroke(8f))}
                            translate(3f,0f){drawPath(mark,Color.Magenta.copy(split),style=Stroke(8f))}
                        }
                        drawPath(mark,blue.copy(a),style=Stroke(6.5f))
                        drawCircle(Brush.radialGradient(listOf(Color.White.copy(a*(.4f+.56f*pulse)),Color.Transparent),Offset(45f,24f),32f),32f,Offset(45f,24f))
                        drawCircle(Color.White.copy(a),4f,Offset(45f,24f))
                    }
                }}
            }
        }else if(visible)SideEffect{visible=false}
    }
}

// Bound work to a small, CPU-readable thumbnail. Coil owns the input bitmap.
internal fun Modifier.reiPoster(id:String,source:Bitmap?):Modifier=composed {
    val allowed=Rei.enabled&&LocalOptics.current.effects&&motionAllowed(LocalContext.current)
    if(!allowed||source==null||source.isRecycled)return@composed this
    val first=remember(id){Rei.claim(id)}
    var running by remember(id){mutableStateOf(first)}
    if(!running)return@composed this
    val wide=source.width>source.height
    val cols=if(wide)72 else 32
    val rows=if(wide)40 else 48
    val pixels=remember(source){
        runCatching{
            val grid=Bitmap.createScaledBitmap(source,cols,rows,true)
            IntArray(cols*rows).also{grid.getPixels(it,0,cols,0,0,cols,rows);if(grid!==source)grid.recycle()}
        }.getOrNull()
    }?:return@composed this
    val pen=remember{glyphPaint()}
    val abc=remember{pen.alphabet()}
    val p=remember(id){Animatable(0f)}
    LaunchedEffect(id){p.animateTo(1f,tween(450,easing=LinearEasing));running=false}
    this.then(Modifier.drawWithContent{
        val t=p.value
        val edge=t*1.52f-.26f
        val dx=size.width/cols
        val dy=size.height/rows
        pen.textSize=min(dx,dy)*1.12f
        clipRect(0f,0f,size.width*unit(edge),size.height){this@drawWithContent.drawContent()}
        drawIntoCanvas{canvas->
            for(y in 0 until rows){
                val wave=.025f*sin(y*.67f)+.012f*cos(y*1.07f)
                for(x in 0 until cols){
                    val d=(x+.5f)/cols+wave-edge
                    if(d !in -.06f.. .27f)continue
                    val i=y*cols+x
                    val k=pixels[i]
                    val power=smooth((.27f-d)/.19f)*smooth((d+.06f)/.08f)
                    val n=(i*157+(t*(3+i%6)).toInt())%abc.length
                    val left=(x+.5f)*dx
                    val baseline=(y+.88f)*dy
                    if(Rei.chroma>0&&d<.1f){
                        pen.color=android.graphics.Color.MAGENTA;pen.alpha=(Rei.chroma*2.55f*power).toInt()
                        canvas.nativeCanvas.drawText(abc,n,n+1,left+dx*.17f,baseline,pen)
                    }
                    pen.color=android.graphics.Color.rgb(k shr 16 and 255,min(255,(k shr 8 and 255)+14),min(255,(k and 255)+29))
                    pen.alpha=(power*240).toInt()
                    canvas.nativeCanvas.drawText(abc,n,n+1,left,baseline,pen)
                }
            }
        }
    })
}

@Composable internal fun ReiHeart(saved:Boolean){
    val initial=remember{mutableStateOf(saved)}
    val bump=remember{Animatable(1f)}
    val motion=Rei.enabled&&LocalOptics.current.effects&&motionAllowed(LocalContext.current)
    LaunchedEffect(saved){
        if(initial.value!=saved&&motion){
            initial.value=saved
            bump.animateTo(if(saved)1.19f else .91f,tween(88))
            bump.animateTo(1f,tween(148))
        }
    }
    Icon(if(saved)Icons.Default.Favorite else Icons.Default.FavoriteBorder,null,Modifier.graphicsLayer{scaleX=bump.value;scaleY=bump.value})
}
