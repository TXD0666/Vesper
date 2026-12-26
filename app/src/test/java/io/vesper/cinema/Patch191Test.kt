package io.vesper.cinema

import org.junit.Test
import org.junit.Assert.*
import org.json.JSONObject
import java.io.File

class Patch191Test {
    private val good=CinemaEntry("f","Ярость","Fury","2014",genre="Военный, Драма",rating="7.6",runtime="2h 14min")
    private val rules=Taste191(date="2026-02-01")
    @Test fun nonFictionAndKids(){
        assertTrue(rules.accepts(good))
        for(group in listOf("Документальный","Документальный фильм","Documentary","Анимация","Мультфильм","Animation","Anime","Short","Реалити-шоу","Family","Kids","Концерт")){
            assertFalse(group,rules.accepts(good.copy(genre="Драма · $group")))
        }
        assertFalse(rules.accepts(good.copy(title="Billie Eilish Live in Concert",genre="Музыка, Драма")))
        assertFalse(rules.accepts(good.copy(overview="Для детей 0+")))
        assertFalse(rules.accepts(good.copy(kind="Мультфильм")))
        assertFalse(rules.accepts(good.copy(genre="")))
        assertFalse(rules.accepts(good.enrich(good.copy(genre="анимация"))))
    }
    @Test fun ageScoreCountryDuration(){
        assertEquals(134,good.lengthMin)
        assertFalse(rules.accepts(good.copy(rating="6.4")))
        assertTrue(rules.accepts(good.copy(rating="6,5")))
        assertFalse(rules.accepts(good.copy(rating="")))
        assertFalse(rules.accepts(good.copy(year="2027")))
        assertFalse(rules.accepts(good.copy(year="2026",released="2026-03-01")))
        assertFalse(rules.accepts(good.copy(runtime="21 мин")))
        assertFalse(rules.accepts(good.copy(country="Россия")))
        assertTrue(rules.copy(foreign=false).accepts(good.copy(country="СССР")))
        assertFalse(rules.copy(exclude=setOf("Драма")).accepts(good))
    }
    @Test fun deliberateOptIn(){
        val anime=good.copy(genre="Аниме, Анимация")
        assertFalse(rules.copy(animation=true).accepts(anime))
        assertTrue(rules.copy(anime=true).accepts(anime))
        assertTrue(rules.copy(family=true,animation=true).accepts(good.copy(genre="Family, Animation")))
    }
    @Test fun offlineRussianEdition(){
        val db=File("src/main/assets/titles-ru.tsv")
        val lines=db.readLines()
        assertTrue(lines.size>=3000)
        assertEquals(lines.size,lines.distinctBy{it.substringBefore('\t')}.size)
        val dict=db.bufferedReader().use{Russian191(it)}
        for((id,title,ru) in listOf(Triple("tt2713180","Fury","Ярость"),Triple("tt0120815","Saving Private Ryan","Спасти рядового Райана"),
                Triple("tt0361748","Inglourious Basterds","Бесславные ублюдки"),Triple("tt33764258","The Odyssey","Одиссея"))){
            val e=dict.translate(CinemaEntry("cin-$id",title,imdb=id))
            assertEquals(ru,e.title);assertEquals(title,e.original)
        }
        assertEquals("Менталист",dict.translate(CinemaEntry("a","The Mentalist",year="2008",kind="Сериал")).title)
        assertEquals("Fury",dict.translate(CinemaEntry("b","Fury",year="1929")).title)
    }
    @Test fun ambiguousAliasesStaySeparate(){
        val d=Russian191("tt1\t2020\t0\tHome\tДом\ntt2\t2020\t0\tHome\tЖильё".reader().buffered())
        assertEquals("Home",d.translate(CinemaEntry("b","Home",year="2020")).title)
        assertEquals("Дом",d.translate(CinemaEntry("b","Home",year="2020",imdb="tt1")).title)
        assertEquals("Home",d.translate(CinemaEntry("b","Home",kind="Сериал",imdb="tt1")).title)
    }
    @Test fun actualQualityAndLetterbox(){
        val t=Quality191("1080p",0)
        val sample=CinemaState(height=720,width=1280,ready=true,menus=listOf(ControlList("Качество",listOf("Авто","720p","1080p"),2)))
        assertFalse(t.received(sample))
        assertTrue(t.received(sample.copy(height=1080,width=1920)))
        assertFalse(t.received(sample.copy(height=1080,seeking=true)))
        assertTrue(t.received(sample.copy(height=800,width=1920)))
        assertFalse(t.received(sample.copy(height=800,width=1920,menus=emptyList())))
        assertFalse(Quality191("Авто",0).received(sample))
    }
    @Test fun croppedScopeDoesNotConfirmFalseClaims(){
        for(i in 0..2){
            val q=ControlList("Качество",listOf("480p","720p","1080p"),i)
            val state=CinemaState(width=1272,height=530,ready=true,menus=listOf(q))
            assertEquals(if(i==1)1 else -1,state.confirmed192(q))
        }
    }
    @Test fun stallExcludesPauseSeekEnd(){
        val w=PlaybackWatch191()
        val playing=CinemaState(pos=500,playing=true,ready=true)
        assertNull(w.check(playing,0))
        assertNull(w.check(playing.copy(playing=false),40000))
        assertNull(w.check(playing,60000))
        assertNull(w.check(playing.copy(seeking=true),94000))
        assertNull(w.check(playing,100000))
        assertNull(w.check(playing.copy(ended=true),150000))
        assertNull(w.check(playing,160000))
        assertNotNull(w.check(playing,184000))
    }
    @Test fun transientDecoderErrors(){
        val w=PlaybackWatch191()
        val broken=CinemaState(error=3)
        assertNull(w.check(broken,0))
        assertNull(w.check(CinemaState(),2600))
        assertNull(w.check(broken,3000))
        assertEquals("Ошибка декодирования",w.check(broken,5800))
    }
    private val feed=NexusSource("Кино","https://example.org/lists/list.xml","rss")
    @Test fun rssAndAlternateEnclosures(){
        val rows=Feed191.parse(feed,"""<rss xmlns:media="http://search.yahoo.com/mrss/"><channel><item><title>A &amp; B (2020)</title>
          <enclosure url="one.mp4"/><media:group><media:content url="https://cdn.example.org/view" type="video/mp4"/>
          <media:content url="one.mp4"/><media:content url="audio.mp3" type="audio/mp3"/></media:group>
          </item><item><title>Ad</title><enclosure url="http://example.org/1.mp4"/></item></channel></rss>""")
        assertEquals("A & B (2020)",rows.single().title)
        assertEquals(listOf("https://example.org/lists/one.mp4","https://cdn.example.org/view"),rows.single().streams)
    }
    @Test fun atomLinks(){
        val sample="""<feed xmlns="http://www.w3.org/2005/Atom"><entry><title>Hi</title><link href="website.mp4"/>
            <link rel="enclosure" href="/stream.mpd"/><link rel="enclosure" href="https://u:p@ex.org/a.mp4"/></entry></feed>"""
        assertEquals(listOf("https://example.org/stream.mpd"),Feed191.parse(feed,sample).single().streams)
    }
    @Test fun webdavStaysInFolder(){
        val s=NexusSource("Кино","https://example.org/media","webdav")
        val rows=listOf("https://other.example.org/media/2.mp4","/media/", "/media/nested/a.mp4","/other/video.mp4","/media/%2e%2e%2fother.mp4","/media/Film%20(2021).mkv")
        val body=rows.joinToString(""){"<d:response><d:href>$it</d:href></d:response>"}
        val result=Feed191.parse(s,"""<d:multistatus xmlns:d="DAV:">$body</d:multistatus>""").single()
        assertEquals("Film",result.title);assertEquals("2021",result.year)
        assertFalse(Feed191.valid(s.copy(url="http://example.org/")))
    }
    @Test fun feedsRejectDeclarationsAndOversize(){
        assertTrue(runCatching{Feed191.parse(feed,"<!DOCTYPE test><rss/>")}.isFailure)
        assertTrue(runCatching{Feed191.parse(feed,"x".repeat(2000001))}.isFailure)
        assertTrue(runCatching{Feed191.parse(feed,"<x>".repeat(65))}.isFailure)
    }
    @Test fun embyMovie(){
        val rows=MediaServers.parse(NexusSource("Emby","https://example.org/emby/","emby"),JSONObject("""{"Items":[{"Id":"x123","Name":"Film","ProductionYear":2025}]}"""))
        assertEquals("2025",rows.single().year)
        assertEquals("https://example.org/emby/Videos/x123/stream?static=true",rows.single().streams.single())
    }
    @Test fun officialServices(){
        for(link in listOf("https://ok.ru/video/123456789","https://kinescope.io/0123456789abcdefghijkL","https://vimeo.com/12345678","https://dai.ly/abcd901","https://youtu.be/A-Wr3eyEoLo?t=20","https://www.youtube.com/watch?t=20&v=A-Wr3eyEoLo")){
            val d=requireNotNull(Services18.parse(link))
            assertTrue(officialEmbed(d.embed))
            assertEquals(d,Services18.parse(d.url))
            assertEquals(d,Services18.parse(d.embed))
            assertFalse(d.url.contains("t=20"))
        }
        for(link in listOf("https://kinescope.io/short","https://ok.ru.example.org/video/123456789","https://vimeo.com.example.org/12345","https://vimeo.com/1234/secret","https://youtube.com@evil.org/watch?v=A-Wr3eyEoLo","https://dai.ly/x//a"))assertNull(Services18.parse(link))
        assertFalse(officialEmbed("https://player.vimeo.com/video/1234?key=unknown"))
    }
    @Test fun adjacentReleaseYearRequiresTitleAndDuration(){
        val hit=WebHit(WebProvider.LORD,"Ярость","2015",false,"https://lordfilm.org/234-fury.html")
        val item=WebOption(hit,emptyList(),1,"Fury",135)
        assertFalse(WebCatalog.matches(good,hit))
        assertTrue(WebCatalog.verifyAdjacent191(good,item))
        assertFalse(WebCatalog.verifyAdjacent191(good,item.copy(runtime=0)))
        assertFalse(WebCatalog.verifyAdjacent191(good,item.copy(runtime=120)))
        assertFalse(WebCatalog.verifyAdjacent191(good,item.copy(original="The Other Film")))
        assertFalse(WebCatalog.verifyAdjacent191(good,item.copy(hit=hit.copy(series=true))))
        assertFalse(WebCatalog.verifyAdjacent191(good,item.copy(hit=hit.copy(year="2016"))))
    }
    @Test fun sampleTitlesHaveVerifiedPages(){
        org.junit.Assume.assumeTrue(System.getenv("VESPER_LIVE_TESTS")=="1")
        val films=listOf(good,CinemaEntry("fg","Главный герой","Free Guy","2021"),
            CinemaEntry("it","Время","In Time","2011"),CinemaEntry("dk","Тёмный рыцарь","The Dark Knight","2008"),
            CinemaEntry("cr","Круэлла","Cruella","2021"))
        kotlinx.coroutines.runBlocking{
            for(f in films){
                val checks=mutableListOf<CheckResult>()
                WebCatalog.inspect(f,WebProvider.entries.toList(),true){checks+=it}
                println("Проверка 191 "+f.title+" "+checks.joinToString{it.provider.key+" "+it.status})
                assertTrue(f.title,checks.any{(it.option?.playerCount?:0)>0})
                for(option in checks.mapNotNull{it.option}){
                    assertTrue(WebCatalog.originalAgrees(f,option))
                    assertEquals(f.year,option.hit.year)
                    assertTrue(option.hit.provider.pageAllowed(option.hit.page))
                }
            }
        }
    }
    @Test fun coreUpgradeFrom20(){
        val hash="b".repeat(64)
        val assets=org.json.JSONArray().put(JSONObject().put("name","VESPER-0.19.1-21.apk").put("digest","sha256:"+hash).put("size",31000000).put("id",1))
        val r=JSONObject().put("assets",assets)
        val data=org.json.JSONArray().put(r)
        assertEquals(21,parseReleases(data,false,20)?.code)
        assertNull(parseReleases(data,false,21))
        assertNull(parseReleases(data,true,2))
        r.put("draft",true)
        assertNull(parseReleases(data,false,20))
    }
    @Test fun secondaryHlsPlaylists(){
        val text="""#EXTM3U
#EXT-X-STREAM-INF:BANDWIDTH=200
http://a.example.org/low.m3u8
#EXT-X-STREAM-INF:BANDWIDTH=500
720/main.m3u8
#EXT-X-I-FRAME-STREAM-INF:BANDWIDTH=120
#EXT-X-STREAM-INF:BANDWIDTH=300
https://cdn.example.org/stream
#EXT-X-STREAM-INF:BANDWIDTH=600
https://name@cdn.example.org/stream
"""
        assertEquals(listOf("https://a.example.org/720/main.m3u8","https://cdn.example.org/stream"),variants191(java.net.URL("https://a.example.org/stream"),text))
        assertTrue(mediaSignature(("\uFEFF"+text).toByteArray(),"application/x-mpegURL"))
    }
    @Test fun directFormats(){
        org.junit.Assume.assumeTrue(System.getenv("VESPER_LIVE_TESTS")=="1")
        for((url,format) in listOf("https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8" to "application/x-mpegURL",
            "https://storage.googleapis.com/shaka-demo-assets/angel-one/dash.mpd" to "application/dash+xml")){
            assertTrue(CinemaCatalog.checkMedia(url))
            assertEquals(format,CinemaCatalog.format191(url))
        }
    }
    @Test fun everyGenreHasOfflineArt(){
        val posters=genreNames.values.toSet()-"Аниме"+"Все жанры"
        assertEquals(posters,signs191.keys)
        assertEquals(posters.size, signs191.values.distinct().size)
    }
}
