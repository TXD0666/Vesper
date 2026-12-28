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
import java.net.*
import java.io.*
import java.util.UUID
import java.util.concurrent.*
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

internal fun local13(ip:String):Boolean{
    if(!ip.matches(Regex("[0-9]{1,3}([.][0-9]{1,3}){3}")))return false
    val a=ip.split('.').map{it.toInt()}
    return a.all{it in 0..255}&&(a[0]==10||a[0]==192&&a[1]==168||a[0]==172&&a[1] in 16..31)
}
internal fun safeLink(s:String):Boolean{
    val a=s.split(':')
    return a.size==3&&local13(a[0])&&(a[1].toIntOrNull()?:0) in 1024..65535&&a[2].matches(Regex("[a-f0-9]{32}"))
}
internal fun packSync(c:Context):JSONObject{
    val films=Library(c).all().filter{f->f.lastPlayed>0&&WebProvider.entries.any{it.pageAllowed(f.url)}}.sortedByDescending{it.lastPlayed}.take(80)
    fun item(e:CinemaEntry)=JSONObject().put("name",e.title.take(130)).put("year",e.year).put("kind",e.kind).put("original",e.original.take(130))
    var budget=900
    return JSONObject().put("saved",JSONArray(CatalogVault.watchlist(c).take(100).map(::item))).put("history",JSONArray(films.map{
        val row=item(it.entry()).put("page",it.url).put("position",it.position).put("duration",it.duration)
            .put("season",it.webSeason).put("episode",it.webEpisode).put("time",it.lastPlayed)
        Memory22.sync(c,it,row,minOf(160,budget))
        budget-=row.optJSONArray("parts22")?.length()?:0
        row
    }))
}
internal fun linkedMovie(o:JSONObject):CinemaEntry{
    val title=o.getString("name").take(130).trim()
    val year=o.optString("year").take(4)
    require(title.isNotEmpty())
    val kind=o.optString("kind").takeIf{it in listOf("Фильм","Сериал","Мультфильм")}?: "Фильм"
    val id=UUID.nameUUIDFromBytes((title+year+kind).toByteArray())
    return CinemaEntry("link-$id",title,o.optString("original").take(130),year,kind)
}
@Synchronized internal fun acceptSync(c:Context,data:JSONObject){
    val library=Library(c)
    val existing=CatalogVault.watchlist(c).toMutableList()
    val a=data.getJSONArray("saved")
    for(i in 0 until minOf(a.length(),100)){
        val e=linkedMovie(a.getJSONObject(i))
        if(existing.size<500&&existing.none{it.drawKey==e.drawKey}){CatalogVault.toggle(c,e);existing.add(e)}
    }
    val b=data.getJSONArray("history")
    for(i in 0 until minOf(b.length(),80)){
        val row=b.getJSONObject(i)
        val e=linkedMovie(row)
        val page=row.optString("page")
        if(WebProvider.entries.none{it.pageAllowed(page)})continue
        val old=library.all().firstOrNull{f->f.entry().drawKey==e.drawKey&&WebProvider.entries.any{it.pageAllowed(f.url)}}
        val time=row.optLong("time").coerceAtMost(System.currentTimeMillis())
        Memory22.receive(c,e,row,page,time>(old?.lastPlayed?:0L))
        if(time<=(old?.lastPlayed?:0L))continue
        val duration=row.optLong("duration").coerceIn(0,86400000L)
        library.upsert((old?:Film(title=e.title,url=page,year=e.year,kind=e.kind,catalogId=e.id,original=e.original))
            .copy(lastPlayed=time,position=row.optLong("position").coerceIn(0,duration),duration=duration,url=page,
                webSeason=row.optInt("season").coerceIn(0,999),webEpisode=row.optInt("episode").coerceIn(0,9999)))
    }
}
internal class Ballot{
    var pair=listOf<String>()
    var uid=""
    private val votes=mutableMapOf<String,Int>()
    @Synchronized fun begin(titles:List<String>){
        uid=UUID.randomUUID().toString();pair=titles;votes.clear()
    }
    @Synchronized fun cast(id:String,user:String,side:Int):Boolean{
        if(id!=uid||side !in 0..1||pair.size!=2||votes.size>=100&&user !in votes)return false
        votes[user]=side;return true
    }
    @Synchronized fun counts()=listOf(votes.values.count{it==0},votes.values.count{it==1})
    @Synchronized fun json()=JSONObject().put("pair",JSONArray(pair)).put("round",uid).put("counts",JSONArray(counts()))
}
private fun InputStream.line13():String{
    val s=StringBuilder()
    while(s.length<=4096){
        val b=read()
        require(b>=0)
        if(b==10)return s.toString().trimEnd()
        s.append(b.toChar())
    }
    error("header")
}
private fun InputStream.body13(n:Int):String{
    require(n in 0..262144)
    val bytes=ByteArray(n);DataInputStream(this).readFully(bytes);return String(bytes,Charsets.UTF_8)
}
internal object Link{
    @Volatile private var socket:ServerSocket?=null
    private val handler by lazy{Handler(Looper.getMainLooper())}
    private val workers=ThreadPoolExecutor(4,4,30,TimeUnit.SECONDS,ArrayBlockingQueue(8))
    var address by mutableStateOf("")
    var issue by mutableStateOf("")
    var master by mutableStateOf("")
    var guest by mutableStateOf("")
    var revision by mutableIntStateOf(0)
    var player:((String)->Unit)?=null
    var dispatch:((String,JSONObject)->Unit)?=null
    val game=Ballot()
    @Volatile private var expires=0L
    private fun token()=UUID.randomUUID().toString().replace("-","")
    @Synchronized fun close(){
        Nearby18.stop()
        FileReceiver.session?.close();ScreenServer.active?.client?.close();socket?.close();socket=null;address="";master="";guest="";issue=""
    }
    @Synchronized fun open(c:Context){
        if(socket!=null)return
        try{
            val app=c.applicationContext
            val net=app.getSystemService(android.net.ConnectivityManager::class.java)
            val ip=net.getLinkProperties(net.activeNetwork)?.linkAddresses?.mapNotNull{it.address.hostAddress}?.firstOrNull(::local13)
                ?:NetworkInterface.getNetworkInterfaces().toList().filter{it.name.startsWith("wlan")||it.name.startsWith("eth")}.flatMap{it.inetAddresses.toList()}.mapNotNull{it.hostAddress}.firstOrNull(::local13)
                ?:error("LAN")
            val server=ServerSocket(0,10,InetAddress.getByName(ip))
            val host=ip+":"+server.localPort
            socket=server;address=host;master=token();guest=token();issue=""
            expires=android.os.SystemClock.elapsedRealtime()+6*3600000L
            if(c.isTv)Nearby18.advertise(app,server.localPort)
            server.soTimeout=5000
            kotlin.concurrent.thread(name="VESPER LINK",isDaemon=true){
                while(server===socket&&android.os.SystemClock.elapsedRealtime()<expires){
                    try{
                        val client=server.accept()
                        try{workers.execute{client.use{runCatching{if(server===socket)serve(app,it,host)}}}}catch(e:Exception){client.close()}
                    }catch(_:SocketTimeoutException){}catch(_:IOException){break}
                }
                synchronized(this){if(socket===server)close()}
            }
        }catch(e:Exception){issue="Нужна домашняя сеть Wi-Fi или Ethernet с IPv4"}
    }
    private fun serve(c:Context,s:Socket,host:String){
        if(!local13(s.inetAddress.hostAddress.orEmpty()))return
        s.soTimeout=12000
        val input=s.getInputStream().buffered()
        val out=s.getOutputStream()
        fun reply(body:String,html:Boolean=false,code:Int=200){
            val bytes=body.toByteArray()
            val mime=if(html)"text/html" else "application/json"
            out.write(("HTTP/1.1 "+code+" Response\r\nCache-Control: no-store\r\nX-Frame-Options: DENY\r\nReferrer-Policy: no-referrer\r\nContent-Type: "+mime+"; charset=utf-8\r\nContent-Length: "+bytes.size+"\r\nConnection: close\r\n\r\n").toByteArray())
            out.write(bytes);out.flush()
        }
        val first=input.line13()
        if(c.isTv&&first==FILE14){FileReceiver.accept(s,input,master);return}
        if(c.isTv&&first==RelayWire.HELLO){
            ScreenServer.accept(s,input,master)
            return
        }
        var secure:RelayWire?=null
        val data:JSONObject
        val owner:Boolean
        val key:String
        if(first=="VESPER PAIR/1"&&c.isTv){Nearby18.accept(input,out);return}
        if((first==CONTROL14||first=="VESPER PARTY/1")&&c.isTv){
            owner=first==CONTROL14
            key=if(owner)master else guest
            val wire=RelayWire.connect(input,out,key,false,if(owner)"control" else "party")
            secure=wire
            val (type,payload)=wire.read()
            require(type==6&&payload.size<=400000&&(if(owner)master else guest)==key)
            data=JSONObject(String(payload))
            if(owner&&data.optString("op")=="apk"){
                val msg=try{receive14(c,wire,data.getInt("size"))}catch(e:Exception){e.message?.take(100)?:"APK отклонён"}
                wire.write(8,JSONObject().put("message",msg).toString().toByteArray());return
            }
        }else{
            val line=first.split(" ")
            val headers=mutableMapOf<String,String>()
            var bytes=0
            while(true){
                val header=input.line13()
                if(header.isEmpty())break
                bytes+=header.length;require(bytes<=16384)
                headers[header.substringBefore(":").lowercase()]=header.substringAfter(":").trim()
            }
            if(headers["host"]!=host||headers["origin"]?.let{it!="http://"+host}==true){reply("{}",code=403);return}
            if(line[0]=="GET"&&line[1] in listOf("/","/?party")){reply(c.assets.open("remote.html").bufferedReader().use{it.readText()},true);return}
            key=headers["x-vesper"].orEmpty()
            owner=key.isNotEmpty()&&key==master
            if(key.isEmpty()||!owner&&(key!=guest||line[1]!="/control")||line[0]!="POST"||line[1] !in listOf("/control","/install")){
                reply("{}",code=403);return
            }
            val n=headers["content-length"]?.toIntOrNull()?:0
            if(owner&&line[1]=="/install"){
                require(n in 1..Core.max)
                val msg=try{"Проверено · "+Core.receive(c,input,n)+". Подтверди на экране."}catch(e:Exception){if(e is IllegalArgumentException||e is IllegalStateException)e.message else "Ошибка загрузки"}
                reply(JSONObject().put("message",msg).toString());return
            }
            data=JSONObject(input.body13(n))
        }
        fun respond(row:JSONObject){
            if(secure!=null)secure.write(8,row.toString().toByteArray())else reply(row.toString())
        }
        val op=data.getString("op")
        if(!owner&&op !in listOf("state","vote")){reply("{}",code=403);return}
        if(owner&&secure!=null&&op=="probe"){
            respond(JSONObject().put("ok",true));return
        }
        if(op=="vote")game.cast(data.optString("round"),s.inetAddress.hostAddress.orEmpty(),data.optInt("side"))
        if(owner&&op=="pick"&&secure!=null){
            data.optJSONObject("handoff")?.let{h->
                if(sameWork(linkedMovie(h),linkedMovie(data))){
                    acceptSync(c,JSONObject().put("saved",JSONArray()).put("history",JSONArray().put(h)))
                    handler.post{revision++}
                }
            }
        }
        if(owner&&op=="sync"){
            acceptSync(c,data);handler.post{revision++};respond(packSync(c));return
        }
        if(owner&&op in listOf("left","right","up","down","ok","back","toggle","audio","quality","subs","louder","quieter","source","search","home","pick","update")){
            handler.post{
                if(master==key){
                    val f=player
                    if(f!=null)f(op) else dispatch?.invoke(op,data)
                }
            }
        }
        val replyData=game.json().put("owner",owner).put("tv",c.isTv)
        if(owner)replyData.put("report",Pulse.report).put("ready",ScreenServer.launch!=null).put("network",NetworkStatus.describe(c)).put("relay",true).put("relayClock",1)
        if(owner&&secure!=null&&player!=null)replyData.put("now",Now15.label)
        if(owner)replyData.put("version","0.23.0").put("code",29).put("device",android.os.Build.MODEL)
        respond(replyData)
    }
    fun paired(c:Context)=c.getSharedPreferences("core13",0).getString("paired","").orEmpty()
    suspend fun push(c:Context,connection:String,data:JSONObject)=withContext(Dispatchers.IO){
        val reply=send14(connection,data)
        if(data.optString("op")=="sync"){acceptSync(c,reply);handler.post{revision++}}
        reply
    }
}
class PairActivity:ComponentActivity(){
    override fun onCreate(state:android.os.Bundle?){
        super.onCreate(state)
        val target=intent.data?.lastPathSegment.orEmpty()
        if(!safeLink(target)){finish();return}
        setContent{
            val scope=rememberCoroutineScope()
            var msg by remember{mutableStateOf("Подключить пульт к "+target.substringBeforeLast(":")+"? Подтверждай только адрес своего телевизора.")}
            MaterialTheme(colorScheme=darkColorScheme()){
                AlertDialog(onDismissRequest={finish()},title={Text("VESPER   /   LINK")},text={Text(msg)},
                    dismissButton={TextButton(onClick={finish()}){Text("Отмена")}},
                    confirmButton={Button(onClick={scope.launch{
                        try{
                            val r=Link.push(this@PairActivity,target,JSONObject().put("op","state"))
                            require(r.optBoolean("owner")&&r.optBoolean("tv"))
                            Saved18.add(this@PairActivity,target,r.optString("device","Телевизор"))
                            Link.revision++
                            startActivity(Intent(this@PairActivity,NocturneActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
                            finish()
                        }catch(_:Exception){msg="Не удалось подключиться. Проверь Wi-Fi и QR-код."}
                    }}){Text("Подключить")}})
            }
        }
    }
}

