package io.vesper.cinema
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import org.json.JSONObject

internal object Anima18{
    val shelf=listOf(
        "tt5311514|Твоё имя|Your Name|2016|106|Мелодрама, Фэнтези",
        "tt0245429|Унесённые призраками|Spirited Away|2001|125|Фэнтези, Приключения",
        "tt0347149|Ходячий замок|Howl's Moving Castle|2004|119|Фэнтези, Приключения",
        "tt5323662|Форма голоса|A Silent Voice|2016|130|Драма",
        "tt9426210|Дитя погоды|Weathering with You|2019|112|Мелодрама, Фэнтези",
        "tt16428256|Судзумэ, закрывающая двери|Suzume|2022|122|Фэнтези, Приключения",
        "tt6587046|Мальчик и птица|The Boy and the Heron|2023|124|Фэнтези, Приключения",
        "tt2591814|Сад изящных слов|The Garden of Words|2013|46|Драма, Мелодрама",
        "tt2560140|Атака титанов|Attack on Titan|2013|0|Боевик, Фэнтези",
        "tt0877057|Тетрадь смерти|Death Note|2006|0|Детектив, Триллер",
        "tt1355642|Стальной алхимик. Братство|Fullmetal Alchemist Brotherhood|2009|0|Боевик, Фэнтези",
        "tt9335498|Клинок, рассекающий демонов|Demon Slayer|2019|0|Боевик, Фэнтези",
        "tt12343534|Магическая битва|Jujutsu Kaisen|2020|0|Боевик, Фэнтези",
        "tt0851578|Паприка|Paprika|2006|90|Боевик, Фантастика",
        "tt4508902|Ванпанчмен|One Punch Man|2015|0|Комедия, Боевик",
        "tt22248376|Провожающая в последний путь Фрирен|Frieren Beyond Journey's End|2023|0|Фэнтези, Приключения"
    ).map{
        val a=it.split('|');val id=a[0];val series=a[4]=="0"
        CinemaEntry("ani-"+id,a[1],a[2],a[3],if(series)"Сериал" else "Мультфильм",
            poster="https://images.metahub.space/poster/medium/"+id+"/img",
            backdrop="https://images.metahub.space/background/medium/"+id+"/img",
            runtime=if(series)"" else a[4]+" мин",imdb=id,genre="Аниме, Мультфильм, "+a[5],country="Japan",source="ANIMA")
    }
    fun parse(body:String):List<CinemaEntry>{
        val data=JSONObject(body).getJSONArray("data")
        return (0 until minOf(data.length(),30)).mapNotNull{index->
            val o=data.optJSONObject(index)?:return@mapNotNull null
            val id=o.optInt("mal_id")
            val title=sequenceOf("title_english","title").map{o.optString(it)}.firstOrNull{it.isNotBlank()&&it!="null"}?:return@mapNotNull null
            val type=o.optString("type")
            val genre=o.optJSONArray("genres")
            val tags=(0 until (genre?.length()?:0)).mapNotNull{genre?.optJSONObject(it)?.optString("name")}
            if(id<=0||type !in listOf("Movie","TV","ONA","OVA")||o.optString("rating").startsWith("Rx")||tags.any{it=="Hentai"||it=="Erotica"})return@mapNotNull null
            val y=o.optJSONObject("aired")?.optString("from")?.take(4)?.toIntOrNull()?:return@mapNotNull null
            val img=o.optJSONObject("images")?.optJSONObject("jpg")?.optString("large_image_url").orEmpty()
            CinemaEntry("mal-"+id,title,year=y.toString(),kind=if(type=="Movie")"Мультфильм" else "Сериал",
                genre=(listOf("Аниме","Мультфильм")+tags.mapNotNull{genreNames[it]}).distinct().joinToString(", "),
                source="MyAnimeList · Jikan",page="https://myanimelist.net/anime/"+id,
                poster=img.takeIf{it.startsWith("https://cdn.myanimelist.net/")}.orEmpty(),country="Japan",
                rating=o.optDouble("score").takeIf{it in 0.1..10.0}?.toString().orEmpty())
        }
    }
    fun fetch(page:Int):List<CinemaEntry>{
        val path=if(page==0)"seasons/now?sfw=true&limit=24" else "top/anime?sfw=true&limit=24&page="+page
        return parse(CinemaCatalog.json("https://api.jikan.moe/v4/"+path))
    }
}
internal val curated18 by lazy{RebornIndex.featured+Anima18.shelf}
internal val CinemaEntry.domestic18 get()=id.startsWith("mos-")||country.lowercase().split(',', '/').any{
    it.trim() in listOf("ru","russia","ussr","soviet union","россия","ссср")
}
@Composable internal fun GenreRail18(all:List<CinemaEntry>,value:String,choose:(String)->Unit){
    val tv=LocalContext.current.isTv
    val shades=listOf(Color(0xff6878cb),Color(0xffc24778),Color(0xffd26839),Color(0xff437ed6),Color(0xff8e64de),Color(0xff138a89))
    val rows=remember(all){
        (listOf("","Аниме","Боевик","Фантастика","Комедия","Ужасы")+genreNames.values).distinct().map{g->
            val pool=if(g=="")all else all.filter{g in it.tags}
            Triple(g,pool.size,pool.firstOrNull{it.backdrop.isNotBlank()}?:pool.firstOrNull{it.poster.isNotBlank()})
        }
    }
    LazyRow(horizontalArrangement=Arrangement.spacedBy(9.dp)){
        itemsIndexed(rows,key={_,r->"genre."+r.first}){i,(g,count,film)->
            var focused by remember{mutableStateOf(false)}
            val selected=g==value
            val shape=RoundedCornerShape(15.dp)
            val tone=shades[i%shades.size]
            Box(Modifier.width(if(tv)152.dp else 150.dp).height(if(tv)70.dp else 86.dp).clip(shape).background(tone)
                .border(if(focused)3.dp else if(selected)2.dp else 1.dp,if(focused||selected)Color.White else Color.White.copy(.15f),shape)
                .onFocusChanged{focused=it.isFocused}.clickable{choose(g)}.padding(if(focused)3.dp else if(selected)2.dp else 1.dp).clip(shape)){
                if(i in 0..2)Emblem18(i,Modifier.matchParentSize())
                else Sky15((i*7+5)%32,Modifier.matchParentSize())
                val art=film?.backdrop?.ifBlank{film.poster}.orEmpty()
                if(i!=1&&art.startsWith("https://"))AsyncImage(art,null,Modifier.matchParentSize(),contentScale=ContentScale.Crop)
                Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(tone.copy(.56f),Color.Transparent))))
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color.Black.copy(.83f)))))
                Text(if(selected)"✓" else if(g=="Аниме")"アニメ" else if(count>0)count.toString() else "·",color=Color.White,fontWeight=FontWeight.Bold,
                    fontSize=12.sp,modifier=Modifier.align(Alignment.TopEnd).padding(7.dp).background(Color.Black.copy(.57f),RoundedCornerShape(8.dp)).padding(horizontal=6.dp,vertical=1.dp))
                Text(g.ifEmpty{"Все жанры"},fontWeight=FontWeight.Bold,color=Color.White,fontSize=if(g.length>13)13.sp else 16.sp,maxLines=2,lineHeight=17.sp,
                    modifier=Modifier.align(Alignment.BottomStart).padding(horizontal=10.dp,vertical=9.dp))
            }
        }
    }
}

