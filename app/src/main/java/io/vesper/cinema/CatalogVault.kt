package io.vesper.cinema
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
// Store metadata only; remote playback URLs are resolved afresh.
object CatalogVault {
 private fun encode(e:CinemaEntry)=JSONObject().put("id",e.id).put("title",e.title).put("original",e.original).put("year",e.year).put("kind",e.kind).put("overview",e.overview.take(3000)).put("poster",e.poster).put("backdrop",e.backdrop).put("rating",e.rating).put("source",e.source.substringBefore(" · VESPER")).put("page",e.page)
 private fun decode(j:JSONObject)=CinemaEntry(j.getString("id"),j.getString("title"),j.optString("original"),j.optString("year"),j.optString("kind","Фильм"),j.optString("overview"),j.optString("poster"),j.optString("backdrop"),j.optString("rating"),j.optString("source"),j.optString("page"))
 private fun readArray(a:JSONArray)= (0 until a.length()).mapNotNull{runCatching{decode(a.getJSONObject(it))}.getOrNull()}
 private fun key(query:String,hasToken:Boolean)="q:"+hasToken+":"+query.trim().lowercase(Locale.ROOT).take(100)
 private fun prefs(c:Context)=c.getSharedPreferences("vesper_catalog_cache",Context.MODE_PRIVATE)
 fun read(c:Context,query:String,hasToken:Boolean):List<CinemaEntry> = runCatching{
 val o=JSONObject(prefs(c).getString(key(query,hasToken),"{}")?:"{}")
 if(System.currentTimeMillis()-o.optLong("time")>7L*24*60*60*1000)return emptyList()
 readArray(o.getJSONArray("entries"))
 }.getOrDefault(emptyList())
 @Synchronized fun save(c:Context,query:String,hasToken:Boolean,entries:List<CinemaEntry>){
 val safe=entries.filter{it.id.startsWith("tmdb-")||it.id.startsWith("tvmaze-")||it.id.startsWith("wiki-")||it.id.startsWith("apple-")||it.id.startsWith("index-")}.take(40)
 if(safe.isEmpty())return
 val p=prefs(c);val k=key(query,hasToken);val editor=p.edit()
 val keys=p.all.keys.filter{it.startsWith("q:")&&it!=k}
 if(keys.size>=24)keys.sortedBy{runCatching{JSONObject(p.getString(it,"{}")?:"{}").optLong("time")}.getOrDefault(0)}.take(keys.size-23).forEach{editor.remove(it)}
 val array=JSONArray();safe.forEach{array.put(encode(it))}
 editor.putString(k,JSONObject().put("time",System.currentTimeMillis()).put("entries",array).toString()).apply()
 }
 fun watchlist(c:Context):List<CinemaEntry> = runCatching{readArray(JSONArray(c.getSharedPreferences("vesper_watchlist",Context.MODE_PRIVATE).getString("items","[]")?:"[]"))}.getOrDefault(emptyList())
 @Synchronized fun toggle(c:Context,e:CinemaEntry){val list=watchlist(c).toMutableList();if(list.any{it.id==e.id})list.removeAll{it.id==e.id}else list.add(0,e);val a=JSONArray();list.take(500).forEach{a.put(encode(it))};c.getSharedPreferences("vesper_watchlist",Context.MODE_PRIVATE).edit().putString("items",a.toString()).apply()}
 fun clearCache(c:Context){prefs(c).edit().clear().apply()}
}
