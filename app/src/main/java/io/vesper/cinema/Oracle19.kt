package io.vesper.cinema

import androidx.compose.runtime.*
import kotlin.math.*
import kotlin.random.Random

internal data class Orbit19(
    val feed:List<CinemaEntry> = emptyList(),
    val discover:List<CinemaEntry> = emptyList(),
    val reason:String="",
    val genres:List<Pair<String,Int>> = emptyList()
)

internal fun CinemaEntry.score19()=rating.replace(',','.').toDoubleOrNull()?.takeIf{it in 0.1..10.0}?:0.0

/** Only observations on this device. A low explicit rating always overrides implicit feedback. */
internal fun oracle19(all:List<CinemaEntry>,eligible:List<CinemaEntry>,films:List<Film>,sessions:List<Session>,
    saved:List<CinemaEntry>,more:List<CinemaEntry>,less:List<CinemaEntry>,rating:(String)->Int,
    day:Int,rule:PickRule?=null):Orbit19{
    val byId=all.associateBy{it.id}
    val byStamp=all.associateBy{it.stamp}
    fun resolve(f:Film)=byId[f.catalogId]?:byStamp[f.entry().stamp]
    val seen=hashSetOf<String>()
    val avoid=less.mapTo(hashSetOf()){it.stamp}
    val genres=mutableMapOf<String,Int>()
    val interest=mutableMapOf<String,Double>()
    val signals=linkedMapOf<String,Pair<CinemaEntry,Double>>()
    fun add(e:CinemaEntry,w:Double){
        val id=e.stamp
        val prev=signals[id]?.second?:0.0
        if(abs(prev)<abs(w)||w<0)signals[id]=e to w
    }
    val sessionsById=sessions.groupBy{it.filmId}
    for(f in films){
        val e=resolve(f)?:f.entry()
        val log=sessionsById[f.id].orEmpty()
        if(f.lastPlayed>0||log.any{it.watched>0})seen+=e.stamp
        val complete=log.any{it.finished}||f.duration>0&&f.position>=f.duration*.90
        if(complete)e.tags.forEach{genres[it]=(genres[it]?:0)+1}
        when{
            f.favorite->add(e,4.0)
            complete->add(e,2.0)
            log.any{it.progress>=35}->add(e,1.0)
            log.any{it.watched in 15000..120000&&it.progress<8}->add(e,-.45)
        }
    }
    saved.forEach{add(it,1.3)}
    more.forEach{add(it,4.5)}
    byStamp.forEach{(key,e)->
        when(val stars=rating(key)){
            1,2->{avoid+=key;add(e,-4.0)}
            4,5->{seen+=key;add(e,stars.toDouble())}
            3->seen+=key
        }
    }
    less.forEach{add(it,-5.0)}
    fun crew(e:CinemaEntry)=e.people.split(',', '·', '/', ';').asSequence().map{cleanTitle(it.substringAfter(':'))}
        .filter{it.length>5}.distinct().take(6)
    val faces=mutableMapOf<String,Double>()
    val used=hashSetOf<String>()
    val liked=mutableListOf<CinemaEntry>()
    for((e,w) in signals.values){
        val tags=e.tags
        crew(e).forEach{faces[it]=(faces[it]?:0.0)+w}
        for(g in tags){
            interest[g]=(interest[g]?:0.0)+w/sqrt(tags.size.toDouble())
            if(w>0)used+=g
        }
        if(w>=4&&e.stamp !in avoid&&tags.isNotEmpty())liked+=e
    }
    val weights=interest.mapValues{(_,n)->sign(n)*ln(1+abs(n))}
    data class Pick(val film:CinemaEntry,val score:Double,val unfamiliar:Boolean)
    val today=java.text.SimpleDateFormat("yyyy-MM-dd",java.util.Locale.ROOT).format(java.util.Date())
    val choices=eligible.asSequence().filter{it.poster.isNotBlank()&&(it.released.isBlank()||it.released<=today)}
        .distinctBy{it.stamp}.filter{it.stamp !in seen&&it.stamp !in avoid}
        .map{e->
            val tags=e.tags
            val affinity=tags.sumOf{weights[it]?:0.0}/sqrt(max(1,tags.size).toDouble())
            val explore=tags.isNotEmpty()&&tags.none{it in used}&&affinity>=0
            val jitter=Random(e.stamp.hashCode() xor day).nextDouble()
            val quality=(e.score19().takeIf{it>0}?:5.0)*.39
            val mood=if(rule?.accepts(e,emptySet())==true).95 else 0.0
            val people=crew(e).sumOf{faces[it]?:0.0}.coerceIn(-7.0,7.0)*.09
            val direct=if(e.streams.isNotEmpty()).38 else 0.0
            Pick(e,quality+affinity+mood+jitter+people+direct,explore)
        }.sortedByDescending{it.score}.toList()
    val secondary=choices.filter{it.unfamiliar}
    val fresh=if(used.isNotEmpty()&&secondary.size>=3)secondary else choices.drop(4).filterIndexed{i,_->i%5==0}
    val reserve=fresh.mapTo(hashSetOf()){it.film.stamp}
    val familiar=choices.filterNot{it.film.stamp in reserve}.iterator()
    val other=fresh.iterator()
    val feed=buildList{
        while(size<60&&(familiar.hasNext()||other.hasNext())){
            add((if(other.hasNext()&&(size%5==4||!familiar.hasNext()))other else familiar).next().film)
        }
    }
    val first=feed.firstOrNull()
    val seed=liked.maxByOrNull{(it.tags intersect first?.tags.orEmpty()).size}
    val match=seed?.tags.orEmpty() intersect first?.tags.orEmpty()
    val reason=when{
        seed!=null&&match.isNotEmpty()->"Как в «"+seed.title+"»  ·  "+match.first().lowercase()
        used.isNotEmpty()&&first?.tags?.any{it in used}==true->"По твоим жанрам  ·  "+first.tags.first{it in used}.lowercase()
        else->"По рейтингу и жанрам каталога"
    }
    val total=genres.values.sum().coerceAtLeast(1)
    return Orbit19(feed,fresh.map{it.film}.filterNot{it in feed.take(10)}.take(40),reason,
        genres.entries.sortedByDescending{it.value}.take(3).map{it.key to (it.value*100.0/total).roundToInt()})
}

@Composable internal fun rememberOrbit19(all:List<CinemaEntry>,films:List<Film>,sessions:List<Session>,
    saved:List<CinemaEntry>,store:EclipsePrefs,rule:PickRule?):Orbit19{
    val day=eveningDate(System.currentTimeMillis()).hashCode()
    return remember(all,films,sessions,saved,store.rev,day,rule){
        val eligible=store.recommend(all,rng=Random(day))
        oracle19(all,eligible,films,sessions,saved,store.loadList("more"),store.loadList("less"),store::rating,day,rule)
    }
}
