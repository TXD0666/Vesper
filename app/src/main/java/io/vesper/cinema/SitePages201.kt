package io.vesper.cinema

/** Parse visible catalogue metadata. Only the canonical article is ever opened.
 * No frame URLs, query strings or page content are persisted. */
internal object SitePages201 {
    private val headlines = Regex("""<h2\b[^>]{0,240}>\s*<a\b[^>]{0,300}?href="([^"<>]{1,360})"[^>]{0,600}>\s*([^<>]{1,260})</a>\s*</h2>""", RegexOption.IGNORE_CASE)
    private val reversed = Regex("""<a\b[^>]{0,240}?href="([^"<>]{1,360})"[^>]{0,240}>\s*<h2[^>]{0,160}>([^<>]{1,260})</h2>""", RegexOption.IGNORE_CASE)
    private val tiles = Regex("""<div class="mainlink">\s*<a href="([^"<>]{1,360})">\s*<img[^>]{1,950}>\s*<span>([^<>]{1,260})</span>""")
    private val suffix = Regex("""(?i)\s*\(((?:19|20)\d\d|[0-9 ,–-]+сезон[аы]?)\)\s*$""")
    private val heading = Regex("""(?i)<h1\b[^>]{0,300}>([^<>]{1,300})</h1>""")
    private val date = Regex("""(?:Год(?: выпуска| выхода)?:\s*|class="mqn">|itemprop="dateCreated">|"dateCreated":")(?:(?:<[^>]{1,250}>|\s){0,12})((?:19|20)\d\d)""")
    private val original = Regex(""""alternateName"\s*:\s*"([^"]{1,220})"|pmovie__original-title">([^<]{1,220})|Оригинальное название:</span>\s*([^<]{1,220})""")
    private val frame = Regex("""(?i)<iframe\b[^>]{1,2048}>""")
    private val source = Regex("""(?i)\s(?:data-)?src=["'](?:https:)?//([a-z0-9.-]+)(?::\d+)?/[^"'<>]+["']""")
    private val mins = Regex("""(?i)(?:Продолжительность:|>время</div>)(?:<[^>]{1,160}>|\s){0,10}(?:(\d{1,2})\s*(?:ч(?:аса?)?\s*|:))?(\d{1,3})(?:\s*мин|:|<)""")
    private fun text(raw:String)=raw.replace("&amp;","&").replace("&#58;",":")
        .replace("&#039;","'").replace("&quot;","\"").replace("&nbsp;"," ").trim()
    private fun year(title:String,part:String)=suffix.find(title)?.groupValues?.get(1)
        ?.takeIf{it.length==4}?:date.find(part)?.groupValues?.get(1).orEmpty()
    private fun serial(title:String)=suffix.find(title)?.value?.contains("сезон",true)==true

    fun search(p:WebProvider,html:String):List<WebHit>{
        val pattern=when(p){
            WebProvider.SE->reversed
            WebProvider.GID->tiles
            else->headlines
        }
        val matches=pattern.findAll(html).take(50).toList()
        return matches.mapIndexedNotNull { i,m ->
            val url=m.groupValues[1]
            if(!p.pageAllowed(url))return@mapIndexedNotNull null
            val raw=text(m.groupValues[2])
            val end=minOf(matches.getOrNull(i+1)?.range?.first?:html.length,m.range.last+5100)
            val fragment=html.substring(m.range.first,end)
            val y=year(raw,fragment)
            val name=raw.replace(suffix,"").trim()
            if(name.isBlank()||y.isBlank())return@mapIndexedNotNull null
            WebHit(p,name,y,serial(raw)||"/serialy/" in url,url)
        }.distinctBy{it.page}
    }

    fun detail(hit:WebHit,html:String):WebOption?{
        val h=heading.find(html)?:return null
        val title=text(h.groupValues[1])
        val facts=html.substring(h.range.first,minOf(html.length,h.range.last+16000))
        if(cleanTitle(title.replace(suffix,""))!=cleanTitle(hit.name)||year(title,facts)!=hit.year||
            (serial(title)||"/serialy/" in hit.page)!=hit.series)return null
        val container=hit.provider.selector.removePrefix(".")
        val region=html.substringAfter("class=\""+container,"")
        val section=(if(hit.provider==WebProvider.SE&&region.isEmpty())html.substringAfter("class=\"js-player-container","") else region).take(12000)
            .substringBefore("class=\"related").substringBefore("class=\"comments")
        val count=frame.findAll(section).mapNotNull{m->
            val row=m.value.lowercase()
            if(listOf("trailer","трейлер","youtube","youtu.be","promo/","srcdoc","advert").any{it in row})null
            else source.find(row)?.groupValues?.get(1)?.takeIf{'.' in it}
        }.distinct().count()
        val orig=original.find(html)?.groupValues?.drop(1)?.firstOrNull{it.isNotBlank()}.orEmpty()
        val runtime=mins.find(facts)?.let{(it.groupValues[1].toIntOrNull()?:0)*60+it.groupValues[2].toInt()}?:0
        return WebOption(hit,emptyList(),count,text(orig),runtime)
    }
}
