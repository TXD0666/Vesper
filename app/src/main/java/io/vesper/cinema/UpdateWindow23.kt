package io.vesper.cinema

import android.view.KeyEvent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.text.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import kotlinx.coroutines.launch
import kotlin.math.ceil

internal data class Transfer23(val done:Long,val total:Long,val speed:Long){
    val ratio get()=(done.toFloat()/total.coerceAtLeast(1)).coerceIn(0f,1f)
    val seconds get()=if(speed<=0L)null else ceil((total-done).coerceAtLeast(0L).toDouble()/speed).toLong()
    fun label():String{
        if(done>=total)return "Проверяем файл…"
        val rate=if(speed>=1048576)"%.1f МБ/с".format(speed/1048576.0) else "${maxOf(1,speed/1024)} КБ/с"
        return "${(ratio*100).toInt()}%"+(seconds?.let{"  ·  $rate  ·  ≈ "+if(it>=60)"${(it+59)/60} мин" else "$it с"}?:"")
    }
}
internal class TransferMeter23(private var at:Long,private var baseline:Long){
    private var speed=0L
    private var first=true
    fun sample(done:Long,total:Long,now:Long):Transfer23?{
        val span=now-at
        if(!first&&span<300&&done<total)return null
        first=false
        if(span>=300){
            val rate=(done-baseline).coerceAtLeast(0L)*1000/span
            speed=if(speed==0L)rate else (speed*2+rate)/3
            at=now;baseline=done
        }
        return Transfer23(done,total,speed)
    }
}
internal fun notes23(raw:String)=raw.replace("\r\n","\n")
    .replace(Regex("""(?m)^#{1,6}\s+"""),"")
    .replace(Regex("""(?m)^[-*] """),"•  ")
    .replace(Regex("""\[([^\]]+)]\(https://github\.com/TXD0666/Vesper/[^)]+\)"""),"$1")
    .replace("**","").replace("`","").trim()

private fun styledNotes23(raw:String)=buildAnnotatedString{
    var previousBlank=true
    for(line in raw.lineSequence()){
        val content=notes23(line)
        if(length>0)append("\n")
        if(line.trimStart().startsWith("#")){
            if(!previousBlank)append("\n")
            withStyle(SpanStyle(fontWeight=FontWeight.Bold,color=Color.White)){append(content)}
        }else append(content)
        previousBlank=content.isEmpty()
    }
}

