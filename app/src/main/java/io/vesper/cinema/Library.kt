package io.vesper.cinema
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
data class Film(val id:String=UUID.randomUUID().toString(),val title:String,val url:String,val note:String="",val favorite:Boolean=false,val position:Long=0,val duration:Long=0,val lastPlayed:Long=0,val poster:String="",val backdrop:String="",val original:String="",val year:String="",val kind:String="Фильм",val catalogId:String="",val alternatives:List<String> = emptyList(),val webSeason:Int=0,val webEpisode:Int=0){
 fun entry()=Russian191.local(CinemaEntry(catalogId.ifBlank{id},title,original,year,kind,note,poster,backdrop,source=note,streams=(listOf(url)+alternatives).filter{url->Obsidian.classify(url)==1&&WebProvider.entries.none{it.pageAllowed(url)}}.distinct()))
 fun json()=JSONObject().put("id",id).put("title",title).put("url",url).put("note",note).put("favorite",favorite).put("position",position).put("duration",duration).put("lastPlayed",lastPlayed).put("poster",poster).put("backdrop",backdrop).put("original",original).put("year",year).put("kind",kind).put("catalogId",catalogId).put("alternatives",JSONArray(alternatives)).put("webSeason",webSeason).put("webEpisode",webEpisode)
 companion object {fun from(j:JSONObject)=Film(j.getString("id"),j.getString("title"),j.getString("url"),j.optString("note"),j.optBoolean("favorite"),j.optLong("position"),j.optLong("duration"),j.optLong("lastPlayed"),j.optString("poster"),j.optString("backdrop"),j.optString("original"),j.optString("year"),j.optString("kind","Фильм"),j.optString("catalogId"),j.optJSONArray("alternatives")?.let{a->(0 until a.length()).map{a.optString(it)}.filter{Obsidian.classify(it)==1}}?:emptyList(),j.optInt("webSeason"),j.optInt("webEpisode"))}
}

// One snapshot shared by Compose, NEXUS and PlayerActivity. Only the changed row
// is queued for persistence. The original 0.7 preferences remain untouched.
private class FilmDb(private val app:Context):android.database.sqlite.SQLiteOpenHelper(app,"vesper.db",null,1) {
    override fun onCreate(db:android.database.sqlite.SQLiteDatabase) {
        db.execSQL("CREATE TABLE films(id TEXT PRIMARY KEY NOT NULL, payload TEXT NOT NULL)")
        val previous=app.getSharedPreferences("vesper_library",Context.MODE_PRIVATE).getString("films","[]")?:"[]"
        val array=JSONArray(previous)
        // SQLiteOpenHelper wraps schema creation and import in one transaction.
        for(i in array.length()-1 downTo 0){
            val obj=array.optJSONObject(i)?:continue
            val id=obj.optString("id")
            if(id.isNotBlank())db.execSQL("INSERT OR REPLACE INTO films(id,payload) VALUES(?,?)",arrayOf(id,obj.toString()))
        }
    }
    override fun onUpgrade(db:android.database.sqlite.SQLiteDatabase,old:Int,new:Int)=Unit
    fun load():List<Film> = readableDatabase.rawQuery("SELECT payload FROM films ORDER BY rowid DESC",null).use{cur->
        buildList{while(cur.moveToNext())runCatching{Film.from(JSONObject(cur.getString(0)))}.getOrNull()?.let{add(it)}}
    }
    fun put(f:Film){
        val row=android.content.ContentValues().apply{put("payload",f.json().toString())}
        val db=writableDatabase
        if(db.update("films",row,"id=?",arrayOf(f.id))==0){
            row.put("id",f.id)
            db.insertOrThrow("films",null,row)
        }
    }
}
class Library(context:Context){
    private val app=context.applicationContext
    companion object {
        private val serial=java.util.concurrent.Executors.newSingleThreadExecutor()
        private val guard=Any()
        private var store:FilmDb?=null
        private var films:List<Film>?=null
    }
    fun all():List<Film> = synchronized(guard){
        films?:run{
            val db=FilmDb(app)
            val snapshot=db.load()
            store=db
            films=snapshot
            snapshot
        }
    }
    private fun persist(change:(FilmDb)->Unit){
        val db=checkNotNull(store)
        serial.execute{
            try{change(db)}
            catch(ex:android.database.SQLException){
                android.os.Handler(android.os.Looper.getMainLooper()).post{
                    android.widget.Toast.makeText(app,"Не удалось сохранить медиатеку. Проверь свободное место.",android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    fun get(id:String)=all().firstOrNull{it.id==id}
    fun upsert(f:Film)=synchronized(guard){
        val list=all().toMutableList()
        val index=list.indexOfFirst{it.id==f.id}
        if(index<0)list.add(0,f)else list[index]=f
        films=list
        persist{it.put(f)}
    }
    fun remove(id:String)=synchronized(guard){
        get(id)?.takeIf{it.kind=="Сериал"}?.let{Memory22.remove(app,it.entry())}
        films=all().filterNot{it.id==id}
        persist{it.writableDatabase.delete("films","id=?",arrayOf(id))}
    }
    fun clearHistory()=synchronized(guard){
        Memory22.clear(app)
        val cleared=all().map{it.copy(position=0,duration=0,lastPlayed=0,webSeason=0,webEpisode=0)}
        films=cleared
        persist{db->cleared.forEach{db.put(it)}}
    }
    fun updateProgress(id:String,position:Long,duration:Long){
        synchronized(guard){
            val f=get(id)?:return
            if(f.lastPlayed!=0L&&position==f.position&&duration==f.duration)return
            upsert(f.copy(position=position.coerceAtLeast(0),duration=duration.coerceAtLeast(0),lastPlayed=System.currentTimeMillis()))
        }
    }
}
