package io.vesper.cinema

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object MediaServers {
    val kinds=setOf("jellyfin","emby","plex")
    private val jellyPath=Regex("/Videos/[a-zA-Z0-9-]+/stream[?]static=true")
    private val plexPath=Regex("/library/parts/[0-9]+/[0-9]+/file[.][a-zA-Z0-9]+")
    fun authenticated(context:Context,url:String):String {
        val source=NexusStore.all(context).firstOrNull{source->
            val path=url.removePrefix(source.url.trimEnd('/'))
            when(source.kind){
                "jellyfin","emby"->jellyPath.matches(path)
                "plex"->plexPath.matches(path)
                else->false
            }
        }?:return url
        val param=if(source.kind=="plex")"?X-Plex-Token=" else "&api_key="
        return url+param+URLEncoder.encode(source.key,"UTF-8")
    }

    fun load(source:NexusSource,q:String):List<CinemaEntry>{
        val plex=source.kind=="plex"
        val base=source.url.trimEnd('/')
        val search=URLEncoder.encode(q,"UTF-8")
        val path=if(plex)"/library/all?type=1&X-Plex-Container-Start=0&X-Plex-Container-Size=100"+
            (if(q.isEmpty())"" else "&title="+search)
        else "/Items?Recursive=true&IncludeItemTypes=Movie&Limit=100&Fields=Overview,OriginalTitle&SearchTerm="+search
        val connection=URL(base+path).openConnection() as HttpURLConnection
        val data=try{
            connection.instanceFollowRedirects=false
            connection.readTimeout=8000
            connection.connectTimeout=6000
            connection.setRequestProperty("Accept","application/json")
            connection.setRequestProperty(if(plex)"X-Plex-Token" else "X-Emby-Token",source.key)
            require(connection.responseCode==200)
            connection.inputStream.bufferedReader().use{reader->
                val buf=CharArray(8192)
                val body=StringBuilder()
                while(true){
                    val n=reader.read(buf)
                    if(n<0)break
                    require(body.length+n<=2500000)
                    body.append(buf,0,n)
                }
                JSONObject(body.toString())
            }
        }finally{connection.disconnect()}
        return parse(source,data)
    }
    fun parse(source:NexusSource,data:JSONObject):List<CinemaEntry>{
        val plex=source.kind=="plex"
        val base=source.url.trimEnd('/')
        val items=if(plex)data.getJSONObject("MediaContainer").optJSONArray("Metadata")?:return emptyList()
                  else data.getJSONArray("Items")
        return (0 until minOf(100,items.length())).mapNotNull{i->
            val row=items.getJSONObject(i)
            val id=row.optString(if(plex)"ratingKey" else "Id")
            val title=row.optString(if(plex)"title" else "Name")
            if(title.isBlank()||id.isBlank())return@mapNotNull null
            val path=if(plex){
                val parts=row.optJSONArray("Media")?.optJSONObject(0)?.optJSONArray("Part")
                if(parts?.length()!=1)return@mapNotNull null
                parts.getJSONObject(0).optString("key").takeIf{plexPath.matches(it)}
            }else "/Videos/$id/stream?static=true".takeIf{jellyPath.matches(it)}
            if(path==null)return@mapNotNull null
            CinemaEntry(source.kind+"-"+base.hashCode()+"-"+id,title,
                row.optString(if(plex)"originalTitle" else "OriginalTitle"),
                row.optString(if(plex)"year" else "ProductionYear"),
                overview=row.optString(if(plex)"summary" else "Overview"),
                source=source.name,streams=listOf(base+path))
        }
    }
}
