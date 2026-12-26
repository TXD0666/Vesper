package io.vesper.cinema
import org.junit.Test
import org.junit.Assert.*
import org.json.*
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

class ElysiumTest{
    @Test fun scanBothCodes(){
        val auth="a4".repeat(16)
        val addr="192.168.10.8:12100"
        for(guest in listOf(true,false)){
            val raw="http://"+addr+(if(guest)"/?party#" else "/#")+auth
            val mat=QRCodeWriter().encode(raw,BarcodeFormat.QR_CODE,420,420)
            val planes=ByteArray(420*420){if(mat[it%420,it/420])0 else 255.toByte()}
            assertEquals(raw,decode18(planes,420,420))
            assertEquals(addr+":"+auth to guest,qr18(raw))
            for(invalid in listOf(raw.replace(addr,"8.8.8.8:4211"),raw.replace(addr,"127.0.0.1:4141"),raw.replace(addr,"10.0.1.3:80"),raw+"00",raw.replace(auth,"x"),raw.replace(addr,"10.0.1.1:9090@evil.org"))){
                assertNull(qr18(invalid))
            }
        }
    }
    @Test fun filmsAndSeries(){
        val rows=ShelfFilter(genre="Аниме").apply(mergeCatalog(curated18),emptySet())
        assertTrue(rows.size>=15)
        assertTrue(rows.any{it.kind=="Сериал"})
        assertTrue(rows.any{it.kind=="Мультфильм"})
        assertTrue(rows.all{"Аниме" in it.tags})
        assertTrue(CinemaEntry("d","D",country="Russia").domestic18)
        assertFalse(CinemaEntry("f","Русское название",country="Japan").domestic18)
    }
    @Test fun season(){
        val o=JSONObject("""{"mal_id":123,"type":"TV","title":"Test","aired":{"from":"2026-04-04"},"genres":[{"name":"Action"}]}""")
        val row=Anima18.parse(JSONObject().put("data",JSONArray().put(o).put(JSONObject(o.toString()).put("rating","Rx"))).toString()).single()
        assertEquals("2026",row.year)
        assertTrue("Аниме" in row.tags&&"Боевик" in row.tags)
    }
    @Test fun officialServices(){
        val id="a".repeat(32)
        for(url in listOf("https://rutube.ru/video/"+id+"/?r=123","https://vkvideo.ru/video-23_2342","https://vk.com/video20_31?list=id","https://www.youtube.com/embed/aaaaaaaaaaa")){
            val d=Services18.parse(url)!!
            assertTrue(officialEmbed(d.embed))
            assertEquals(d,Services18.parse(d.url))
            assertEquals(d,Services18.parse(d.embed))
        }
        for(url in listOf("https://vkvideo.ru.test/video1_1","https://rutube.ru/video/12","https://vk.com@evil.org/video1_1","javascript:alert(1)","https://www.youtube.com/embed/aaaaaaaaaa","https://www.youtube.com.example.org/embed/aaaaaaaaaaa"))assertNull(Services18.parse(url))
    }
    @Test fun rutubeFiltering(){
        val e=CinemaEntry("a","Тест",year="2010",runtime="91 мин")
        val row=JSONObject().put("title","Тест (2010)").put("id","a".repeat(32)).put("duration",5455)
        fun check()=Services18.candidates(e,JSONObject().put("results",JSONArray().put(row)).toString()).size
        assertEquals(1,check())
        row.put("duration",122);assertEquals(0,check())
        row.put("duration",5455).put("title","Тест 2011");assertEquals(0,check())
    }
    @Test fun autoAndManualQuality(){
        val q=listOf("Авто","2160p","1080p","720p","360p")
        assertEquals(3,choose18(q,"",720));assertEquals(1,choose18(q,"2160p",720))
        assertEquals(0,choose18(q,"Авто",0));assertEquals(-1,choose18(q,"",144))
        assertEquals(-1,choose18(emptyList(),"",1080))
        assertEquals(4,choose18(q,"",719))
    }
    @Test fun adaptiveRate(){
        assertEquals(0,Probe18(5.5,20,10).tier)
        assertEquals(0,Probe18(55.0,12,175).tier)
        assertEquals(1,Probe18(10.0,52,22).tier)
        assertEquals(2,Probe18(30.0,34,27).tier)
        assertEquals(850000,rate18(900000,2000000,4))
        assertEquals(2000000,rate18(1900000,2000000,0))
        assertEquals(1200000,rate18(1200000,2000000,1))
    }
    @Test fun coreUpgrade(){
        val apk=JSONObject().put("name","VESPER-0.18.0-19.apk").put("id",160).put("digest","sha256:"+"a".repeat(64))
        val data=JSONArray().put(JSONObject().put("assets",JSONArray().put(apk)))
        assertEquals(19,parseReleases(data,false,18)?.code)
        assertNull(parseReleases(data,false,19))
    }
}
