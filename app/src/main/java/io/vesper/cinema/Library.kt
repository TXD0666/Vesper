package io.vesper.cinema
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
data class Film(val id:String=UUID.randomUUID().toString(),val title:String,val url:String,val note:String="",val favorite:Boolean=false,val position:Long=0,val duration:Long=0,val lastPlayed:Long=0,val poster:String="",val backdrop:String="",val original:String="",val year:String="",val kind:String="Фильм",val catalogId:String="",val alternatives:List<String> = emptyList()){
 fun entry()=CinemaEntry(catalogId.ifBlank{id},title,original,year,kind,note,poster,backdrop,source=note,streams=(listOf(url)+alternatives).filter{Obsidian.classify(it)==1}.distinct())
 fun json()=JSONObject().put("id",id).put("title",title).put("url",url).put("note",note).put("favorite",favorite).put("position",position).put("duration",duration).put("lastPlayed",lastPlayed).put("poster",poster).put("backdrop",backdrop).put("original",original).put("year",year).put("kind",kind).put("catalogId",catalogId).put("alternatives",JSONArray(alternatives))
 companion object {fun from(j:JSONObject)=Film(j.getString("id"),j.getString("title"),j.getString("url"),j.optString("note"),j.optBoolean("favorite"),j.optLong("position"),j.optLong("duration"),j.optLong("lastPlayed"),j.optString("poster"),j.optString("backdrop"),j.optString("original"),j.optString("year"),j.optString("kind","Фильм"),j.optString("catalogId"),j.optJSONArray("alternatives")?.let{a->(0 until a.length()).map{a.optString(it)}.filter{Obsidian.classify(it)==1}}?:emptyList())}
}
class Library(context:Context){
 private val p=context.getSharedPreferences("vesper_library",Context.MODE_PRIVATE)
 fun all():List<Film> = runCatching{val a=JSONArray(p.getString("films","[]")?:"[]");(0 until a.length()).mapNotNull{i->runCatching{Film.from(a.getJSONObject(i))}.getOrNull()}}.getOrDefault(emptyList())
 private fun save(items:List<Film>){p.edit().putString("films",JSONArray().also{a->items.forEach{a.put(it.json())}}.toString()).apply()}
 fun upsert(f:Film){val items=all().toMutableList();val i=items.indexOfFirst{it.id==f.id};if(i<0)items.add(0,f)else items[i]=f;save(items)}
 fun get(id:String)=all().firstOrNull{it.id==id}
 fun remove(id:String)=save(all().filterNot{it.id==id})
 fun clearHistory()=save(all().map{it.copy(position=0,duration=0,lastPlayed=0)})
 fun updateProgress(id:String,position:Long,duration:Long){get(id)?.let{upsert(it.copy(position=position.coerceAtLeast(0),duration=duration.coerceAtLeast(0),lastPlayed=System.currentTimeMillis()))}}
}