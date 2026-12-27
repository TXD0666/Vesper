package io.vesper.cinema

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.net.URI
import org.json.JSONObject

internal data class Edition20(val number:String,val original:String,val year:String,val title:String,
    val genre:String,val host:String,val uuid:String,val stream:String,val language:String,
    val levels:String,val thumbnail:String,val seconds:Int,val licence:String){
    val page get()="https://$host/w/$uuid"
    val quality get()=levels.split(',').mapNotNull{it.toIntOrNull()}.distinct().sorted().joinToString(" / "){"$it"+"p"}
    val summary get()=listOf(language,quality,(seconds/60).toString()+" мин").joinToString(" · ")
    val label get()=if(host.endsWith(".education.fr"))"Éducation France" else host.removePrefix("video.")
    // A replacement may change its filename, never the film identity, origin or access policy.
    fun replacement(obj:JSONObject):String?{
        if(obj.optString("uuid")!=uuid||obj.optJSONObject("privacy")?.optInt("id")!=1||
           obj.optJSONObject("licence")?.optInt("id") !in 1..7||obj.optBoolean("nsfw",true)||
           obj.optBoolean("isLive",true)||kotlin.math.abs(obj.optLong("duration")-seconds)>3)return null
        val list=obj.optJSONArray("streamingPlaylists")?:return null
        for(i in 0 until list.length()){
            val uri=runCatching{URI(list.getJSONObject(i).getString("playlistUrl"))}.getOrNull()?:continue
            if(uri.scheme=="https"&&uri.host==URI(stream).host&&uri.port==-1&&uri.rawUserInfo==null&&
               uri.query==null&&uri.fragment==null&&uri.rawPath.startsWith(URI(stream).path.substringBeforeLast('/')+"/")&&
               uri.rawPath.substringAfterLast('/').matches(Regex("[a-zA-Z0-9_-]+[.]m3u8"))&&uri.normalize()==uri)return uri.toString()
        }
        return null
    }
}
internal object Direct20 {
    private val byStream=editions20.associateBy{it.stream}
    private val renewed=java.util.concurrent.ConcurrentHashMap<String,String>()
    val count=editions20.distinctBy{it.host}.size
    val movies=editions20.groupBy{it.number}.values.map{versions->
        val e=versions.first()
        val cover=versions.firstOrNull{it.thumbnail.isNotBlank()}?.let{"https://"+it.host+it.thumbnail}.orEmpty()
        CinemaEntry("pt20-"+e.number,e.title,e.original,e.year,genre=e.genre,
            source="PeerTube",streams=versions.map{it.stream},poster=cover,page=e.page,runtime=(e.seconds/60).toString())
    }
    fun info(url:String)=byStream[url]?:byStream[renewed[url]]
    fun forMovie(e:CinemaEntry):CinemaEntry{
        if(e.kind=="Сериал")return e
        val extra=movies.firstOrNull{sameWork(e,it)}?:return e
        return e.copy(streams=(e.streams+extra.streams).distinct())
    }
    fun refresh(url:String):String?{
        val item=info(url)?:return null
        val value=item.replacement(JSONObject(CinemaCatalog.publicPage("https://"+item.host+"/api/v1/videos/"+item.uuid,item.host)))?:return null
        if(value==url)return null
        renewed.entries.removeAll{it.value==item.stream}
        renewed[value]=item.stream
        return value
    }
    fun choices(url:String,all:List<String>):List<String>{
        val base=info(url)
        // Do not jump between different cuts or silently change the language.
        return listOf(url)+all.distinct().filter{other->
            val candidate=info(other)
            other!=url&&if(base==null)candidate==null else candidate!=null&&candidate.number==base.number&&
                candidate.language==base.language&&kotlin.math.abs(candidate.seconds-base.seconds)<=30
        }
    }
}

// Transient evidence, split by transport. Never keep addresses, search terms or SSIDs.
internal object Routes20 {
    private data class Stat(val at:Long,val failures:Int,val started:Boolean)
    private val recent=object:LinkedHashMap<String,Stat>(32,.75f,true){
        override fun removeEldestEntry(eldest:MutableMap.MutableEntry<String,Stat>?)=size>96
    }
    fun network(c:Context)=runCatching{
        val cm=c.getSystemService(ConnectivityManager::class.java)
        val caps=cm.getNetworkCapabilities(cm.activeNetwork)
        when{
            caps==null->"offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)->"vpn"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)->"mobile"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)->"wired"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)->"wifi"
            else->"other"
        }
    }.getOrDefault("other")
    fun host(url:String)=Direct20.info(url)?.host?:runCatching{URI(url).host}.getOrNull().orEmpty()
    @Synchronized fun event(net:String,host:String,ok:Boolean,now:Long=android.os.SystemClock.elapsedRealtime()){
        if(host.isBlank()||net=="offline")return
        val key="$net|$host"
        val prev=recent[key]?.takeIf{now-it.at in 0..900000}
        recent[key]=Stat(now,if(ok)0 else (prev?.failures?:0)+1,ok)
    }
    @Synchronized fun rank(net:String,host:String,now:Long=android.os.SystemClock.elapsedRealtime()):Int{
        val stat=recent["$net|$host"]?:return 0
        val age=now-stat.at
        return when{
            age !in 0..900000->0
            stat.started->3
            stat.failures>=2&&age<120000->-3
            age<60000->-1
            else->0
        }
    }
    // A site may play one title and reject the next. Keep per-page evidence in memory only.
    private val launches=object:LinkedHashMap<String,Pair<Long,Boolean>>(40,.75f,true){
        override fun removeEldestEntry(e:MutableMap.MutableEntry<String,Pair<Long,Boolean>>?)=size>120
    }
    @Synchronized fun observed(net:String,page:String,ok:Boolean,now:Long=android.os.SystemClock.elapsedRealtime()){
        if(net!="offline"&&WebProvider.entries.any{it.pageAllowed(page)})launches["$net|$page"]=now to ok
    }
    @Synchronized fun played(net:String,page:String,now:Long=android.os.SystemClock.elapsedRealtime()):Boolean?{
        val (at,ok)=launches["$net|$page"]?:return null
        return ok.takeIf{now-at in 0..(if(ok)900000L else 120000L)}
    }
    @Synchronized fun resetNetwork(){launches.clear();recent.clear()}
    fun priority(net:String,o:WebOption,preferred:String,now:Long):Int{
        val p=o.hit.provider
        val score=rank(net,p.domain,now)
        val start=played(net,o.hit.page,now)
        return when{
            o.playerCount<=0->-30
            start==false->-20
            score<0->score
            p.key==preferred->12
            start==true->10
            else->score+(if(p.eclipse)2 else 0)
        }
    }
    fun web(c:Context,items:List<WebOption>,preferred:String):List<WebOption>{
        val net=network(c)
        val now=android.os.SystemClock.elapsedRealtime()
        return items.sortedByDescending{
            val base=priority(net,it,preferred,now)
            if(base>=0&&it.hit.series&&it.hit.provider.key!=preferred)
                base+if("Серии" in Memory22.seen(c,it.hit.page))6 else if(it.hit.provider.eclipse)2 else 0
            else base
        }
    }
}
