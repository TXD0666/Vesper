package io.vesper.cinema

/** Two independent public catalog layouts. We launch the original page only. */
internal object KinoPages {
    private val headings=Regex("""<h2 class="zagolovki">\s*<a href="([^"]+)">([^<]+)</a>""")
    private val cards=Regex("""<a class="short-title" href="([^"]+)">([^<]+)</a>""")
    private val suffix=Regex("""\s*\((?:\d{4}|[\d-]+\s+сезон)\)\s*$""")
    private fun text(s:String)=s.replace(Regex("<[^>]{0,800}>")," ").replace("&#58;",":").replace("&amp;","&").replace("&nbsp;"," ")
        .replace("&quot;","\"").replace("&#039;","'").replace(Regex("""\s+""")," ").trim()
    private fun String.getField(pattern:String)=Regex(pattern,RegexOption.DOT_MATCHES_ALL).find(this)?.groupValues?.get(1).orEmpty().trim()
    private fun year(s:String,la:Boolean)=if(la)s.getField("""xfsearch/year/(\d{4})/""") else s.getField("""Год выхода:</span>\s*(\d{4})""")
    fun list(p:WebProvider,s:String):List<WebHit>{
        val la=p==WebProvider.LA
        val found=(if(la)headings else cards).findAll(s).take(40).toList()
        return found.mapIndexedNotNull{i,m->
            val page=m.groupValues[1]
            val raw=text(m.groupValues[2])
            val title=raw.replace(suffix,"")
            val start=m.range.last+1
            val body=s.substring(start,minOf(found.getOrNull(i+1)?.range?.first?:s.length,start+7200))
            val y=year(body,la)
            val poster=body.getField("""(?:data-src|src)="(/uploads/[\w./-]+\.(?:jpg|webp|png|jpeg))"""")
            if(title.isEmpty()||y.isBlank()||!p.pageAllowed(page))null else
                WebHit(p,title,y,raw.contains("сезон",true)||body.getField("""movie__info-lenta-body">(.*?)</div>""").contains("сезон",true),page,
                    if(poster.isNotBlank()&&".." !in poster)p.base+poster else "")
        }.distinctBy{it.page}
    }
    fun page(hit:WebHit,html:String):WebOption?{
        val la=hit.provider==WebProvider.LA
        val title=text(html.getField("""<h1[^>]*>(.*?)</h1>""")).replace(suffix,"")
        val serial=if(la)html.contains("\"@type\":\"TVSeries\"") else
            html.getField("<title>(.*?)</title>").contains("сериал",true)||
            html.getField("""Последнее обновление:</span>(.*?)</div>""").contains("сезон",true)
        if(cleanTitle(title)!=cleanTitle(hit.name)||year(html,la)!=hit.year||hit.series!=serial)return null
        val original=text(if(la)html.getField(""""alternativeHeadline":"([^"]+)"""") else html.getField("""itemprop="alternativeHeadline" content="([^"]+)""""))
        val story=text(if(la)html.getField(""""alternativeHeadline":"[^"]*","description":"([^"]+)"""") else
            html.getField("""<div itemprop="description"[^>]*>(.*?)</div>""")).take(1300)
        val duration=text(html.getField("""Продолжительность:</(?:b|span)>(.*?)</div>"""))
        val minutes=(duration.getField("""(\d+)\s*ч""").toIntOrNull()?:0)*60+(duration.getField("""(\d+)\s*мин""").toIntOrNull()?:0)
        val block=if(la)html.substringAfter("id=\"preroll\"","").take(3900) else
            html.substringAfter("class=\"fplayer tabs-box","").substringBefore("<!-- END FPLAYER").take(14500)
        val voices=text(html.getField("""Перевод:</span>(.*?)</div>""")).split(",").map{it.trim()}.filter{it.length in 2..70}.take(24)
        val count=Regex("""<iframe[^>]{1,2048}>""").findAll(block).count{m->
            val raw=m.value.lowercase().replace("&#58;",":")
            Regex("""\bsrc=["'](?:https:)?//[a-z0-9.-]+/""").containsMatchIn(raw)&&
                listOf("trailer","трейлер","youtube","youtu.be","promo/").none{it in raw}
        }
        fun score(k:String)=html.getField("""frate-$k"[^>]*>\s*<span>([\d.]+)</span>""").takeIf{
            (it.toDoubleOrNull()?:0.0)>0 && (it.toDoubleOrNull()?:11.0)<=10.0
        }.orEmpty()
        return WebOption(hit,voices,count,original,minutes,story,score("kp"),score("imdb"))
    }
}
