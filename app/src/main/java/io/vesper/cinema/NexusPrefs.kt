package io.vesper.cinema
import android.content.Context

internal data class NexusPrefs(
    val voice:String="Авто", val preferred:String="",
    val enabled:List<WebProvider> = WebProvider.entries.toList(),
    val fallback:Boolean=true
){
    fun save(context:Context){
        val edit=context.getSharedPreferences("nexus10",0).edit()
        edit.putString("voice",voice).putString("preferred",preferred).putBoolean("fallback",fallback)
        for(p in WebProvider.entries)edit.putBoolean(p.key,p in enabled)
        edit.apply()
    }
    companion object{
        fun read(context:Context):NexusPrefs{
            val p=context.getSharedPreferences("nexus10",0)
            return NexusPrefs(p.getString("voice","Авто").orEmpty(),p.getString("preferred","").orEmpty(),
                WebProvider.entries.filter{p.getBoolean(it.key,true)},p.getBoolean("fallback",true))
        }
    }
}
