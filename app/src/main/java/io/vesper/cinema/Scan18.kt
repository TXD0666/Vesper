@file:Suppress("DEPRECATION")
package io.vesper.cinema
import android.app.Activity
import android.content.Context
import android.graphics.SurfaceTexture
import android.hardware.Camera
import android.os.*
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.*
import com.google.zxing.*
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import kotlinx.coroutines.*
import org.json.*
import kotlin.math.abs

internal fun qr18(raw:String):Pair<String,Boolean>?{
    val m=Regex("""http://([0-9.]{7,15}:[0-9]{4,5})/(\?party)?#([a-f0-9]{32})""").matchEntire(raw)?:return null
    val token=m.groupValues[1]+":"+m.groupValues[3]
    return if(safeLink(token))token to m.groupValues[2].isNotEmpty() else null
}
internal fun decode18(bytes:ByteArray,w:Int,h:Int):String?{
    val source=PlanarYUVLuminanceSource(bytes,w,h,0,0,w,h,false)
    return runCatching{readQr18(source)}.getOrNull()
}
private fun readQr18(source:LuminanceSource)=QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source))).text

// Camera callbacks and decoding stay on the camera thread. No frames are persisted.
private class Preview18(val host:Activity,val report:(String?)->Unit):TextureView(host),TextureView.SurfaceTextureListener,LifecycleEventObserver{
    private val worker=HandlerThread("VESPER SCAN").apply{start()}
    private val io=Handler(worker.looper)
    private val main=Handler(Looper.getMainLooper())
    private var camera:Camera?=null
    private var last=0L
    @Volatile private var closed=false
    private val lifecycle=(host as LifecycleOwner).lifecycle
    init{surfaceTextureListener=this;lifecycle.addObserver(this)}
    private fun releaseCamera(){camera?.let{runCatching{it.setPreviewCallback(null);it.stopPreview()};it.release()};camera=null}
    private fun begin(){
        if(closed||!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))return
        val target=surfaceTexture?:return
        val rotation=host.windowManager.defaultDisplay.rotation*90
        io.post{
            if(closed||camera!=null)return@post
            try{
                val info=Camera.CameraInfo()
                val id=(0 until Camera.getNumberOfCameras()).firstOrNull{Camera.getCameraInfo(it,info);info.facing==Camera.CameraInfo.CAMERA_FACING_BACK}?:0
                Camera.getCameraInfo(id,info)
                val cam=Camera.open(id);camera=cam
                val p=cam.parameters
                val size=p.supportedPreviewSizes.minByOrNull{abs(it.width-1280)+abs(it.height-720)}!!
                p.setPreviewSize(size.width,size.height)
                if("continuous-picture" in p.supportedFocusModes)p.focusMode="continuous-picture"
                p.previewFormat=android.graphics.ImageFormat.NV21
                cam.parameters=p
                cam.setDisplayOrientation((info.orientation-rotation+360)%360)
                cam.setPreviewTexture(target)
                cam.setPreviewCallback{data,_->
                    val now=SystemClock.elapsedRealtime()
                    if(data!=null&&!closed&&now-last>180){
                        last=now
                        decode18(data,size.width,size.height)?.let{raw->
                            main.post{if(!closed)report(raw)}
                        }
                    }
                }
                cam.startPreview()
            }catch(_:Exception){releaseCamera();main.post{if(!closed)report(null)}}
        }
    }
    fun closeCamera(){
        if(closed)return
        closed=true;lifecycle.removeObserver(this);io.post{releaseCamera()};worker.quitSafely()
    }
    override fun onStateChanged(source:LifecycleOwner,event:Lifecycle.Event){
        when(event){
            Lifecycle.Event.ON_RESUME->begin()
            Lifecycle.Event.ON_PAUSE->io.post{releaseCamera()}
            Lifecycle.Event.ON_DESTROY->closeCamera()
            else->Unit
        }
    }
    override fun onSurfaceTextureAvailable(t:SurfaceTexture,w:Int,h:Int)=begin()
    override fun onSurfaceTextureSizeChanged(t:SurfaceTexture,w:Int,h:Int){}
    override fun onSurfaceTextureUpdated(t:SurfaceTexture){}
    override fun onSurfaceTextureDestroyed(t:SurfaceTexture):Boolean{
        if(!closed)io.post{releaseCamera()}
        return true
    }
}
internal object Saved18{
    fun prefs(c:Context)=c.getSharedPreferences("core13",0)
    fun list(c:Context)=prefs(c).getStringSet("displays",emptySet()).orEmpty().filter(::safeLink)
    fun name(c:Context,id:String)=prefs(c).getString("name."+id.substringBeforeLast(':'),"Телевизор").orEmpty()
    fun add(c:Context,key:String,model:String){
        require(safeLink(key))
        val host=key.substringBeforeLast(':')
        val updated=list(c).filter{it.substringBefore(':')!=key.substringBefore(':')}.take(7)+key
        val p=prefs(c)
        val edit=p.edit().putString("paired",key).putStringSet("displays",updated.toSet())
        if(!p.contains("name."+host))edit.putString("name."+host,model.take(36))
        edit.apply()
    }
    fun drop(c:Context,key:String){
        val edit=prefs(c).edit().putStringSet("displays",(list(c)-key).toSet()).remove("name."+key.substringBeforeLast(':'))
        if(Link.paired(c)==key)edit.remove("paired").remove("sync14")
        edit.apply();Link.revision++
    }
}
@Composable internal fun ScanPanel18(){
    val c=generateSequence(LocalContext.current){(it as? android.content.ContextWrapper)?.baseContext}.filterIsInstance<Activity>().firstOrNull()?:return
    val scope=rememberCoroutineScope()
    var scanner by remember{mutableStateOf(false)}
    var note by remember{mutableStateOf("")}
    var work by remember{mutableStateOf(false)}
    var options by remember{mutableStateOf(false)}
    var party by remember{mutableStateOf("")}
    val rev=Link.revision
    val active=remember(rev){Link.paired(c)}
    fun connect(target:String,guest:Boolean){
        if(work)return
        scanner=false;work=true;note="Проверяю LINK…"
        scope.launch{
            try{
                val row=withContext(Dispatchers.IO){send14(target,JSONObject().put("op","state"),party=guest)}
                require(row.optBoolean("tv")&&row.optBoolean("owner")!=guest)
                if(guest){party=target;note="PARTY · Только голосование"}
                else{
                    Saved18.add(c,target,row.optString("device","Телевизор"))
                    Link.revision++;note="Подключено · "+Saved18.name(c,target);options=false
                }
                if(Rei.haptics)c.window.decorView.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
            }catch(_:Exception){note="Сеанс недоступен. Проверь Wi-Fi и открой новый QR на ТВ."}
            finally{work=false}
        }
    }
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){ok->
        if(ok)scanner=true else note="Для QR разреши доступ к камере или выбери подключение по коду."
    }
    Button(onClick={note="";permission.launch(android.Manifest.permission.CAMERA)},enabled=!work,modifier=Modifier.fillMaxWidth()){Text("Сканировать QR-код")}
    if(note!="")Text(note,color=Color.White)
    TextButton(onClick={options=!options}){Text(if(options)"Скрыть устройства" else "Мои телевизоры · Поиск и код")}
    if(options){
        for(id in remember(rev){(Saved18.list(c)+active).filter(::safeLink).distinct()})key(id){
            var name by remember{mutableStateOf(Saved18.name(c,id))}
            OutlinedTextField(name,{name=it.take(36);Saved18.prefs(c).edit().putString("name."+id.substringBeforeLast(':'),name).apply()},singleLine=true,label={Text(id.substringBeforeLast(':'))})
            Row{
                TextButton(onClick={connect(id,false)}){Text(if(id==active)"Проверить" else "Подключить")}
                TextButton(onClick={Saved18.drop(c,id);note=""}){Text("Забыть")}
            }
        }
        FindTV18{connect(it,false)}
    }
    if(scanner)Dialog(onDismissRequest={scanner=false}){
        val view=remember{Preview18(c){raw->
            val result=raw?.let(::qr18)
            if(raw==null){scanner=false;note="Камера недоступна. Закрой другие приложения камеры или используй код."}
            else if(result==null)note="Нужен QR-код из VESPER LINK"
            else connect(result.first,result.second)
        }}
        DisposableEffect(view){onDispose{view.closeCamera()}}
        Column(Modifier.background(Color(0xff101018)).padding(16.dp).verticalScroll(rememberScrollState())){
            Text("VESPER   /   SCAN",color=lavender,letterSpacing=3.sp)
            Text("Наведи камеру на QR-код LINK своего ТВ",color=Color.White,modifier=Modifier.padding(vertical=12.dp))
            Box(Modifier.fillMaxWidth().aspectRatio(1f)){
                AndroidView(factory={view},modifier=Modifier.fillMaxSize())
                val pos=if(motionAllowed(c)&&Rei.enabled)rememberInfiniteTransition(label="scan").animateFloat(0f,1f,infiniteRepeatable(tween(1900),RepeatMode.Reverse),label="line") else null
                Canvas(Modifier.matchParentSize()){
                    val w=size.width;val h=size.height
                    for(x in listOf(.06f,.94f))for(y in listOf(.06f,.94f)){
                        val p=Offset(w*x,h*y)
                        drawLine(lavender,p,p+Offset(w*(.5f-x)*.26f,0f),3.dp.toPx())
                        drawLine(lavender,p,p+Offset(0f,h*(.5f-y)*.26f),3.dp.toPx())
                    }
                    val y=h*(.1f+.8f*(pos?.value?:.5f))
                    drawLine(lavender,Offset(.08f*w,y),Offset(.92f*w,y),1.dp.toPx())
                }
            }
            if(note!="")Text(note,color=Color.White)
            TextButton(onClick={scanner=false}){Text("Отмена")}
        }
    }
    if(party!="")Guest18(party){party=""}
}
@Composable private fun Guest18(id:String,close:()->Unit){
    var state by remember{mutableStateOf(JSONObject())}
    var message by remember{mutableStateOf("Ожидание DUEL")}
    val scope=rememberCoroutineScope()
    suspend fun ask(side:Int){
        try{
            val q=JSONObject().put("op",if(side<0)"state" else "vote").put("round",state.optString("round")).put("side",side)
            state=withContext(Dispatchers.IO){send14(id,q,party=true)}
            message=if(state.optJSONArray("pair")?.length()!=2)"Ожидание DUEL" else "Выбери фильм"
        }catch(_:Exception){message="Связь с ТВ прервана"}
    }
    LaunchedEffect(id){while(isActive){ask(-1);delay(2500)}}
    AlertDialog(onDismissRequest=close,title={Text("PARTY   /   DUEL")},text={Column{
        Text(message)
        val names=state.optJSONArray("pair")?:JSONArray()
        repeat(minOf(2,names.length())){i->Button(onClick={scope.launch{ask(i)}}){Text(names.optString(i)+" · "+state.optJSONArray("counts")?.optInt(i))}}
    }},confirmButton={TextButton(onClick=close){Text("Готово")}})
}
