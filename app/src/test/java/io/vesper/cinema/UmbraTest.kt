package io.vesper.cinema
import org.junit.*
import org.junit.Assert.*
import org.json.*
import kotlin.random.Random

class UmbraTest{
    @Test fun everyEpochHasItsWeight(){
        val rows=(0..4).flatMap{index->(0..17).map{CinemaEntry("$index/$it","Кино $index/$it",year=(2024-index*10).toString())}}
        val random=Random(131)
        val counts=IntArray(5)
        repeat(4000){
            val list=mixYears(rows,random)
            assertEquals(rows.size,list.distinctBy{it.id}.size)
            counts[epoch(list.first().year.toInt())]++
        }
        listOf(50,32,14,3,1).forEachIndexed{i,p->assertEquals(p.toDouble(),counts[i]/40.0,2.0)}
        assertEquals(1,epoch(2019))
        assertEquals(0,epoch(2020))
        assertTrue(mixYears(emptyList()).isEmpty())
    }
    @Test fun house(){
        assertTrue(local13("192.168.3.2"))
        assertTrue(local13("172.31.5.1"))
        assertTrue(local13("10.11.0.4"))
        for(ip in listOf("127.0.0.1","172.32.0.2","192.168.2.999","169.254.169.254","10.1.a.3","10.2.1.1.evil","8.8.8.8"))assertFalse(local13(ip))
        val t="a".repeat(32)
        assertTrue(safeLink("192.168.0.25:43124:$t"))
        assertFalse(safeLink("192.168.0.25:80:$t"))
        assertFalse(safeLink("10.2.0.2:1111:$t/../test"))
        assertFalse(safeLink("google.com:43124:$t"))
    }
    @Test fun onePerAddress(){
        val g=Ballot();g.begin(listOf("Один","Два"))
        val id=g.uid
        assertTrue(g.cast(id,"1",0));assertTrue(g.cast(id,"1",1));assertTrue(g.cast(id,"2",1))
        assertFalse(g.cast(id,"2",3))
        assertEquals(listOf(0,2),g.counts())
        g.begin(listOf("Три","Четыре"))
        assertFalse(g.cast(id,"1",0))
        assertEquals(listOf(0,0),g.counts())
    }
    @Test fun shieldSuffix(){
        assertTrue(Shield.blocked("Ad.DOUBLECLICK.NET."))
        assertFalse(Shield.blocked("notdoubleclick.net"))
        assertFalse(Shield.blocked("doubleclick.net.example.org"))
        WebProvider.entries.forEach{assertFalse(Shield.blocked(it.domain))}
    }
    @Test fun releaseChannels(){
        fun asset(s:String,sha:String="a".repeat(64))=JSONObject().put("name",s).put("digest","sha256:"+sha).put("id",1)
        val release=JSONObject().put("assets",JSONArray(listOf(asset("VESPER-TV-0.2.0-2.apk"),asset("VESPER-0.14.0-15.apk"),
            asset("VESPER-0.15.0-16.apk",""),asset("VESPER-0.15.0-17.apk.exe"),asset("VESPER-TV-0.1.0-1.apk"))))
        val data=JSONArray().put(release)
        assertEquals(2,parseReleases(data,true,1)?.code)
        assertEquals(15,parseReleases(data,false,14)?.code)
        assertNull(parseReleases(data,false,15))
        assertNull(parseReleases(data,true,2))
        release.put("prerelease",true);assertNull(parseReleases(data,true,1))
        release.put("prerelease",false).put("draft",true);assertNull(parseReleases(data,false,14))
    }
}
