package io.vesper.cinema
import org.junit.Test
import org.junit.Assert.*
import org.json.JSONObject

class EclipseTest {
    private val sample=CinemaEntry("i","Кино",year="2000",kind="Фильм",genre="Боевик, Комедия",rating="7.5",runtime="93 мин")
    private val list=(1..72).map{sample.copy(id="f$it",title="Кино $it",year=(1950+it).toString())}
    @Test fun exclusionsWin(){
        val beer=PickRule.defaults(Mood.BEER)
        assertTrue(beer.accepts(sample,emptySet()))
        for(tag in listOf("Romance","Мелодрама","романтика","Ужасы")){
            assertFalse(beer.accepts(sample.copy(genre="Боевик, $tag"),emptySet()))
        }
        assertFalse(beer.accepts(sample.copy(kind="Сериал"),emptySet()))
        assertFalse(beer.accepts(sample.copy(genre=""),emptySet()))
    }
    @Test fun filters(){
        val r=PickRule(setOf("Драма","Боевик"),from=2000,to=2000,rating=75,maxMinutes=93,unseen=true)
        assertTrue(r.accepts(sample,emptySet()))
        assertFalse(r.copy(all=true).accepts(sample,emptySet()))
        assertFalse(r.accepts(sample.copy(year=""),emptySet()))
        assertFalse(r.accepts(sample.copy(year="2001"),emptySet()))
        assertFalse(r.accepts(sample.copy(year="1999"),emptySet()))
        assertFalse(r.accepts(sample.copy(runtime=""),emptySet()))
        assertFalse(r.accepts(sample.copy(runtime="94 мин"),emptySet()))
        assertFalse(r.accepts(sample.copy(rating="7.4"),emptySet()))
        assertFalse(r.accepts(sample,setOf(sample.stamp)))
        assertFalse(r.accepts(sample,setOf(sample.id)))
        assertFalse(r.copy(direct=true).accepts(sample,emptySet()))
    }
    @Test fun threeStates(){
        val start=PickRule()
        val r=start.cycle("Боевик")
        assertTrue("Боевик" in r.include)
        val skip=r.cycle("Боевик")
        assertTrue("Боевик" in skip.omit)
        assertEquals(start,skip.cycle("Боевик"))
        assertEquals(skip,PickRule.from(JSONObject(skip.json().toString())))
    }
    @Test fun everyTournament(){
        for(v in variants)for(size in listOf(4,8,16,32)){
            var g=Contest.create(list,size,v)
            val chosen=g.waiting.first()
            while(!g.done){
                assertTrue(g.log.size<=size)
                assertEquals(g.waiting.distinctBy{it.stamp},g.waiting)
                g=g.vote(0)
            }
            assertEquals(size-(if(v=="Второй шанс")0 else 1),g.log.size)
            assertEquals(chosen,g.waiting.single())
        }
    }
    @Test fun rejectBoth(){
        for(v in variants){
            var g=Contest.create(list,8,v)
            var seen=emptySet<String>()
            while(!g.done){
                assertTrue(g.log.size<40)
                val rejected=g.waiting.take(2).map{it.id}
                assertTrue(rejected.none{it in seen})
                seen=seen+rejected
                g=g.vote(-1)
            }
            assertFalse(g.hasWinner)
        }
    }
    @Test fun oddBye(){
        var g=Contest.create(list.take(8),8,variants.first()).vote(-1)
        while(!g.done)g=g.vote(1)
        assertEquals(1,g.waiting.size)
        assertFalse(g.waiting.single() in list.take(2))
    }
    @Test fun program(){
        assertEquals(2,schedule(list,196,10).size)
        assertEquals(1,schedule(list,195,10).size)
        assertEquals(0,schedule(list,92,10).size)
        assertEquals(1,schedule(listOf(sample,sample.copy(id="alias")),400,15).size)
    }
    @Test fun validScreenData(){
        val o=JSONObject("""{"playing":true,"duration":6000000,"position":93200,"ready":4,"tracks":[{"key":"Сезон","index":1,"items":["1","2"]},{"key":"Звук","index":0,"items":["RHS"]}]}""")
        val state=CinemaState.from(o)!!
        assertEquals(2,state.menus.size)
        assertEquals("RHS",state.menus.last().titles.first())
        assertEquals("01:33",displayTime(state.pos))
        assertEquals("1:40:00",displayTime(state.duration))
        assertNull(CinemaState.from(o.put("position",-1)))
        assertNull(CinemaState.from(o.put("duration",1000).put("position",100)))
    }
    @Test fun episodeNumberComesFromTheSource(){
        val series=ControlList("Серия",listOf("Спецвыпуск","1 серия","9 серия"),1)
        assertEquals("Серия 1",series.caption())
        assertEquals("Серия 9",series.copy(current=2).caption())
        assertEquals("Спецвыпуск",series.copy(current=0).caption())
        assertEquals("Серия",series.copy(current=-1).caption())
        assertEquals("Субтитры · Выкл",ControlList("Субтитры",listOf("Выкл"),0).caption())
    }
    @Test fun posterTitles(){
        val e=RebornIndex.featured.first()
        assertTrue(PickRule.defaults(Mood.OBLIVION).accepts(e,emptySet()))
    }
}
