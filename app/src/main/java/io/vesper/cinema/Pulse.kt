package io.vesper.cinema
import android.net.*
import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.*
import java.net.*
import javax.net.ssl.*
import java.io.*

internal fun netReason(e:Throwable):String{
    val causes=generateSequence(e){it.cause}.take(8).toList()
    return when{
        causes.any{it is UnknownHostException}->"DNS · адрес не найден"
        causes.any{it is java.security.cert.CertificateException || it is SSLPeerUnverifiedException}->"TLS · проверь дату и сертификат"
        causes.any{it is SSLException}->"TLS · сбой защищённого соединения"
        causes.any{it is SocketTimeoutException}->"Таймаут подключения"
        causes.any{it is NoRouteToHostException}->"Нет маршрута до сервера"
        causes.any{it is ConnectException}->"Сервер отклонил соединение"
        causes.any{it is SocketException||it is EOFException}->"Соединение прервано"
        e.message?.startsWith("HTTP ")==true->e.message.orEmpty().take(8)
        e.message?.contains("Redirect")==true||e.message=="host changed"->"Перенаправление отклонено"
        e.message=="Response too large"->"Слишком большой ответ"
        e is IOException->"Ошибка передачи данных"
        else->"Не удалось обработать ответ"
    }
}
internal fun connectionIssue(reason:String)=listOf("DNS","TLS","Таймаут","Нет маршрута","Сервер","Соединение","HTTP ","Перенаправление","Ошибка передачи").any{reason.startsWith(it)}
internal fun pulseSummary(checks:Collection<CheckResult>):String{
    if(checks.isEmpty())return "Нет результатов проверки"
    if(checks.any{it.option!=null})return "Найдено плееров · "+checks.count{it.option!=null}
    val failed=checks.count{connectionIssue(it.status)}
    return when(failed){
        checks.size->"Источники недоступны · проверь сеть"
        0->"Видео не найдено"
        else->"Нет совпадений · недоступно $failed из "+checks.size
    }
}
// Reprobe only on a real network change, not on every signal-strength update.
@Composable internal fun networkEpoch():Int{
    val context=LocalContext.current
    var epoch by remember{mutableIntStateOf(0)}
    DisposableEffect(context){
        val cm=context.getSystemService(ConnectivityManager::class.java)
        val main=android.os.Handler(android.os.Looper.getMainLooper())
        var previous=cm.activeNetwork
        val refresh=Runnable{
            val next=cm.activeNetwork
            if(next!=previous){
                previous=next
                Routes20.resetNetwork();Playback15.clear();WebCatalog.clear();Pulse.reset()
                epoch++
            }
        }
        val callback=object:ConnectivityManager.NetworkCallback(){
            fun update(){main.removeCallbacks(refresh);main.postDelayed(refresh,750)}
            override fun onAvailable(network:Network)=update()
            override fun onLost(network:Network)=update()
        }
        runCatching{cm.registerDefaultNetworkCallback(callback)}
        onDispose{runCatching{cm.unregisterNetworkCallback(callback)};main.removeCallbacks(refresh)}
    }
    return epoch
}
internal object Pulse {
    @Volatile var report=""
    private val timing=mutableMapOf<WebProvider,Long>()
    @Synchronized fun reset(){timing.clear()}
    @Synchronized fun observe(row:CheckResult){
        if(row.option!=null||connectionIssue(row.status)){
            val before=timing[row.provider]?:2000
            timing[row.provider]=(before+if(row.option==null)18000 else row.elapsed.coerceIn(0,12000))/2
        }
    }
    @Synchronized fun cost(p:WebProvider)=timing[p]?:2000L
    fun diagnostics23(c:Context):String{
        val ms=history23.latency(Routes20.network(c),probeClock23())
        return if(ms==null)"NEXUS · ещё нет замеров" else "NEXUS · отклик источников ≈ $ms мс"
    }
    fun github():String{
        val conn=URL("https://api.github.com/").openConnection() as HttpURLConnection
        return try{
            conn.instanceFollowRedirects=false;conn.connectTimeout=4300;conn.readTimeout=4800
            conn.setRequestProperty("User-Agent","VESPER-Wormhole")
            "GitHub API · HTTP "+conn.responseCode
        }catch(e:Exception){"GitHub API · "+netReason(e)}finally{conn.disconnect()}
    }
}
