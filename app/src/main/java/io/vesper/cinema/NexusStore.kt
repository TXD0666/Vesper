package io.vesper.cinema
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
data class NexusSource(val name:String,val url:String,val kind:String,val key:String="")
object NexusStore {
 private fun prefs(c:Context)=c.getSharedPreferences("vesper_sources",Context.MODE_PRIVATE)
 fun all(c:Context):List<NexusSource> = runCatching {val a=JSONArray(prefs(c).getString("list","[]")?:"[]");(0 until a.length()).mapNotNull{val o=a.optJSONObject(it)?:return@mapNotNull null;NexusSource(o.optString("name"),o.optString("url"),o.optString("kind"),o.optString("key")).takeIf{Obsidian.classify(it.url)==1}}}.getOrDefault(emptyList())
 private fun save(c:Context,s:List<NexusSource>){val a=JSONArray();s.take(30).forEach{a.put(JSONObject().put("name",it.name).put("url",it.url).put("kind",it.kind).put("key",it.key))};prefs(c).edit().putString("list",a.toString()).apply()}
 fun add(c:Context,s:NexusSource){require(Obsidian.classify(s.url)==1);require(s.kind in MediaServers.kinds||Feed191.valid(s)||s.kind in listOf("catalog","m3u","website"));save(c,(all(c).filterNot{it.url==s.url}+s).takeLast(30))}
 fun remove(c:Context,s:NexusSource)=save(c,all(c).filterNot{it.url==s.url})
 // Extended M3U media libraries only; HLS master/media manifests are individual video URLs.
 fun playlist(base:String,raw:String,name:String):List<CinemaEntry>{
 if(raw.lineSequence().any{it.startsWith("#EXT-X-")})return emptyList()
 val out=mutableListOf<CinemaEntry>();var title="";var poster="";var year=""
 for(line0 in raw.lineSequence().take(4000)){
 val line=line0.trim()
 if(line.startsWith("#EXTINF:")){
 title=line.substringAfterLast(',').trim().take(160)
 poster=Regex("tvg-logo=\"([^\"]+)\"").find(line)?.groupValues?.get(1).orEmpty().takeIf{Obsidian.classify(it)==1}.orEmpty()
 year=Regex("\\((19[0-9]{2}|20[0-9]{2})\\)$").find(title)?.groupValues?.get(1).orEmpty()
 if(year.isNotBlank())title=title.substringBeforeLast('(').trim()
 }else if(line.isNotBlank()&&!line.startsWith("#")&&title.isNotBlank()){
 val url=runCatching{URL(URL(base),line).toString()}.getOrDefault("")
 if(Obsidian.classify(url)==1)out.add(CinemaEntry("m3u-"+base.hashCode()+"-"+out.size,title,year=year,poster=poster,source=name,streams=listOf(url)))
 title="";poster="";year="";if(out.size>=500)break
 }
 }
 return out
 }
}
