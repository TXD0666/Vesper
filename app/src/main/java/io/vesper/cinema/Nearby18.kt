@file:Suppress("DEPRECATION")
package io.vesper.cinema
import android.content.Context
import android.net.nsd.*
import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import java.io.*
import java.net.*
import java.security.*
import java.security.spec.*
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.spec.*
import kotlinx.coroutines.*

private const val type18="_vesper._tcp."
private fun fingerprint18(pub:ByteArray)=MessageDigest.getInstance("SHA-256").digest(pub).hex13().take(10).uppercase().chunked(5).joinToString(" ")
private fun oaep18(mode:Int,key:Key,bytes:ByteArray)=Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding").run{
    init(mode,key,OAEPParameterSpec("SHA-256","MGF1",MGF1ParameterSpec.SHA1,PSource.PSpecified.DEFAULT))
    doFinal(bytes)
}
internal object Nearby18{
    private var cleanup:(()->Unit)?=null
    private var expires=0L
    var pin by mutableStateOf("")
    var check by mutableStateOf("")
    private var remaining=0
    private var decision:ArrayBlockingQueue<Boolean>?=null
    @Synchronized fun stop(){
        cancel();cleanup?.invoke();cleanup=null
    }
    fun advertise(c:Context,port:Int){
        val manager=c.getSystemService(NsdManager::class.java)?:return
        val callback=object:NsdManager.RegistrationListener{
            override fun onRegistrationFailed(s:NsdServiceInfo,e:Int){}
            override fun onUnregistrationFailed(s:NsdServiceInfo,e:Int){}
            override fun onServiceRegistered(s:NsdServiceInfo){}
            override fun onServiceUnregistered(s:NsdServiceInfo){}
        }
        runCatching{
            manager.registerService(NsdServiceInfo().also{it.serviceName="VESPER "+android.os.Build.MODEL.take(28);it.serviceType=type18;it.port=port},NsdManager.PROTOCOL_DNS_SD,callback)
            cleanup={runCatching{manager.unregisterService(callback)};Unit}
        }
    }
    @Synchronized fun start(){
        cancel()
        expires=SystemClock.elapsedRealtime()+120000;remaining=3
        pin=(100000+SecureRandom().nextInt(900000)).toString()
    }
    @Synchronized fun cancel(){answer(false);pin="";remaining=0}
    @Synchronized fun answer(ok:Boolean){decision?.offer(ok);decision=null;check=""}
    fun accept(input:InputStream,out:OutputStream){
        val source=DataInputStream(input)
        val code=source.readInt().toString()
        val pub=ByteArray(source.readInt().also{require(it in 256..480)});source.readFully(pub)
        val k=KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(pub))
        require((k as java.security.interfaces.RSAPublicKey).modulus.bitLength()==2048)
        val reply=ArrayBlockingQueue<Boolean>(1)
        val key=Link.master
        synchronized(this){
            require(SystemClock.elapsedRealtime()<expires&&remaining>0&&pin!=""&&decision==null)
            remaining--
            if(remaining==0&&code!=pin)pin=""
            require(pin==code)
            pin="";decision=reply;check=fingerprint18(pub)
        }
        try{
            if(reply.poll(35,TimeUnit.SECONDS)==true&&key==Link.master){
                out.write(oaep18(Cipher.ENCRYPT_MODE,k,key.toByteArray()));out.flush()
            }
        }finally{synchronized(this){if(decision===reply)answer(false)}}
    }
    fun request(addr:String,code:String,confirm:(String)->Unit):String{
        val host=addr.substringBefore(':')
        require(local13(host)&&code.matches(Regex("[0-9]{6}")))
        val kp=KeyPairGenerator.getInstance("RSA").apply{initialize(2048)}.generateKeyPair()
        val bytes=kp.public.encoded
        confirm(fingerprint18(bytes))
        Socket().use{s->
            s.connect(InetSocketAddress(host,addr.substringAfter(':').toInt().also{require(it in 1024..65535)}),3200)
            s.soTimeout=39000
            DataOutputStream(s.getOutputStream()).apply{
                writeBytes("VESPER PAIR/1\r\n");writeInt(code.toInt());writeInt(bytes.size);write(bytes);flush()
            }
            val payload=ByteArray(256);DataInputStream(s.getInputStream()).readFully(payload)
            return (addr+":"+String(oaep18(Cipher.DECRYPT_MODE,kp.private,payload))).also{require(safeLink(it))}
        }
    }
}
@Composable internal fun CodeTV18(){
    val pin=Nearby18.pin
    val fingerprint=Nearby18.check
    DisposableEffect(Unit){onDispose{Nearby18.cancel()}}
    LaunchedEffect(pin){if(pin!=""){delay(120000);if(Nearby18.pin==pin)Nearby18.cancel()}}
    if(fingerprint!="")AlertDialog(onDismissRequest={Nearby18.cancel()},title={Text("Подключить телефон?")},text={Text("Сравни метку на телефоне и ТВ\n\n"+fingerprint+"\n\nРазреши управление только при полном совпадении.")},
        confirmButton={Button(onClick={Nearby18.answer(true)}){Text("Совпадает")}},
        dismissButton={TextButton(onClick={Nearby18.cancel()}){Text("Отклонить")}})
    else if(pin=="")Chip13("Подключить по коду"){Nearby18.start()}
    else Chip13("Код  "+pin+"  ·  2 мин  ·  Отмена"){Nearby18.cancel()}
}
@Composable internal fun FindTV18(connect:(String)->Unit){
    val ctx=LocalContext.current
    val scope=rememberCoroutineScope()
    val found=remember{mutableStateMapOf<String,String>()}
    var addr by remember{mutableStateOf("")}
    var code by remember{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    var note by remember{mutableStateOf("")}
    DisposableEffect(ctx){
        val manager=ctx.getSystemService(NsdManager::class.java)
        // Android TV 9–12 permits one active resolver at a time.
        val queue=kotlinx.coroutines.channels.Channel<NsdServiceInfo>(32)
        val present=mutableSetOf<String>()
        val resolver=scope.launch{
            for(s in queue){
                if(s.serviceName !in present)continue
                val result=CompletableDeferred<NsdServiceInfo?>()
                runCatching{manager.resolveService(s,object:NsdManager.ResolveListener{
                    override fun onResolveFailed(x:NsdServiceInfo,e:Int){result.complete(null)}
                    override fun onServiceResolved(x:NsdServiceInfo){result.complete(x)}
                })}.onFailure{result.complete(null)}
                val x=withTimeoutOrNull(4500){result.await()}?:continue
                val h=x.host?.hostAddress?:continue
                if(s.serviceName in present&&local13(h)&&x.port in 1024..65535)found[s.serviceName]=h+":"+x.port
            }
        }
        val listener=object:NsdManager.DiscoveryListener{
            override fun onDiscoveryStarted(t:String){}
            override fun onDiscoveryStopped(t:String){}
            override fun onStartDiscoveryFailed(t:String,e:Int){}
            override fun onStopDiscoveryFailed(t:String,e:Int){}
            override fun onServiceLost(s:NsdServiceInfo){scope.launch{present.remove(s.serviceName);found.remove(s.serviceName)}}
            override fun onServiceFound(s:NsdServiceInfo){
                if(s.serviceName.startsWith("VESPER "))scope.launch{present.add(s.serviceName);queue.trySend(s)}
            }
        }
        runCatching{manager.discoverServices(type18,NsdManager.PROTOCOL_DNS_SD,listener)}
        onDispose{resolver.cancel();queue.close();runCatching{manager.stopServiceDiscovery(listener)}}
    }
    Text("На ТВ включи LINK → Подключить по коду. Выбери свой ТВ или введи его локальный адрес. Используй только домашнюю сеть.",fontSize=14.sp)
    for((label,host) in found)OutlinedButton(onClick={addr=host},enabled=!busy){Text(label+" · "+host)}
    OutlinedTextField(addr,{addr=it.filter{ch->ch.isDigit()||ch=='.'||ch==':'}.take(21)},label={Text("Адрес ТВ с портом")},enabled=!busy)
    OutlinedTextField(code,{code=it.filter(Char::isDigit).take(6)},label={Text("6 цифр с ТВ")},enabled=!busy)
    Text(note,color=Color.White)
    Button(enabled=!busy&&code.length==6&&addr.contains(':'),onClick={
        busy=true;note="Запрос на ТВ…"
        scope.launch{
            try{
                val target=withContext(Dispatchers.IO){Nearby18.request(addr,code){fp->scope.launch{note="Сравни метку  "+fp+"  и подтверди на ТВ"}}}
                code="";note="";connect(target)
            }catch(_:Exception){note="Проверь адрес и создай новый код на ТВ."}
            finally{busy=false}
        }
    }){Text("Связать устройства")}
}
