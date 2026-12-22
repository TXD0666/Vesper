package io.vesper.cinema
import kotlin.random.Random

internal val epochs=listOf("Современность","Нулевые","Ностальгия","Вне времени","Свой диапазон")
internal fun epoch(y:Int)=when{
    y>=2020->0
    y>=2010->1
    y>=2000->2
    y>=1990->3
    else->4
}
internal fun mixYears(rows:List<CinemaEntry>,random:Random=Random.Default):List<CinemaEntry>{
    val buckets=List(5){mutableListOf<CinemaEntry>()}
    val weights=intArrayOf(50,32,14,3,1)
    for(e in rows)buckets[epoch(e.year.toIntOrNull()?:0)].add(e)
    buckets.forEach{it.shuffle(random)}
    return buildList{
        while(size<rows.size){
            var pick=random.nextInt(buckets.indices.sumOf{if(buckets[it].isNotEmpty())weights[it] else 0})
            for(i in buckets.indices)if(buckets[i].isNotEmpty()){
                pick-=weights[i]
                if(pick<0){add(buckets[i].removeAt(buckets[i].lastIndex));break}
            }
        }
    }
}
internal fun EclipsePrefs.range():IntRange?=when(era){
    1->2000..2009
    2->1980..1999
    4->low..high
    else->null
}
internal fun EclipsePrefs.recommend(rows:List<CinemaEntry>,rule:PickRule=PickRule(),rng:Random=Random.Default):List<CinemaEntry>{
    val custom=rule.to>0||rule.from>0&&Mood.entries.none{rule==PickRule.defaults(it)}
    val years=if(custom)null else range()
    val taste=taste191()
    val muted=loadList("less")
    val mutedKeys=muted.mapTo(hashSetOf()){it.stamp}
    val eligible=rows.filter{e->
        val y=e.year.toIntOrNull()?:0
        (custom||era!=0||y>=2005)&&(years==null||y in years)&&allows(e)&&taste.accepts(e)&&
            e.stamp !in mutedKeys&&rating(e.stamp) !in 1..2
    }
    val order=if(!custom&&era==0)mixYears(eligible,rng) else eligible.shuffled(rng)
    val boosted=loadList("more").mapNotNull{it.tags.firstOrNull()}.toSet()
    val tags=muted.mapNotNull{it.tags.firstOrNull()}.toSet()
    return order.sortedBy{e->
        when{
            !e.title.russian()&&e.title.any{it.isLetter()}->3
            e.tags.firstOrNull() in tags->2
            !custom&&era==0&&e.id.startsWith("mos-")->1
            e.tags.firstOrNull() in boosted->-1
            else->0
        }
    }
}
