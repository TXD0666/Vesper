package io.vesper.cinema
import android.content.*
import android.net.Uri
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import org.json.JSONObject
import java.net.URLEncoder

internal object Services18{
    fun parse(link:String):Destination?{
        val str=link.trim().takeIf{it.length<=1536}?:return null
        val base=str.substringBefore('?').substringBefore('#').trimEnd('/')
        val yt=Regex("""https://(?:(?:www\.|m\.)?youtube\.com/(?:embed/|live/)|youtu\.be/)([a-zA-Z0-9_-]{11})""").matchEntire(base)
            ?.groupValues?.get(1)?:if(base in listOf("https://www.youtube.com/watch","https://m.youtube.com/watch","https://youtube.com/watch"))
                str.substringBefore('#').substringAfter('?',"").split('&').singleOrNull{it.startsWith("v=")}?.removePrefix("v=")?.takeIf{it.matches(Regex("""[a-zA-Z0-9_-]{11}"""))}
                else null
        if(yt!=null)return Destination("YouTube","https://www.youtube.com/watch?v="+yt,"https://www.youtube.com/embed/"+yt)
        Regex("""https://(?:(?:www\.)?vimeo\.com/|player\.vimeo\.com/video/)([1-9]\d{1,11})""").matchEntire(base)?.let{
            val id=it.groupValues[1]
            return Destination("Vimeo","https://vimeo.com/"+id,"https://player.vimeo.com/video/"+id)
        }
        Regex("""https://(?:(?:www\.)?dailymotion\.com/(?:embed/)?video/|dai\.ly/)([a-zA-Z0-9]{5,14})""").matchEntire(base)?.let{
            val id=it.groupValues[1]
            return Destination("Dailymotion","https://www.dailymotion.com/video/"+id,"https://www.dailymotion.com/embed/video/"+id)
        }
        Regex("""https://(?:(?:www\.|m\.)?ok\.ru)/(?:video/|videoembed/)([1-9]\d{2,18})""").matchEntire(base)?.let{
            val id=it.groupValues[1]
            return Destination("ОК Видео","https://ok.ru/video/"+id,"https://ok.ru/videoembed/"+id)
        }
        Regex("""https://kinescope\.io/(?:embed/)?([a-zA-Z0-9]{20,24})""").matchEntire(base)?.let{
            val id=it.groupValues[1]
            return Destination("Kinescope","https://kinescope.io/"+id,"https://kinescope.io/embed/"+id)
        }
        val rut=Regex("""https://(?:www\.)?rutube\.ru/(?:video|play/embed)/([a-f0-9]{32})""").matchEntire(base)
        if(rut!=null){
            val id=rut.groupValues[1]
            return Destination("RUTUBE","https://rutube.ru/video/"+id+"/","https://rutube.ru/play/embed/"+id+"/")
        }
        val vk=Regex("""https://(?:m\.|www\.)?(?:vk\.com|vkvideo\.ru)/video(-?[1-9][0-9]{0,15})_([1-9][0-9]{0,15})""").matchEntire(base)
            ?:Regex("""https://vk\.com/video_ext\.php\?oid=(-?[1-9][0-9]{0,15})&id=([1-9][0-9]{0,15})(?:&[^# ]*)?""").matchEntire(str)
            ?:return null
        val (oid,id)=vk.destructured
        return Destination("VK Видео","https://vkvideo.ru/video"+oid+"_"+id,"https://vk.com/video_ext.php?oid="+oid+"&id="+id)
    }
    fun query(movie:CinemaEntry)=URLEncoder.encode(listOf(movie.title,movie.year).joinToString(" ").trim(),"UTF-8")
    fun candidates(movie:CinemaEntry,raw:String):List<Pair<String,Destination>>{
        val results=JSONObject(raw).getJSONArray("results")
        val keys=listOf(movie.title,movie.original).map(::cleanTitle).filter{it.length>=3}
        return (0 until minOf(results.length(),40)).mapNotNull{idx->
            val row=results.optJSONObject(idx)?:return@mapNotNull null
            val name=row.optString("title").take(110)
            val length=row.optInt("duration")/60
            if(Regex("""(?i)трейлер|тизер|обзор|пересказ|реакция|фрагмент|нарезка|trailer|teaser|recap|review|explained|reaction|behind the scenes""").containsMatchIn(name))return@mapNotNull null
            if(length<40||length>360||row.optBoolean("is_adult")||row.optBoolean("is_deleted"))return@mapNotNull null
            if(movie.lengthMin>0&&kotlin.math.abs(length-movie.lengthMin)>maxOf(6,movie.lengthMin/10))return@mapNotNull null
            if(keys.none{it==cleanTitle(name)||movie.year.isNotBlank()&&cleanTitle(name).startsWith(it+movie.year)})return@mapNotNull null
            val d=parse("https://rutube.ru/video/"+row.optString("id")+"/")?:return@mapNotNull null
            (name+" · "+length+" мин") to d
        }.distinctBy{it.second.url}.take(4)
    }
}
@Composable internal fun ServicesPanel18(movie:CinemaEntry){
    val c=LocalContext.current
    val p=Saved18.prefs(c)
    val key="video18."+movie.drawKey
    var open by remember(key){mutableStateOf(false)}
    var saved by remember(key){mutableStateOf(Services18.parse(p.getString(key,"").orEmpty()))}
    val title=if(saved==null)"VK Видео, RUTUBE и другие сервисы" else "Сервисы    ·    "+saved?.name+"   ✓"
    if(c.isTv)Chip13(title){open=true}
    else OutlinedButton(onClick={open=true},modifier=Modifier.fillMaxWidth().heightIn(min=50.dp)){Text(title)}
    if(!open)return
    val scope=rememberCoroutineScope()
    var link by remember{mutableStateOf("")}
    var note by remember{mutableStateOf("")}
    var matches by remember{mutableStateOf(emptyList<Pair<String,Destination>>())}
    var busy by remember{mutableStateOf(false)}
    fun play(d:Destination){
        c.startActivity(Intent(c,StudioPlayerActivity::class.java).putExtra("embed",d.embed).putExtra("external",d.url)
            .putExtra("service",d.name).putExtra("title",movie.title))
    }
    fun external(url:String){
        runCatching{c.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}.onFailure{note="Установи приложение сервиса или браузер."}
    }
    val q=Services18.query(movie)
    fun pin(d:Destination){p.edit().putString(key,d.url).apply();saved=d;link="";play(d)}
    AlertDialog(onDismissRequest={open=false},containerColor=Color(0xff14141c),
        title={Text(movie.title+" · "+movie.year,color=Color.White,fontWeight=FontWeight.Bold,maxLines=2)},
        text={
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
                Text("Поиск по названию и году откроется в приложении сервиса или браузере. Вставь ссылку на ролик, чтобы открыть его здесь.",color=Color(0xffe6e5f1))
                saved?.let{d->
                    Button(onClick={play(d)}){Text("Смотреть · "+d.name)}
                    TextButton(onClick={p.edit().remove(key).apply();saved=null}){Text("Убрать сохранённую ссылку")}
                }
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    OutlinedButton(onClick={external("https://vkvideo.ru/?q="+q)},modifier=Modifier.weight(1f),contentPadding=PaddingValues(7.dp)){Text("VK Видео ↗")}
                    OutlinedButton(onClick={external("https://rutube.ru/search/?query="+q)},modifier=Modifier.weight(1f),contentPadding=PaddingValues(7.dp)){Text("RUTUBE ↗")}
                }
                var expanded191 by remember{mutableStateOf(false)}
                TextButton(onClick={expanded191=!expanded191}){Text(if(expanded191)"Свернуть" else "Ещё сервисы   ↗")}
                if(expanded191){
                    Text("Поиск у сервиса. Доступность фильма и подписка зависят от страны и аккаунта.",fontSize=13.sp,color=Color(0xffe6e2eb))
                    val original=URLEncoder.encode((movie.original.ifBlank{movie.title}+" "+movie.year).trim(),"UTF-8")
                    listOf("Кинопоиск" to "https://www.kinopoisk.ru/index.php?kp_query=$q",
                        "Иви" to "https://www.ivi.ru/search/?q=$q",
                        "YouTube" to "https://www.youtube.com/results?search_query=$original",
                        "Vimeo" to "https://vimeo.com/search?q=$original",
                        "Dailymotion" to "https://www.dailymotion.com/search/$original/videos",
                        "Internet Archive" to "https://archive.org/search?query=mediatype%3Amovies%20$original",
                        "JustWatch" to "https://www.justwatch.com/us/search?q=$original"
                    ).forEach{(service,url)->OutlinedButton(onClick={external(url)},modifier=Modifier.fillMaxWidth()){Text("$service ↗")}}
                }
                if(movie.kind!="Сериал")TextButton(enabled=!busy,onClick={
                    busy=true;note="Проверяем совпадения…"
                    scope.launch{
                        try{
                            matches=withContext(Dispatchers.IO){
                                Services18.candidates(movie,CinemaCatalog.json("https://rutube.ru/api/search/video/?query="+q+"&format=json",host="rutube.ru"))
                            }
                            note=if(matches.isEmpty())"Точных совпадений нет. Попробуй поиск на сайте." else "Возможные совпадения. Проверь название и длительность."
                        }catch(_:Exception){note="RUTUBE не ответил. Можно перейти на сайт или вставить ссылку."}
                        finally{busy=false}
                    }
                }){Text("Проверить RUTUBE в VESPER")}
                if(note.isNotEmpty())Text(note,color=Color.White)
                matches.forEach{(n,d)->OutlinedButton(onClick={pin(d)}){Text(n)}}
                Text("Сохранить видео из VK, RUTUBE, YouTube, Vimeo, ОК Видео, Kinescope или Dailymotion",fontSize=14.sp,color=Color.White)
                OutlinedTextField(link,{link=it.take(1536)},label={Text("Ссылка на видео")},singleLine=true,
                    colors=OutlinedTextFieldDefaults.colors(focusedTextColor=Color.White,unfocusedTextColor=Color.White))
                val d=Services18.parse(link)
                if(link.isNotBlank()&&d==null)Text("Подойдёт открытая ссылка на видео из VK Видео, RUTUBE, YouTube, Vimeo, ОК Видео, Kinescope или Dailymotion.",color=Color(0xffffc38e))
                Button(onClick={if(d!=null)pin(d)},enabled=d!=null){Text("Сохранить и открыть")}
                Text("Доступность, вход и качество зависят от сервиса. Ссылка сохраняется только на этом устройстве.",color=Color(0xffc7c7d7),fontSize=13.sp)
            }
        },confirmButton={TextButton(onClick={open=false}){Text("Закрыть")}})
}
@Composable internal fun Mini18(pair:String,show:()->Unit){
    var title by remember(pair){mutableStateOf("")}
    val scope=rememberCoroutineScope()
    val lifecycle=(LocalContext.current as? androidx.lifecycle.LifecycleOwner)?.lifecycle
    LaunchedEffect(pair){
        while(isActive&&safeLink(pair)){
            if(lifecycle==null||lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)){
                title=withContext(Dispatchers.IO){runCatching{send14(pair,JSONObject().put("op","state")).optString("now")}.getOrDefault("")}
            }
            delay(7000)
        }
    }
    if(title.isEmpty())return
    Row(Modifier.fillMaxWidth().padding(12.dp).background(Color(0xff191923),RoundedCornerShape(18.dp)).padding(8.dp),verticalAlignment=Alignment.CenterVertically){
        Text("На ТВ\n"+title,Modifier.weight(1f).clickable{show()}.padding(5.dp),color=Color.White,maxLines=3,fontSize=13.sp)
        for((label,op) in listOf("−10" to "left","▶Ⅱ" to "toggle","+10" to "right")){
            TextButton(onClick={scope.launch{if(!withContext(Dispatchers.IO){runCatching{send14(pair,JSONObject().put("op",op))}.isSuccess})title=""}},modifier=Modifier.width(50.dp),contentPadding=PaddingValues(1.dp)){Text(label)}
        }
    }
}
