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
import java.security.*
import android.content.pm.PackageManager
import android.content.pm.PackageInfo
import android.os.Build
import javax.crypto.*
import android.security.keystore.*
import android.util.Base64
import javax.crypto.spec.GCMParameterSpec


internal data class Release(val version:String,val code:Int,val asset:Long,val summary:String,val digest:String,val bytes:Long=0)
internal fun parseReleases(data:JSONArray,tv:Boolean,code:Int,experimental:Boolean=false):Release?{
    val re=Regex(if(tv)"VESPER-TV-([0-9.]+)-([0-9]+)[.]apk" else "VESPER-([0-9.]+)-([0-9]+)[.]apk")
    return buildList{
        for(i in 0 until data.length()){
            val r=data.getJSONObject(i)
            if(r.optBoolean("draft")||(!experimental&&r.optBoolean("prerelease")))continue
            val files=r.optJSONArray("assets")?:continue
            for(j in 0 until files.length()){
                val a=files.getJSONObject(j)
                val match=re.matchEntire(a.optString("name"))?:continue
                val next=match.groupValues[2].toIntOrNull()?:continue
                val hash=a.optString("digest").removePrefix("sha256:")
                if(next>code&&a.optLong("id")>0&&hash.matches(Regex("[a-f0-9]{64}")))
                    add(Release(match.groupValues[1],next,a.getLong("id"),r.optString("body").take(700),hash,a.optLong("size")))
            }
        }
    }.maxByOrNull{it.code}
}
internal fun ByteArray.hex13()=joinToString(""){"%02x".format(it)}
@Suppress("DEPRECATION")
internal object Core{
    const val max=96*1024*1024
    var offer by mutableStateOf<Release?>(null)
    var status by mutableStateOf("")
    var pending by mutableStateOf("")
    var busy by mutableStateOf(false)
    private fun prefs(c:Context)=c.getSharedPreferences("core13",0)
    private fun key():Key{
        val alias="core13"
        val ks=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
        return ks.getKey(alias,null)?:KeyGenerator.getInstance("AES","AndroidKeyStore").apply{
            init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes("GCM").setEncryptionPaddings("NoPadding").build())
        }.generateKey()
    }
    fun hasKey(c:Context)=prefs(c).contains("access")
    fun access(c:Context,text:String){
        val edit=prefs(c).edit()
        if(text.isBlank())edit.remove("access") else{
            val cipher=Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE,key())
            edit.putString("access",Base64.encodeToString(cipher.iv+cipher.doFinal(text.trim().toByteArray()),Base64.NO_WRAP))
        }
        edit.remove("last").apply()
        status=if(text.isBlank())"Ключ удалён" else "Ключ сохранён на устройстве"
    }
    private fun secret(c:Context):String{
        val raw=Base64.decode(prefs(c).getString("access",null)?:return "",Base64.NO_WRAP)
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,raw,0,12))
        return String(cipher.doFinal(raw.copyOfRange(12,raw.size)))
    }
    private fun file(c:Context)=File(File(c.filesDir,"updates").apply{mkdirs()},"next.apk")
    private fun info(c:Context)=c.packageManager.getPackageInfo(c.packageName,PackageManager.GET_SIGNATURES)
    private fun verify(c:Context,f:File,expected:Int?=null):PackageInfo{
        val current=info(c)
        val apk=c.packageManager.getPackageArchiveInfo(f.path,PackageManager.GET_SIGNATURES)?:error("Файл APK повреждён")
        require(apk.packageName==current.packageName){"Нужен APK для "+if(c.isTv)"VESPER TV" else "телефона"}
        require(apk.versionCode>current.versionCode&&(expected==null||apk.versionCode==expected)){"Не совпадает версия или уже установлено"}
        require(current.signatures?.isNotEmpty()==true&&current.signatures.contentEquals(apk.signatures)){"Чужая подпись"}
        return apk
    }
    @Synchronized fun receive(c:Context,input:InputStream,length:Int,expected:Release?=null):String{
        require(length==-1||length in 1..max)
        val dest=file(c)
        val tmp=File.createTempFile("core",".apk",c.cacheDir)
        try{
            var total=0
            val buf=ByteArray(32768)
            val h=MessageDigest.getInstance("SHA-256")
            tmp.outputStream().use{out->
                while(length<0||total<length){
                    val n=input.read(buf,0,if(length<0)buf.size else minOf(length-total,buf.size))
                    if(n<0)break
                    total+=n
                    require(total<=max)
                    h.update(buf,0,n);out.write(buf,0,n)
                }
                out.fd.sync()
            }
            require(length<0||total==length)
            val digest=h.digest().hex13()
            require(expected==null||digest==expected.digest){"SHA-256 не совпадает"}
            val apk=verify(c,tmp,expected?.code)
            check(tmp.renameTo(dest))
            prefs(c).edit().putString("sha",digest).apply()
            pending=apk.versionName.orEmpty()
            return pending
        }finally{tmp.delete()}
    }
    @Suppress("DEPRECATION")
    fun copyTv(c:Context,src:InputStream,file:File,r:Release?){
        val hash=MessageDigest.getInstance("SHA-256")
        file.outputStream().use{sink->
            val buf=ByteArray(65536);var total=0
            while(true){
                val n=src.read(buf);if(n<0)break
                total+=n;require(total<=max){"Размер APK превышает 96 МБ"}
                hash.update(buf,0,n);sink.write(buf,0,n)
            }
        }
        if(r!=null)require(hash.digest().hex13()==r.digest){"SHA-256 не совпадает"}
        val apk=c.packageManager.getPackageArchiveInfo(file.path,PackageManager.GET_SIGNATURES)?:error("Некорректный APK")
        require(apk.packageName==c.packageName&&apk.versionCode>=18&&(r==null||apk.versionCode==r.code)){"Выбери единый APK VESPER от 0.17.0"}
        val certs=info(c).signatures
        require(certs?.isNotEmpty()==true&&certs.contentEquals(apk.signatures)){"Отличается подпись APK"}
    }
    fun tvUpdate(c:Context,pair:String):String{
        val state=send14(pair,JSONObject().put("op","state"))
        val code=state.getInt("code")
        if(code<18)return "Установи универсальный VESPER на ТВ вручную один раз. Перенос данных — в настройках TRINITY."
        val item=request(c,null,code)?:return "У телевизора последняя версия"
        val file=File.createTempFile("tv-core",".apk",c.cacheDir)
        try{
            request(c,item,code,file)
            return send14(pair,JSONObject().put("op","apk"),file).getString("message")
        }finally{file.delete()}
    }
    private val downloadLock20=Any()
    private fun request(c:Context,r:Release?,remoteCode:Int?=null,target:File?=null):Release?{
        if(r==null||r.bytes<=0)return fetch20(c,r,remoteCode,target,null)
        synchronized(downloadLock20){
            val partial=PartialUpdate20(File(c.cacheDir,"updates20"),r)
            if(!partial.complete)fetch20(c,r,remoteCode,target,partial)
            try{
                partial.verified().inputStream().use{stream->
                    if(target==null)receive(c,stream,r.bytes.toInt(),r) else copyTv(c,stream,target,r)
                }
            }finally{partial.discard()}
            return null
        }
    }
    private fun fetch20(c:Context,r:Release?,remoteCode:Int?,target:File?,partial:PartialUpdate20?):Release?{
        var token=runCatching{secret(c)}.getOrDefault("")
        var url=URL("https://api.github.com/repos/TXD0666/Vesper/releases"+if(r==null)"?per_page=20" else "/assets/"+r.asset)
        repeat(4){
            require(url.protocol=="https"&&(url.host=="api.github.com"||url.host.endsWith(".githubusercontent.com")))
            val conn=url.openConnection() as HttpURLConnection
            try{
                conn.instanceFollowRedirects=false;conn.connectTimeout=8500;conn.readTimeout=16000
                conn.setRequestProperty("Accept",if(r==null)"application/vnd.github+json" else "application/octet-stream")
                conn.setRequestProperty("User-Agent","VESPER-Core")
                if(partial!=null){
                    conn.setRequestProperty("Accept-Encoding","identity")
                    if(partial.offset>0)conn.setRequestProperty("Range","bytes="+partial.offset+"-")
                }
                if(token.isNotBlank()&&url.host=="api.github.com")conn.setRequestProperty("Authorization","Bearer "+token)
                if(conn.responseCode==401&&token.isNotBlank()){token="";return@repeat}
                when(conn.responseCode){
                    301,302,307,308->url=URL(url,conn.getHeaderField("Location"))
                    416->{partial?.discard();error("Файл изменился. Повтори загрузку")}
                    200,206->return conn.inputStream.use{stream->
                        if(partial!=null){
                            partial.append(stream,conn.responseCode,conn.getHeaderField("Content-Range"),conn.contentLengthLong)
                            null
                        }else if(r!=null){if(target!=null)copyTv(c,stream,target,r)else receive(c,stream,conn.contentLength,r);null}
                        else {
                            val data=JSONArray(stream.bufferedReader().readText())
                            if(data.length()==0)error("GitHub доступен · релизов пока нет")
                            val experimental=prefs(c).getBoolean("preview",false)
                            val result=parseReleases(data,false,remoteCode?:info(c).versionCode,experimental)
                            if(result==null&&parseReleases(data,false,0,experimental)==null)error("GitHub доступен · подходящего APK с SHA-256 пока нет")
                            result
                        }
                    }
                    401->error("GitHub · 401 · проверь срок действия ключа")
                    403,429->error(if(conn.getHeaderField("X-RateLimit-Remaining")=="0")"GitHub · лимит запросов, повтори позже" else "GitHub · доступ ограничен. Проверь Contents: Read-only")
                    404->error(if(token.isBlank())"GitHub · не найден репозиторий или файл обновления." else "GitHub · 404 · проверь доступ к TXD0666/Vesper и наличие релиза")
                    else->error("GitHub · HTTP "+conn.responseCode)
                }
            }finally{conn.disconnect()}
        }
        error("Нет файла обновления")
    }
    suspend fun check(c:Context,auto:Boolean=false,download:Release?=null){
        if(busy)return
        val p=prefs(c)
        if(auto){
            pending=withContext(Dispatchers.IO){if(file(c).isFile)runCatching{verify(c,file(c)).versionName}.getOrNull().orEmpty() else ""}
            if(pending.isNotEmpty()||!p.getBoolean("auto",true)||System.currentTimeMillis()-p.getLong("last",0) in 0..21600000L)return
        }
        busy=true
        status=if(download==null)"Проверяем GitHub…" else "Загрузка и проверка…"
        try{
            val found=withContext(Dispatchers.IO){request(c,download)}
            if(download==null)p.edit().putLong("last",System.currentTimeMillis()).apply()
            offer=found?.takeUnless{auto&&it.code==p.getInt("skip",-1)}
            status=when{pending!=""->"Файл проверен";found==null->"Установлена последняя версия";else->"Доступна версия "+found.version}
        }catch(e:Exception){status=if(e is IllegalStateException||e is IllegalArgumentException)e.message.orEmpty().take(180) else if(e is java.io.IOException)netReason(e) else "Проверь ключ и формат релиза"}
        finally{busy=false}
    }
    fun later(c:Context,skip:Boolean){
        if(skip)offer?.let{prefs(c).edit().putInt("skip",it.code).apply()}
        offer=null;pending=""
    }
    suspend fun install(c:Context){
        if(busy)return
        busy=true
        try{
            if(Build.VERSION.SDK_INT>=26&&!c.packageManager.canRequestPackageInstalls()){
                status="Разреши установку и снова нажми «Установить»"
                c.startActivity(Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+c.packageName)))
                return
            }
            val apk=file(c)
            withContext(Dispatchers.IO){
                verify(c,apk)
                val hash=MessageDigest.getInstance("SHA-256").digest(apk.readBytes()).hex13()
                check(hash==prefs(c).getString("sha","")){"Файл изменился"}
                val data=JSONObject().put("films",JSONArray(Library(c).all().map{it.json()})).put("watch",JSONArray(CatalogVault.watchlist(c).map(CatalogVault::encode)))
                for(k in listOf("eclipse","nexus10","vesper_optics","rolls"))data.put(k,JSONObject(c.getSharedPreferences(k,0).all))
                val tmp=File(c.filesDir,"backup.tmp")
                tmp.writeText(data.toString());check(tmp.renameTo(File(c.filesDir,"before-update.json")))
            }
            val uri=androidx.core.content.FileProvider.getUriForFile(c,c.packageName+".updates",apk)
            c.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
        }catch(e:Exception){status=e.message.orEmpty().take(150).ifEmpty{"Не удалось начать установку"}}
        finally{busy=false}
    }
}
@Composable internal fun CorePrompt(){
    val c=LocalContext.current
    val scope=rememberCoroutineScope()
    LaunchedEffect(Unit){Core.check(c,true)}
    val r=Core.offer
    val ready=Core.pending
    if(ready.isNotBlank()||r!=null){
        val close={Core.later(c,false)}
        AlertDialog(onDismissRequest=close,title={Text("VESPER   /   "+ready.ifBlank{r?.version.orEmpty()})},
            text={Column(Modifier.verticalScroll(rememberScrollState())){Text(if(ready!="")"Подпись и версия проверены. Установку подтвердит Android." else listOf(if((r?.bytes?:0)>0)"%.1f МБ".format(r!!.bytes/1048576.0)else "",r?.summary.orEmpty()).joinToString("\n"));Text(Core.status,fontSize=13.sp)}},
            confirmButton={Button(enabled=!Core.busy,onClick={scope.launch{if(ready!="")Core.install(c)else Core.check(c,download=r)}}){Text(if(ready!="")"Установить" else "Загрузить")}},
            dismissButton={Row{if(ready=="")TextButton(onClick={Core.later(c,true)}){Text("Пропустить")};TextButton(onClick=close){Text("Позже")}}})
    }
}

