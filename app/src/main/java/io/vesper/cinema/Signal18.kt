package io.vesper.cinema
import android.net.*
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import org.json.JSONObject

internal fun vpn18(c:Context):Boolean{
    val m=c.getSystemService(ConnectivityManager::class.java)
    return m.getNetworkCapabilities(m.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN)==true
}
@Composable internal fun NetworkGuide18(){
    val c=LocalContext.current
    val p=Saved18.prefs(c)
    var visible by remember{mutableStateOf(!p.getBoolean("guide18",false))}
    if(!visible)return
    val change=networkEpoch()
    var skip by remember{mutableStateOf(true)}
    val vpn=remember(change){vpn18(c)}
    fun done(){p.edit().putBoolean("guide18",skip).apply();visible=false}
    AlertDialog(onDismissRequest={done()},title={Text("Перед просмотром",color=Color.White)},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
            Text("Сначала попробуй без VPN. В «Источниках» видно, какие сайты ответили в твоей сети. Если видео загружает телевизор, проверь соединение на нём.",color=Color(0xffe6e5f0))
            Text(if(vpn)"Android видит VPN на этом устройстве" else "Android не сообщает об активном VPN",color=lavender)
            Text("Для LINK разреши доступ к домашней сети. При слабом Wi-Fi изображение и звук могут отставать. В CONNECT можно проверить связь с ТВ.",color=Color.White,fontSize=14.sp)
            Row(verticalAlignment=Alignment.CenterVertically){Checkbox(skip,{skip=it});Text("Больше не показывать",color=Color.White)}
        }
    },confirmButton={Button(onClick={done()}){Text("Продолжить")}},dismissButton={TextButton(onClick={
        runCatching{c.startActivity(android.content.Intent(android.provider.Settings.ACTION_VPN_SETTINGS))}.onFailure{runCatching{c.startActivity(android.content.Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS))}}
    }){Text("Настройки сети")}})
}
@Composable internal fun ResetGuide18(){
    val c=LocalContext.current
    var show by remember{mutableStateOf(!Saved18.prefs(c).getBoolean("guide18",false))}
    val title="Подсказка про VPN при запуске · "+if(show)"Вкл" else "Выкл"
    val toggle={show=!show;Saved18.prefs(c).edit().putBoolean("guide18",!show).apply()}
    if(c.isTv)Chip13(title){toggle()} else TextButton(onClick={toggle()}){Text(title)}
}
internal data class Probe18(val mbps:Double,val latency:Long,val jitter:Long){
    val tier get()=when{mbps<6||latency>140||jitter>120->0;mbps<14||latency>65||jitter>65->1;else->2}
    val label get()=listOf("Экономия","Баланс","Детали")[tier]
    fun description()="LINK   ·   %.1f Мбит/с\nОтклик %d мс   ·   разброс %d мс\nРекомендация   ·   %s".format(mbps,latency,jitter,label)+if(tier==0)"\nВозможны рывки. Попробуй Wi-Fi 5 ГГц рядом с роутером." else ""
}
internal fun probe18(pair:String):Probe18{
    fun time(q:JSONObject):Long{
        val start=System.nanoTime()
        require(send14(pair,q).optBoolean("ok"))
        return ((System.nanoTime()-start)/1000000).coerceAtLeast(1)
    }
    val q=JSONObject().put("op","probe")
    val times=List(4){time(q)}.sorted()
    val elapsed=time(q.put("pad","v".repeat(300000)))
    return Probe18(2400.0/elapsed,times[2],times.last()-times.first())
}
@Composable internal fun Signal18(pair:String){
    val c=LocalContext.current
    val scope=rememberCoroutineScope()
    var text by remember(pair){mutableStateOf("")}
    var working by remember(pair){mutableStateOf(false)}
    var shift by remember{mutableIntStateOf(Saved18.prefs(c).getInt("shift18",0))}
    OutlinedButton(enabled=!working,onClick={
        working=true
        scope.launch{
            text=try{withContext(Dispatchers.IO){probe18(pair).description()}}catch(_:Exception){"Не удалось измерить канал. Обнови оба устройства и проверь LINK."}
            working=false
        }
    }){Text(if(working)"Измеряю…" else "PULSE · Проверить связь с ТВ")}
    if(text!="")Text(text,color=Color.White)
    Text("Сдвиг звука при следующем показе · "+shift+" мс")
    Row{
        for((label,value) in listOf("−100" to shift-100,"Сброс" to 0,"+100" to shift+100)){
            TextButton(onClick={shift=value.coerceIn(-2000,2000);Saved18.prefs(c).edit().putInt("shift18",shift).apply()}){Text(label)}
        }
    }
    Text("Плюс задерживает звук, минус задерживает видео. Для общей шкалы времени обнови VESPER на обоих устройствах до 0.21.0 или новее.",fontSize=13.sp,color=Color(0xffc7c9dc))
}
internal fun volume18(c:Context,k:String){
    val a=c.getSystemService(android.media.AudioManager::class.java)
    runCatching{a.adjustStreamVolume(3,if(k=="louder")1 else -1,1)}
}
internal fun choose18(titles:List<String>,wanted:String,cap:Int):Int{
    val exact=titles.indexOfFirst{it.isNotBlank()&&it==wanted}
    if(exact>=0)return exact
    return titles.indices.mapNotNull{i->
        val h=Regex("""(?i)^\s*(\d{3,4})\s*[pр]?(?:\s.*)?$""").matchEntire(titles[i])?.groupValues?.get(1)?.toIntOrNull()
        if(h!=null&&h in 144..cap)i to h else null
    }.maxByOrNull{it.second}?.first?:-1
}
