package io.vesper.cinema
import org.junit.Test
import org.junit.Assert.*
import org.json.JSONObject
import org.json.JSONArray
import java.io.File
import java.net.URI
import java.security.MessageDigest

class Release20Test{
    @Test fun sources(){
        assertTrue(Direct20.count>=10)
        assertTrue(editions20.size>=50)
        assertEquals(editions20.size,editions20.distinctBy{it.number to it.host}.size)
        for(e in editions20){
            assertTrue(e.seconds>=2400)
            assertTrue(e.quality.isNotEmpty())
            assertEquals("https",URI(e.stream).scheme)
            assertNull(URI(e.stream).userInfo)
            val movie=CinemaEntry("example",e.title,year=e.year)
            assertTrue(e.stream in Direct20.forMovie(movie).streams)
            assertTrue(Direct20.forMovie(movie.copy(kind="Сериал")).streams.isEmpty())
            assertTrue(Direct20.forMovie(movie.copy(year="2032")).streams.isEmpty())
        }
        val example=editions20.first{it.original=="Metropolis"}
        assertTrue(Direct20.choices(example.stream,editions20.map{it.stream}).all{
            val row=Direct20.info(it)!!
            row.number==example.number&&row.language==example.language&&kotlin.math.abs(row.seconds-example.seconds)<=30
        })
    }
    @Test fun publicRefresh(){
        val e=editions20.first()
        val p=JSONObject().put("playlistUrl",e.stream)
        val o=JSONObject().put("privacy",JSONObject().put("id",1)).put("licence",JSONObject().put("id",7))
            .put("nsfw",false).put("uuid",e.uuid).put("isLive",false).put("duration",e.seconds)
            .put("streamingPlaylists",JSONArray().put(p))
        assertEquals(e.stream,e.replacement(o))
        p.put("playlistUrl","https://example.org/bad.m3u8")
        assertNull(e.replacement(o))
        p.put("playlistUrl",e.stream)
        assertNull(e.replacement(o.put("nsfw",true)))
        assertNull(e.replacement(o.put("nsfw",false).put("uuid","different")))
    }
    @Test fun perTransportRecovery(){
        Routes20.event("wifi","one",false,10)
        Routes20.event("wifi","one",false,20)
        assertEquals(-3,Routes20.rank("wifi","one",30))
        assertEquals(0,Routes20.rank("vpn","one",30))
        assertEquals(0,Routes20.rank("wifi","one",140000))
        Routes20.event("wifi","one",true,150000)
        assertEquals(3,Routes20.rank("wifi","one",150010))
        assertEquals(0,Routes20.rank("wifi","one",1500000))
    }
    @Test fun resumeVerifiedOnly(){
        val dir=java.nio.file.Files.createTempDirectory("update20").toFile()
        try{
            val data=ByteArray(131079){it.toByte()}
            val digest=MessageDigest.getInstance("SHA-256").digest(data).hex13()
            val r=Release("0.20.0",23,399,"",digest,data.size.toLong())
            val f=PartialUpdate20(dir,r)
            assertTrue(runCatching{f.append(data.inputStream(0,53000),200,null,r.bytes)}.isFailure)
            val resume=PartialUpdate20(dir,r)
            assertEquals(53000L,resume.offset)
            val range="bytes 53000-131078/131079"
            resume.append(data.inputStream(53000,data.size-53000),206,range,-1)
            assertArrayEquals(data,resume.verified().readBytes())
            assertTrue(runCatching{resume.append(data.inputStream(),206,"bytes 1-131078/131079",-1)}.isFailure)
            assertEquals(0L,resume.offset)
            resume.append(ByteArray(data.size).inputStream(),200,null,-1)
            assertTrue(runCatching{resume.verified()}.isFailure)
            assertEquals(0L,resume.offset)
            assertTrue(runCatching{resume.append(data.inputStream(0,53000),200,null,r.bytes)}.isFailure)
            resume.append(data.inputStream(),200,null,r.bytes)
            assertArrayEquals(data,resume.verified().readBytes())
        }finally{dir.deleteRecursively()}
    }
    @Test fun offlineCatalogMatrix(){
        val file=File("src/main/assets/titles-ru.tsv")
        val db=file.bufferedReader().use{Russian191(it)}
        val all=file.readLines().map{it.split('\t')}
        for((kind,n) in listOf("0" to 100,"1" to 30)){
            val sample=all.filter{it[2]==kind}.take(n)
            assertEquals(n,sample.size)
            for(row in sample){
                val e=db.translate(CinemaEntry("cin-"+row[0],row[3],year=row[1],kind=if(kind=="1")"Сериал" else "Фильм"))
                assertTrue(e.title==row[4]||e.title.russian())
                assertEquals(row[0],e.imdb)
            }
        }
        assertTrue(Anima18.shelf.distinctBy{it.imdb}.size>=20)
        for(e in Anima18.shelf){
            assertTrue("Аниме" in e.tags)
            assertFalse(Taste191().accepts(e.copy(rating="8.3")))
        }
    }
    @Test fun typoAndFewVotes(){
        assertTrue(nearTitle20("интерстелар","Интерстеллар"))
        assertTrue(nearTitle20("начлао","Начало"))
        assertFalse(nearTitle20("она","оно"))
        val movie=CinemaEntry("id","Начало",year="2010",genre="Фантастика",rating="8.1",votes=9)
        assertFalse(Taste191().accepts(movie))
        assertTrue(Taste191().accepts(movie.copy(votes=200)))
        assertEquals(9,CatalogVault.readArray(JSONArray().put(CatalogVault.encode(movie))).single().votes)
    }

    @Test fun acceleratedTwoHours(){
        val watch=PlaybackWatch191()
        var bitrate=4200000
        for(i in 0..7200){
            val ms=i*1000L
            val frame=CinemaState(pos=ms,duration=7200000,playing=true,ready=true,height=720)
            assertNull(watch.check(frame,ms))
            if(i<=3600){
                if(i%4==0)bitrate=rate18(bitrate,4200000,if(i%24==0)4 else 0)
                assertTrue(bitrate in 850000..4200000)
                assertTrue(renderFrame20(ms*1000,ms*1000+120000))
                if(i>0)assertFalse(renderFrame20(ms*1000,ms*1000+300000))
            }
        }
    }
}
