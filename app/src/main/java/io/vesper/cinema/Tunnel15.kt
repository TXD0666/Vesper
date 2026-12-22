package io.vesper.cinema
import android.content.Context
import android.net.VpnService
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import kotlinx.coroutines.*
import java.io.InputStream

internal fun profile15(raw:String,pkg:String):String{
    require(raw.length<=65536 && raw.lines().count{it.substringBefore('#').trim().equals("[Interface]",true)}==1)
    return raw.lines().map{it.substringBefore('#').trim()}.filterNot{
        it.substringBefore('=').trim().lowercase() in listOf("includedapplications","excludedapplications")
    }.joinToString("\n"){if(it.equals("[Interface]",true))"[Interface]\nIncludedApplications = $pkg" else it}
}
private object Tunnel15:Tunnel{
    override fun getName()="VESPER"
    var active by mutableStateOf(false)
    var busy by mutableStateOf(false)
    var status by mutableStateOf("")
    private var backend:GoBackend?=null
    private val worker=CoroutineScope(SupervisorJob()+Dispatchers.Main)
    override fun onStateChange(newState:Tunnel.State){worker.launch{active=newState==Tunnel.State.UP}}
    fun change(c:Context,profile:Config?){
        if(busy)return
        busy=true
        val app=c.applicationContext
        worker.launch{
            status="Меняем подключение…"
            try{
                val result=withContext(Dispatchers.IO){
                    val wg=backend?:GoBackend(app).also{backend=it}
                    wg.setState(this@Tunnel15,if(profile==null)Tunnel.State.DOWN else Tunnel.State.UP,profile)
                }
                active=result==Tunnel.State.UP
                status=if(active)"Интерфейс включён. Проверь доступность через PULSE." else "Отключено"
            }catch(_:Throwable){status="Ошибка WireGuard. Проверь профиль и системное разрешение."}
            finally{busy=false}
        }
    }
}
@Composable internal fun TunnelPanel(){
    val c=LocalContext.current
    val scope=rememberCoroutineScope()
    var expanded by remember{mutableStateOf(false)}
    var pending by remember{mutableStateOf<Config?>(null)}
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()){
        val p=pending
        pending=null
        if(it.resultCode==android.app.Activity.RESULT_OK&&p!=null)Tunnel15.change(c,p)
        else Tunnel15.status="Подключение отменено"
    }
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){uri->
        if(uri!=null)scope.launch{
            try{
                val cfg=withContext(Dispatchers.IO){
                    val raw=requireNotNull(c.contentResolver.openInputStream(uri)).use{stream->
                        val buf=ByteArray(65537)
                        var n=0
                        while(n<buf.size){val k=stream.read(buf,n,buf.size-n);if(k<=0)break;n+=k}
                        require(n in 1..65536)
                        String(buf,0,n,Charsets.UTF_8)
                    }
                    Config.parse(profile15(raw,c.packageName).byteInputStream()).also{require(it.peers.isNotEmpty())}
                }
                val ask=VpnService.prepare(c)
                if(ask==null)Tunnel15.change(c,cfg) else{pending=cfg;permission.launch(ask)}
            }catch(_:Exception){Tunnel15.status="Проверь формат .conf и доступ к файлу"}
        }
    }
    Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
        OutlinedButton(onClick={expanded=!expanded}){Text("TUNNEL   /   WireGuard"+if(Tunnel15.active)"   ·   Вкл" else "")}
        if(expanded){
            Text("Нужен свой файл WireGuard .conf. Профиль действует только для VESPER до отключения. Новый VPN может заменить текущий VPN Android и повлиять на LINK.")
            if(Tunnel15.status!="")Text(Tunnel15.status)
            Button(enabled=!Tunnel15.busy,onClick={
                if(Tunnel15.active)Tunnel15.change(c,null)
                else runCatching{picker.launch("*/*")}.onFailure{Tunnel15.status="Нет файлового менеджера. Используй системный VPN."}
            }){Text(if(Tunnel15.active)"Отключить" else "Выбрать .conf и подключить")}
            TextButton(onClick={runCatching{c.startActivity(android.content.Intent("android.net.vpn.SETTINGS"))}.onFailure{runCatching{c.startActivity(android.content.Intent(android.provider.Settings.ACTION_SETTINGS))}}}){Text("Настройки VPN Android")}
        }
    }
}
