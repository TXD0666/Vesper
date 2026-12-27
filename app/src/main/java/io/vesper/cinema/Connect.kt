package io.vesper.cinema
import android.content.Context
import java.net.*
import java.io.*
import org.json.*
import kotlinx.coroutines.*
import androidx.compose.runtime.*
import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

internal const val CONTROL14="VESPER CONNECT/1"
internal fun send14(pair:String,data:JSONObject,apk:File?=null,party:Boolean=false):JSONObject{
    require(safeLink(pair))
    val parts=pair.split(':')
    Socket().use{s->
        s.connect(InetSocketAddress(parts[0],parts[1].toInt()),3800)
        s.soTimeout=if(apk==null)9000 else 30000
        s.getOutputStream().write(((if(party)"VESPER PARTY/1" else CONTROL14)+"\r\n").toByteArray())
        val wire=RelayWire.connect(s.getInputStream(),s.getOutputStream(),parts[2],true,if(party)"party" else "control")
        if(apk!=null)data.put("size",apk.length())
        wire.write(6,data.toString().toByteArray())
        if(apk!=null)apk.inputStream().use{inp->
            val buf=ByteArray(65536)
            while(true){val n=inp.read(buf);if(n<0)break;wire.write(7,buf.copyOf(n))}
        }
        val (tag,row)=wire.read()
        require(tag==8&&row.size<500000)
        return JSONObject(String(row))
    }
}
internal fun receive14(c:Context,wire:RelayWire,n:Int):String{
    require(n in 1..Core.max)
    val tmp=File.createTempFile("link",".apk",c.cacheDir)
    try{
        tmp.outputStream().use{out->
            var left=n
            while(left>0){
                val (tag,bytes)=wire.read()
                require(tag==7&&bytes.size in 1..minOf(left,65536))
                out.write(bytes);left-=bytes.size
            }
        }
        return tmp.inputStream().use{"Версия "+Core.receive(c,it,n)+" проверена. Подтверди установку на ТВ."}
    }finally{tmp.delete()}
}
internal suspend fun sync14(c:Context,pair:String)=withContext(Dispatchers.IO){
    Link.push(c,pair,packSync(c).put("op","sync"))
}
@Composable internal fun ConnectPanel14(pair:String){
    val c=LocalContext.current
    val p=remember{c.getSharedPreferences("core13",0)}
    val scope=rememberCoroutineScope()
    var auto by remember{mutableStateOf(p.getBoolean("sync14",false))}
    var status by remember{mutableStateOf("Соединяемся…")}
    var history by remember{mutableStateOf("")}
    var ready by remember{mutableStateOf(false)}
    var busy by remember{mutableStateOf(false)}
    var note by remember{mutableStateOf("")}
    fun run(job:suspend ()->String){
        if(busy)return
        busy=true
        scope.launch{
            note=try{withContext(Dispatchers.IO){job()}}catch(e:Exception){
                if(e is IllegalStateException||e is IllegalArgumentException)e.message.orEmpty().take(170) else netReason(e)
            }finally{busy=false}
        }
    }
    var nowPlaying by remember{mutableStateOf("")}
    suspend fun refresh(){
        try{
            val row=Link.push(c,pair,JSONObject().put("op","state"))
            status="ТВ   ·   "+row.optString("version")+"   /   "+row.optString("network")
            history=row.optString("report")
            nowPlaying=row.optString("now")
            ready=row.optBoolean("ready")
        }catch(_:CancellationException){throw CancellationException()}catch(_:Exception){nowPlaying="";status="Нет связи. Включи LINK на ТВ и проверь Wi-Fi. Если сеанс истёк, отсканируй новый QR."}
    }

    Text(NetworkStatus.describe(c)+"   ·   Телефон")
    var sending by remember{mutableStateOf(FileRelayService.sending)}
    if(sending)Button(onClick={
        c.stopService(android.content.Intent(c,FileRelayService::class.java))
        sending=false
    }){Text("Завершить передачу файла")}
    Text(status)
    Signal18(pair)
    Text(if(ready)"RELAY готов. В плеере нажми «На ТВ»." else "Оставь VESPER открытым на телевизоре.")
    Row(verticalAlignment=Alignment.CenterVertically){Text("Синхронизация при возврате на главный экран телефона",Modifier.weight(1f));Switch(auto,{auto=it;p.edit().putBoolean("sync14",it).apply()})}
    TextButton(onClick={scope.launch{refresh()}}){Text("Обновить статус и отчёт PULSE")}
    if(history!="")Text(history,fontSize=13.sp)
    var remote by remember(pair){mutableStateOf(true)}
    OutlinedButton(onClick={remote=!remote}){Text(if(remote)"Скрыть пульт" else "Открыть пульт")}
    if(remote){
        LaunchedEffect(pair){
            while(isActive){
                if((c as? androidx.lifecycle.LifecycleOwner)?.lifecycle?.currentState?.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)!=false)refresh()
                delay(5000)
            }
        }
        if(nowPlaying.isNotBlank())Text(nowPlaying,color=MaterialTheme.colorScheme.primary)
        listOf(listOf("Домой" to "home","↑" to "up","Назад" to "back"),listOf("←" to "left","OK" to "ok","→" to "right"),
            listOf("Звук" to "audio","↓" to "down","Пауза" to "toggle"),listOf("−10" to "left","Видео" to "quality","+10" to "right"),listOf("− ♪" to "quieter","Субтитры" to "subs","+ ♪" to "louder")).forEach{row->
            Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                for((label,op) in row)OutlinedButton(onClick={scope.launch{runCatching{Link.push(c,pair,JSONObject().put("op",op))}.onFailure{note="Проверь LINK"}}},modifier=Modifier.weight(1f),contentPadding=PaddingValues(3.dp)){Text(label)}
            }
        }
    }
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)run{
            val file=File.createTempFile("TVA",".apk",c.cacheDir)
            try{
                c.contentResolver.openInputStream(uri)!!.use{src->Core.copyTv(c,src,file,null)}
                send14(pair,JSONObject().put("op","apk"),file).getString("message")
            }finally{file.delete()}
        }
    }
    Text("CORE   /   Обновить телевизор")
    OutlinedButton(enabled=!busy,onClick={picker.launch(arrayOf("*/*"))}){Text("Выбрать APK для ТВ")}
    Button(enabled=!busy,onClick={run{Core.tvUpdate(c,pair)}}){Text("Передать новую версию с GitHub")}
    Text("На VESPER TV до 0.17.0 установи универсальный APK вручную. История переносится через LINK.",fontSize=13.sp)
    if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())else if(note!="")Text(note)
}
