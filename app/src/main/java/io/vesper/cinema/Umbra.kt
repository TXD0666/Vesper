package io.vesper.cinema
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import org.json.*
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.input.PasswordVisualTransformation
import android.media.MediaCodecList
import android.os.Build
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.BarcodeFormat

@Composable internal fun QR13(guest:Boolean,size:Int){
    val key=if(guest)Link.guest else Link.master
    if(Link.address==""||key.isBlank())return
    val code=remember(key){
        val m=QRCodeWriter().encode("http://"+Link.address+"/#"+key,BarcodeFormat.QR_CODE,420,420)
        val a=IntArray(420*420){if(m[it%420,it/420])android.graphics.Color.BLACK else -1}
        android.graphics.Bitmap.createBitmap(a,420,420,android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
    }
    Image(code,if(guest)"Голосование" else "Личный QR",Modifier.size(size.dp).clip(RoundedCornerShape(12.dp)))
}
@Composable internal fun PairButton(e:CinemaEntry,canMirror:Boolean,start:()->Unit){
    val ctx=LocalContext.current
    val pair=remember(Link.revision){Link.paired(ctx)}
    if(pair.isEmpty())return
    val scope=rememberCoroutineScope()
    var msg by remember(e.id){mutableStateOf("")}
    var visible by remember(e.id){mutableStateOf(false)}
    OutlinedButton(modifier=Modifier.fillMaxWidth(),onClick={visible=!visible}){Text(if(visible)"Скрыть варианты" else "Смотреть на телевизоре")}
    if(visible){
        Column(verticalArrangement=Arrangement.spacedBy(7.dp)){
            Text("CONNECT    /    "+pair.substringBeforeLast(":"),color=MaterialTheme.colorScheme.primary)
            Button(onClick=start,enabled=canMirror,modifier=Modifier.fillMaxWidth()){Text("RELAY   ·   Через телефон")}
            Text(if(canMirror)"Видео запускается на телефоне. Подтверди показ экрана в плеере. Оставь экран включённым." else "Сначала дождись доступного видео на телефоне.",fontSize=13.sp)
            OutlinedButton(modifier=Modifier.fillMaxWidth(),onClick={scope.launch{
                msg="Проверяем телевизор…"
                msg=try{
                    val state=Link.push(ctx,pair,JSONObject().put("op","state"))
                    if(!state.optBoolean("ready"))"Открой VESPER на ТВ и закрой текущий плеер" else{
                        val row=JSONObject().put("op","pick").put("name",e.title).put("original",e.original).put("year",e.year).put("kind",e.kind)
                        val last=withContext(Dispatchers.IO){packSync(ctx).getJSONArray("history")}
                        for(i in 0 until last.length()){
                            val prev=last.getJSONObject(i)
                            if(sameWork(linkedMovie(prev),e)){row.put("handoff",prev);break}
                        }
                        Link.push(ctx,pair,row)
                        "Команда отправлена · ТВ ищет видео самостоятельно"
                    }
                }catch(_:Exception){"Открой LINK на ТВ и свяжи устройства заново"}
            }}){Text("DIRECT   ·   Запустить на самом ТВ")}
            if(msg.isNotEmpty())Text(msg,fontSize=14.sp)
        }
    }
}
internal suspend fun diagnose13(c:Context)=withContext(Dispatchers.IO){
    val github=async{Pulse.github()}
    val codecs=runCatching{MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.filterNot{it.isEncoder}.flatMap{it.supportedTypes.toList()}.toSet()}.getOrDefault(emptySet())
    val d=System.nanoTime()
    val rate=runCatching{
        val conn=java.net.URL("https://www.kinoafisha.info/rating/movies/").openConnection()
        conn.connectTimeout=6000;conn.readTimeout=7000
        val n=conn.getInputStream().use{inp->
            val buf=ByteArray(8192);var k=0
            while(k<512000){val b=inp.read(buf);if(b<0)break;k+=b};k
        }
        val elapsed=(System.nanoTime()-d)/1000000L
        "Страница каталога · "+elapsed+" мс · "+String.format("%.1f",n*0.008/maxOf(1L,elapsed))+" Мбит/с"
    }.getOrDefault("Каталог недоступен")
    val names=mapOf("video/avc" to "H.264","video/hevc" to "HEVC","video/x-vnd.on2.vp9" to "VP9","video/av01" to "AV1")
    val checks=NexusPrefs.read(c).enabled.map{p->async{val r=WebCatalog.find(p,RebornIndex.featured.first(),true);p.label+" · "+r.status+" · "+r.elapsed+" мс"+when{Playback15.score(p)>0->" · Был запуск";Playback15.score(p)<0->" · Сбой плеера";else->""}}}.awaitAll()
    listOf(Build.MANUFACTURER+" "+Build.MODEL+" · Android "+Build.VERSION.RELEASE,Build.SUPPORTED_ABIS.joinToString(),
        NetworkStatus.describe(c),"Декодеры · "+names.filterKeys{it in codecs}.values.joinToString(),
        "WebView · "+if(Build.VERSION.SDK_INT>=26)android.webkit.WebView.getCurrentWebViewPackage()?.versionName.orEmpty() else "системный",
        rate,github.await(),"SHIELD · запросов заблокировано за сеанс "+Shield.count.get(),"NEXUS · Интерстеллар",*checks.toTypedArray()).joinToString("\n").also{Pulse.report=it}
}
@Composable internal fun Access13(){
    val c=LocalContext.current
    val scope=rememberCoroutineScope()
    val p=remember{c.getSharedPreferences("core13",0)}
    var auto by remember{mutableStateOf(p.getBoolean("auto",true))}
    var enter by remember{mutableStateOf(false)}
    var token by remember{mutableStateOf("")}
    var key by remember{mutableStateOf(Core.hasKey(c))}
    Text("CORE   /   Обновления",fontWeight=FontWeight.Bold)
    var preview by remember{mutableStateOf(p.getBoolean("preview",false))}
    Text("TXD0666/Vesper   ·   "+if(key)"Ключ сохранён" else "Обновления доступны без ключа.",fontSize=14.sp)
    Row(verticalAlignment=Alignment.CenterVertically){Text("Тестовые релизы",Modifier.weight(1f));Switch(preview,{preview=it;p.edit().putBoolean("preview",it).remove("last").apply()})}
    Row(verticalAlignment=Alignment.CenterVertically){Text("Проверять при запуске",Modifier.weight(1f));Switch(auto,{auto=it;p.edit().putBoolean("auto",it).apply()})}
    Button(onClick={scope.launch{Core.check(c)}},enabled=!Core.busy){Text("Проверить обновления")}
    if(Core.status!="")Text(Core.status,fontSize=14.sp)
    TextButton(onClick={enter=!enter;token=""}){Text(if(key)"Ключ GitHub · сохранён" else "Ключ GitHub · необязательно")}
    if(enter){
        Text("Для TXD0666/Vesper достаточно fine-grained token с Contents: Read-only. Ключ хранится зашифрованным на этом устройстве. Для передачи через LINK ключ не нужен.",fontSize=13.sp)
        OutlinedTextField(token,{token=it.take(400)},singleLine=true,visualTransformation=PasswordVisualTransformation(),label={Text("Ключ только для чтения")})
        TextButton(onClick={runCatching{Core.access(c,token);token="";key=Core.hasKey(c);enter=false}.onFailure{Core.status="Хранилище ключей недоступно"}}){Text(if(token.isBlank())"Удалить ключ" else "Сохранить")}
    }
}
@Composable internal fun UmbraSettings(store:EclipsePrefs){
    val c=LocalContext.current
    val scope=rememberCoroutineScope()
    var panel by remember{mutableStateOf("")}
    var report by remember{mutableStateOf("")}
    var note by remember{mutableStateOf("")}
    val rev=store.rev
    val pair=remember(Link.revision){Link.paired(c)}
    SettingRow("Эпоха кино",epochs[store.era]){panel="Эпоха кино"}
    SettingRow("SHIELD",if(store.bool("shield",true))"Защита включена" else "Отключена"){panel="SHIELD"}
    SettingRow("CONNECT   /   LINK",if(pair.isBlank())"Пульт и передача APK" else "Синхронизация с ТВ"){panel="LINK"}
    SettingRow("CORE","Обновления и доступ к GitHub"){panel="CORE"}
    SettingRow("PULSE   /   Диагностика","Проверить все сайты на «Интерстелларе»"){panel="Диагностика";report="Проверяем…";scope.launch{report=runCatching{diagnose13(c)}.getOrDefault("Сеть недоступна")}}
    if(panel.isNotEmpty())VesperSheet(panel,{panel=""},true){
        when(panel){
            "CORE"->Access13()
            "Диагностика"->{Text(report);TextButton(onClick={c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,report),"Отчёт"))}){Text("Поделиться отчётом")}}
            "LINK"->{
                Text("На телевизоре открой LINK, сканируй личный QR камерой и выбери «Связать с приложением VESPER».")
                if(pair!=""){
                    Text(pair.substringBeforeLast(":"))
                    ConnectPanel14(pair)
                    Text("Объединим списки «Хочу посмотреть» и последние позиции веб-фильмов. Только в доверенной сети Wi-Fi.")
                    Button(onClick={scope.launch{
                        note=try{sync14(c,pair);"Списки и прогресс объединены"}catch(_:Exception){"Открой QR на ТВ и подключись снова"}
                    }}){Text("Синхронизировать")}
                    TextButton(onClick={c.getSharedPreferences("core13",0).edit().remove("paired").remove("sync14").apply();Link.revision++;note=""}){Text("Забыть ТВ")}
                    Text(note)
                }
                if(Link.address.isNotBlank()){QR13(false,172);TextButton(onClick={Link.close()}){Text("Закрыть приём")}}
                else Button(onClick={scope.launch{withContext(Dispatchers.IO){Link.open(c)}}}){Text("Принять APK с другого устройства")}
                Text(Link.issue)
            }
            "Эпоха кино"->{
                Text("Поиск и рейтинги сохраняют все годы. Фильтры годов в режимах важнее общей настройки.")
                epochs.forEachIndexed{i,t->TextButton(onClick={store.epoch(i)}){Text((if(i==store.era)"✓  " else "")+t)}}
                if(store.era==4){
                    Text("С ${store.low} по ${store.high}")
                    Slider(store.low.toFloat(),{store.epoch(4,minOf(it.toInt(),store.high),store.high)},valueRange=1900f..yearNow.toFloat())
                    Slider(store.high.toFloat(),{store.epoch(4,store.low,maxOf(it.toInt(),store.low))},valueRange=1900f..yearNow.toFloat())
                }
                LineChoice("Без мультфильмов в рекомендациях",store.bool("noCartoon14")){store.set("noCartoon14",it)}
                TextButton(onClick={store.saveList("more",emptyList())}){Text("Сбросить «Больше такого» · "+store.loadList("more").size)}
                TextButton(onClick={store.saveList("less",emptyList())}){Text("Сбросить «Меньше такого» · "+store.loadList("less").size)}
            }
            else->{
                LineChoice("Фильтровать рекламу",store.bool("shield",true)){store.set("shield",it)}
                Text("Скрываем баннеры и нажимаем доступную кнопку пропуска. Если видео не стартует, отключи защиту для этого сайта и открой фильм заново.")
                for(p in WebProvider.entries)LineChoice(p.label,store.bool("shield."+p.key,true)){store.set("shield."+p.key,it)}
            }
        }
    }
}