@Composable private fun Emblem18(style:Int,modifier:Modifier){
    Canvas(modifier){
        val w=size.width;val h=size.height
        val night=Color(0xff0a0a17)
        val sun=Offset(.62f*w,.40f*h)
        when(style){
            0->{
                drawRect(Brush.linearGradient(listOf(Color(0xff9aabfd),Color(0xff20294f),night)))
                rotate(-24f){
                    val film=Color(0xffc7d7ff)
                    drawRect(night,Offset(-w*.1f,h*.12f),Size(w*1.3f,h*.68f))
                    for(j in -2..17)for(y in listOf(.155f,.705f)){
                        drawRect(film,Offset(w*j*.075f,h*y),Size(w*.041f,h*.059f))
                    }
                    for(j in -1..3)drawRect(Brush.linearGradient(listOf(film,Color(0xff434a88),night)),
                        Offset(w*(.12f+.36f*j),h*.26f),Size(w*.33f,h*.40f))
                    drawCircle(Color.White.copy(.65f),.135f*h,Offset(w*.63f,h*.46f))
                    drawPath(Path().apply{moveTo(.61f*w,h*.38f);lineTo(.68f*w,h*.46f);lineTo(.61f*w,h*.54f);close()},night)
                }
            }
            1->{
                drawRect(Brush.verticalGradient(listOf(Color(0xff391e57),Color(0xffff7e87),Color(0xffffd6a4))))
                drawCircle(Color(0xffffe7b5),.30f*h,sun)
                val random=kotlin.random.Random(42)
                repeat(2){j->
                    val ridge=Path().apply{
                        moveTo(0f,h)
                        for(k in 0..48)lineTo(w*k/48,h*(.50f+.15f*j+.1f*kotlin.math.sin(.27f*k+j)+.08f*random.nextFloat()))
                        lineTo(w,h);close()
                    }
                    drawPath(ridge,if(j==0)Color(0xffa84869)else Color(0xff461d42))
                }
                for(x in listOf(.50f,.74f)){
                    drawLine(night,Offset(w*x,.25f*h),Offset(w*(x+(x-.62f)*.2f),h*.89f),w*.037f)
                }
                drawLine(night,Offset(w*.43f,h*.405f),Offset(w*.81f,h*.405f),h*.044f)
                drawLine(night,Offset(w*.62f,h*.25f),Offset(w*.62f,h*.42f),h*.052f)
                drawPath(Path().apply{moveTo(w*.37f,h*.18f);quadraticBezierTo(w*.62f,h*.29f,w*.87f,h*.18f)
                    lineTo(w*.83f,h*.27f);quadraticBezierTo(w*.62f,h*.34f,w*.41f,h*.27f);close()},night)
                repeat(28){drawCircle(Color.White.copy(.84f),h*random.nextFloat()*.013f,Offset(w*random.nextFloat(),h*.63f*random.nextFloat()))}
            }
            else->{
                drawRect(Brush.radialGradient(listOf(Color(0xffffe695),Color(0xffed6730),night),sun,w*.54f))
                val rng=kotlin.random.Random(808)
                repeat(130){
                    val r=rng.nextFloat()*w
                    val y=rng.nextFloat()*h
                    drawLine(Color(0xffffdb97).copy(rng.nextFloat()),Offset(r,y),Offset(r+w*rng.nextFloat()*.19f,y-h*.09f),h*.007f)
                }
                repeat(25){k->
                    val y=(.24f+.59f*rng.nextFloat())*h
                    drawRect(night,Offset(k*w/25,y),Size(w/24,h-y))
                }
            }
        }
    }
}
