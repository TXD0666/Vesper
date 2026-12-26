package io.vesper.cinema

import android.content.Context
import java.io.BufferedReader

/** Keep aliases scoped by identity. Never merge a remake just because its title is identical. */
internal class Russian191(reader:BufferedReader) {
    private data class Name(val id:String,val ru:String,val original:String,val series:Boolean)
    private val byId=HashMap<String,Name>()
    private val byName=HashMap<String,Name?>()
    private fun key(value:String,year:String,series:Boolean)=cleanTitle(value)+"|"+year+"|"+series
    init {
        reader.forEachLine{line->
            val row=line.split('\t')
            if(row.size!=5||row[3].isBlank()||row[4].isBlank())return@forEachLine
            val n=Name(row[0],row[4],row[3],row[2]=="1")
            byId[n.id]=n
            for(label in listOf(n.ru,n.original)){
                val k=key(label,row[1],n.series)
                byName[k]=if(byName.containsKey(k)&&byName[k]!=n)null else n
            }
        }
    }
    fun translate(e:CinemaEntry):CinemaEntry{
        val series=e.kind=="Сериал"
        val id=e.imdb.ifBlank{if(e.id.startsWith("cin-"))e.id.removePrefix("cin-").takeIf{it.matches(Regex("tt[0-9]+"))}.orEmpty() else ""}
        val name=if(id.isNotBlank())byId[id] else {
            val main=byName[key(e.original.ifBlank{e.title},e.year,series)]
            val second=byName[key(e.title,e.year,series)]
            if(main!=null&&second!=null&&main!=second)return e
            main?:second
        }
        if(name==null||name.series!=series)return e
        val title=if(e.title.russian())e.title else name.ru
        val orig=e.original.ifBlank{if(!e.title.russian())e.title else name.original}
        if(e.title==title&&e.original==orig&&e.imdb==name.id)return e
        return e.copy(title=title,original=orig,imdb=name.id)
    }
    companion object{
        @Volatile private var instance:Russian191?=null
        @Synchronized fun load(c:Context){
            if(instance==null)instance=c.assets.open("titles-ru.tsv").bufferedReader().use{Russian191(it)}
        }
        fun local(e:CinemaEntry)=instance?.translate(e)?:e
    }
}
