package io.vesper.cinema

import okhttp3.OkHttpClient
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URI
import java.io.StringReader
import java.util.concurrent.TimeUnit
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element
import org.xml.sax.InputSource
import org.xml.sax.SAXException

/** Public video feeds and explicitly connected read-only WebDAV folders. No credential forwarding. */
internal object Feed191 {
    val kinds=setOf("rss","webdav")
    private const val limit=2_000_000
    private val video=Regex("""(?i)\.(?:mp4|m4v|avi|mkv|mov|webm|m3u8|mpd|ts|ogv)$""")
    private val year=Regex("""(?:^|[\s.(_-])((?:19|20)\d{2})(?:\b|_)""")
    private val client by lazy{
        OkHttpClient.Builder().connectTimeout(5,TimeUnit.SECONDS).callTimeout(10,TimeUnit.SECONDS)
            .followRedirects(false).followSslRedirects(false).build()
    }
    private fun URI.safe()=scheme.equals("https",true)&&!host.isNullOrBlank()&&rawUserInfo==null&&rawFragment==null
    private fun folder(s:NexusSource):URI{
        val uri=URI(s.url)
        require(s.kind in kinds&&uri.safe()&&(s.kind!="webdav"||uri.rawQuery==null))
        return if(s.kind=="webdav")URI(s.url.trimEnd('/')+"/") else uri
    }
    fun valid(s:NexusSource)=runCatching{folder(s)}.isSuccess
    fun load(s:NexusSource):List<CinemaEntry>{
        val request=Request.Builder().url(folder(s).toASCIIString())
        if(s.kind=="webdav"){
            val body="""<?xml version="1.0" encoding="utf-8"?><d:propfind xmlns:d="DAV:"><d:prop><d:displayname/><d:resourcetype/><d:getcontenttype/></d:prop></d:propfind>"""
            request.header("Depth","1").method("PROPFIND",body.toRequestBody("application/xml; charset=utf-8".toMediaType()))
        }
        client.newCall(request.build()).execute().use{reply->
            require(reply.isSuccessful)
            val body=requireNotNull(reply.body)
            require(body.contentLength()<=limit)
            val buf=body.source()
            require(!buf.request((limit+1).toLong()))
            return parse(s,buf.readUtf8())
        }
    }
    private fun Element.key()=(localName?:tagName.substringAfter(':')).lowercase()
    private fun Element.children():List<Element>{
        val items=childNodes
        return (0 until items.length).mapNotNull{items.item(it) as? Element}
    }
    private fun Element.child(key:String)=children().firstOrNull{it.key()==key}
    private fun Element.clean()=textContent.trim().replace(Regex("""\s+""")," ").take(190)
    internal fun parse(s:NexusSource,raw:String):List<CinemaEntry>{
        val base=folder(s)
        require(raw.length<=limit&&!raw.contains("<!DOCTYPE",true)&&!raw.contains("<!ENTITY",true)&&'\u0000' !in raw)
        // Reject pathological nesting before allocating a DOM. External declarations are never needed.
        var depth=0
        var count=0
        for(tag in Regex("""<[^>]*>""").findAll(raw)){
            val t=tag.value
            if(t.startsWith("</"))depth-- else if(!t.startsWith("<!")&&!t.startsWith("<?")&&!t.endsWith("/>"))depth++
            require(depth<=64&&++count<=32000)
        }
        val builder=DocumentBuilderFactory.newInstance().apply{
            isNamespaceAware=true
            isExpandEntityReferences=false
        }.newDocumentBuilder()
        builder.setEntityResolver{_,_->throw SAXException("external entity")}
        val root=builder.parse(InputSource(StringReader(raw))).documentElement
        val dav=s.kind=="webdav"
        val rows=when{
            dav&&root.key()=="multistatus"->root.children().filter{it.key()=="response"}
            !dav&&root.key()=="feed"->root.children().filter{it.key()=="entry"}
            !dav&&root.key()=="rss"->root.child("channel")?.children().orEmpty().filter{it.key()=="item"}
            else->error("Unsupported feed")
        }
        return rows.take(1000).mapNotNull{r->
            val urls=linkedSetOf<String>()
            fun add(link:String,type:String){
                if(link.isBlank()||link.length>4096)return
                val u=runCatching{base.resolve(link.trim()).normalize()}.getOrNull()?:return
                if(!u.safe())return
                if(dav){
                    if(!base.rawAuthority.equals(u.rawAuthority,true)||u.rawQuery!=null||!u.path.startsWith(base.path))return
                    val leaf=u.path.removePrefix(base.path)
                    if(leaf.isBlank()||leaf.any{it=='/'||it=='\\'}||leaf==".."||leaf==".")return
                }
                val mime=type.substringBefore(';').lowercase()
                if(video.containsMatchIn(u.path)||mime.startsWith("video/")||mime in listOf("application/x-mpegurl","application/vnd.apple.mpegurl","application/dash+xml"))
                    urls.add(u.toASCIIString())
            }
            val label=if(dav){
                val p=r.children().firstOrNull{it.key()=="propstat"&&it.child("status")?.clean()?.contains(" 200")!=false}?.child("prop")
                if(p?.child("resourcetype")?.child("collection")!=null)return@mapNotNull null
                add(r.child("href")?.clean().orEmpty(),p?.child("getcontenttype")?.clean().orEmpty())
                p?.child("displayname")?.clean().orEmpty().ifBlank{urls.firstOrNull()?.let{URI(it).path.substringAfterLast('/')}.orEmpty()}
                    .replace(video,"").replace('_',' ')
            }else{
                for(node in r.children().flatMap{if(it.key()=="group")it.children() else listOf(it)})when(node.key()){
                    "enclosure","content"->add(node.getAttribute("url"),node.getAttribute("type"))
                    "link"->if(node.getAttribute("rel")=="enclosure")add(node.getAttribute("href"),node.getAttribute("type"))
                }
                r.child("title")?.clean().orEmpty()
            }
            if(urls.isEmpty()||label.isBlank())return@mapNotNull null
            val date=year.find(label)
            val title=if(dav&&date!=null&&date.range.first>0)label.take(date.range.first).replace('.',' ').trim() else label
            CinemaEntry(s.kind+"-"+s.url.hashCode()+"-"+urls.first().hashCode(),title,
                year=date?.groupValues?.get(1).orEmpty(),source=s.name,streams=urls.take(8))
        }.distinctBy{it.id}
    }
}