@Composable private fun UpdateAction23(label:String,busy:Boolean,action:()->Unit,modifier:Modifier=Modifier){
    var focused by remember{mutableStateOf(false)}
    TextButton(onClick=action,enabled=!busy,modifier=modifier.onFocusChanged{focused=it.isFocused},
        colors=ButtonDefaults.textButtonColors(containerColor=if(focused)Color(0xFFFFCB94) else Color.Transparent,
            contentColor=if(focused)Color.Black else Color(0xFFCECED6))){
        Text(label,fontSize=14.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
    }
}

@Composable internal fun UpdateWindow23(release:Release?,ready:String,status:String,busy:Boolean,
    progress:Transfer23?,tv:Boolean,later:()->Unit,skip:()->Unit,accept:()->Unit){
    Dialog(onDismissRequest={if(!busy)later()},properties=DialogProperties(usePlatformDefaultWidth=false)){
        UpdateBody23(release,ready,status,busy,progress,tv,later,skip,accept)
    }
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable internal fun UpdateBody23(release:Release?,ready:String,status:String,busy:Boolean,
    progress:Transfer23?,tv:Boolean,later:()->Unit,skip:()->Unit,accept:()->Unit){
    val version=ready.ifBlank{release?.version.orEmpty()}
    val name=release?.name.orEmpty().ifBlank{"VESPER $version"}
    val scroll=rememberScrollState()
    val scope=rememberCoroutineScope()
    val read=remember{FocusRequester()}
    val button=remember{FocusRequester()}
    var focused by remember{mutableStateOf(false)}
    val warm=Color(0xFFFFCB94)
    val grey=Color(0xFFCECED6)
    val input=LocalInputModeManager.current
    val body=remember(release?.summary){styledNotes23(release?.summary.orEmpty())}
    val size=release?.bytes?.takeIf{it>0}?.let{"   /   %.1f МБ".format(it/1048576.0)}.orEmpty()
    val large=LocalDensity.current.fontScale>1.3f
    BoxWithConstraints(Modifier.fillMaxSize().systemBarsPadding().displayCutoutPadding(),contentAlignment=Alignment.Center){
        val compact=maxHeight<430.dp||maxWidth<360.dp||large
        val pad=if(compact)12.dp else 22.dp
        Surface(Modifier.padding(if(compact)8.dp else 18.dp).widthIn(max=if(tv)730.dp else 580.dp).fillMaxWidth()
            .heightIn(max=maxHeight*(if(compact).97f else .88f)),shape=RoundedCornerShape(24.dp),
            color=Color(0xFF151518),contentColor=Color.White){
            Column(Modifier.padding(horizontal=pad,vertical=if(compact)8.dp else 16.dp)){
                Text("CORE   /   $version$size",color=warm,fontSize=if(compact)12.sp else 14.sp,
                    fontWeight=FontWeight.Bold,letterSpacing=1.sp,modifier=Modifier.padding(start=5.dp,bottom=6.dp))
                Column(Modifier.weight(1f,fill=false).fillMaxWidth()
                    .border(1.dp,if(focused)warm else Color(0xFF39393E),RoundedCornerShape(14.dp))
                    .focusRequester(read).onFocusChanged{focused=it.hasFocus}
                    .onPreviewKeyEvent{key->
                        val event=key.nativeKeyEvent
                        if(event.action!=KeyEvent.ACTION_DOWN)return@onPreviewKeyEvent false
                        val direction=when(event.keyCode){
                            KeyEvent.KEYCODE_DPAD_DOWN,KeyEvent.KEYCODE_PAGE_DOWN->1
                            KeyEvent.KEYCODE_DPAD_UP,KeyEvent.KEYCODE_PAGE_UP->-1
                            KeyEvent.KEYCODE_DPAD_CENTER,KeyEvent.KEYCODE_ENTER->{
                                if(!busy)button.requestFocus()
                                return@onPreviewKeyEvent true
                            }
                            else->return@onPreviewKeyEvent false
                        }
                        if(direction>0&&!scroll.canScrollForward){
                            if(!busy)button.requestFocus()
                        }else{
                            val page=(scroll.viewportSize*.70f).toInt().coerceAtLeast(1)
                            scope.launch{scroll.scrollTo((scroll.value+direction*page).coerceIn(0,scroll.maxValue))}
                        }
                        true
                    }.focusable(tv).padding(horizontal=12.dp,vertical=8.dp).verticalScroll(scroll)){
                    Text(name,fontSize=if(compact)19.sp else 24.sp,fontWeight=FontWeight.Bold,lineHeight=28.sp)
                    if(ready.isNotBlank())Text("Файл проверен. Установку подтвердит Android.",color=warm,modifier=Modifier.padding(top=6.dp))
                    if(body.isNotBlank())Text(body,color=Color(0xFFE9E9ED),fontSize=if(tv)17.sp else 15.sp,
                        lineHeight=if(tv)25.sp else 22.sp,modifier=Modifier.padding(vertical=8.dp))
                    if(ready.isBlank()&&!busy&&!tv)TextButton(onClick=skip){Text("Пропустить эту версию",color=grey)}
                }
                val more by remember(scroll){derivedStateOf{scroll.canScrollForward}}
                if(progress!=null){
                    LinearProgressIndicator(progress={progress.ratio},modifier=Modifier.fillMaxWidth().padding(top=7.dp),color=warm,trackColor=Color.DarkGray)
                    Text(progress.label(),color=grey,fontSize=13.sp)
                }else if(busy)Text(status,color=grey,fontSize=13.sp)
                else if(status.isNotBlank()&&!status.startsWith("Доступна версия")&&status!="Файл проверен")
                    Text(status,color=warm,fontSize=13.sp,lineHeight=16.sp,modifier=Modifier.padding(top=4.dp))
                else if(more&&!compact)Text("Ещё ниже  ↓",color=grey,fontSize=12.sp,modifier=Modifier.padding(top=4.dp))
                Row(Modifier.fillMaxWidth().padding(top=5.dp).onPreviewKeyEvent{
                    if(tv&&it.nativeKeyEvent.keyCode==KeyEvent.KEYCODE_DPAD_UP&&it.nativeKeyEvent.action==KeyEvent.ACTION_DOWN){
                        read.requestFocus();true
                    }else false
                },verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    if(tv&&ready.isBlank())UpdateAction23("Пропустить версию",busy,skip,Modifier.weight(1.35f))
                    UpdateAction23("Позже",busy,later,Modifier.weight(1f))
                    var active by remember{mutableStateOf(false)}
                    Button(onClick=accept,enabled=!busy,modifier=Modifier.weight(1.45f).focusRequester(button)
                        .onFocusChanged{active=it.isFocused},contentPadding=PaddingValues(6.dp),
                        colors=ButtonDefaults.buttonColors(containerColor=if(active)warm else Color.White,contentColor=Color.Black)){
                        Text(if(ready.isNotBlank())"Установить" else "Обновить",fontWeight=FontWeight.Bold,fontSize=14.sp)
                    }
                }
            }
        }
    }
    LaunchedEffect(tv,version,busy,ready){
        if(tv){
            input.requestInputMode(InputMode.Keyboard)
            read.requestFocus()
        }
    }
}
