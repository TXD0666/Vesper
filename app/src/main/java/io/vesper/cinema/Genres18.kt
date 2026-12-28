package io.vesper.cinema
import androidx.compose.foundation.*
import androidx.compose.animation.core.*
import androidx.compose.ui.semantics.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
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
        "tt0094625|Акира|Akira|1988|124|Боевик, Фантастика",
        "tt0113568|Призрак в доспехах|Ghost in the Shell|1995|83|Боевик, Фантастика",
        "tt0119698|Принцесса Мононоке|Princess Mononoke|1997|134|Фэнтези, Приключения",
        "tt0213338|Ковбой Бибоп|Cowboy Bebop|1998|0|Фантастика, Приключения",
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
@Composable internal fun GenreRail18(value:String,choose:(String)->Unit){
    val tv=LocalContext.current.isTv
    val animate=Continuum23.moving&&!Continuum23.reduced&&Rei.enabled&&LocalOptics.current.effects&&motionAllowed(LocalContext.current)
    val rows=remember{(listOf("","Аниме","Боевик","Фантастика","Детектив","Фэнтези","Ужасы")+genreNames.values).distinct()}
    val state=rememberLazyListState(initialFirstVisibleItemIndex=rows.indexOf(value).coerceAtLeast(0))
    LaunchedEffect(value){
        val i=rows.indexOf(value)
        if(i>=0&&state.layoutInfo.visibleItemsInfo.none{it.index==i})state.scrollToItem(i)
    }
    LazyRow(state=state,horizontalArrangement=Arrangement.spacedBy(7.dp)){
        items(rows,key={"genre.$it"}){g->
            var focused by remember{mutableStateOf(false)}
            val selected=g==value
            val emphasis=if(animate)animateFloatAsState(if(selected||focused)1f else 0f,tween(210),label="genre").value
                else if(selected||focused)1f else 0f
            val label=g.ifEmpty{"Все жанры"}
            val sign=signs191[label]?.let{painterResource(it)}
            val paint=remember{android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)}
            Canvas(Modifier.width(when(g){""->112.dp;"Аниме"->125.dp;else->if(g.length>9)168.dp else 144.dp})
                .height(if(tv)65.dp else 78.dp).semantics{contentDescription=label;this.selected=selected}
                .onFocusChanged{focused=it.isFocused}.clickable{choose(g)}){
                if(emphasis>0)drawRect(Brush.radialGradient(listOf(Color(0xff9982ff).copy(.2f*emphasis),Color.Transparent),center,size.width*.5f))
                if(focused)drawRoundRect(Color.White,cornerRadius=androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()),style=Stroke(2.dp.toPx()))
                if(selected)drawLine(champagne19,Offset(size.width*.35f,size.height*.92f),Offset(size.width*.65f,size.height*.92f),2.dp.toPx(),StrokeCap.Round)
                scale(.93f+.07f*emphasis,center){
                    val ink=if(selected)champagne19 else Color(0xfffaf8ff)
                    if(sign!=null){
                        val h=minOf(size.height*.92f,size.width/2.4f)
                        if(g=="Музыка"||g=="Вестерн"||g=="Криминал"){
                            val y=center.y-h*.37f
                            val u=h/60
                            val x=center.x
                            val accent=ink.copy(alpha=.85f)
                            if(g=="Музыка"){
                                listOf(2,5,3,7,4,6,2).forEachIndexed{i,v->
                                    val dx=x+(i-3)*4*u
                                    drawLine(accent,Offset(dx,y-v*u*.55f),Offset(dx,y+v*u*.55f),1.6f*u,StrokeCap.Round)
                                }
                            }else{
                                for(dir in listOf(-1,1))drawLine(accent,Offset(x+dir*9*u,y),Offset(x+dir*28*u,y),1.3f*u)
                                if(g=="Вестерн")drawPath(Path().apply{
                                    repeat(10){i->
                                        val a=i*Math.PI/5
                                        val r=u*(if(i%2==0)5f else 2f)
                                        val px=x+r*kotlin.math.sin(a).toFloat()
                                        val py=y-r*kotlin.math.cos(a).toFloat()
                                        if(i==0)moveTo(px,py) else lineTo(px,py)
                                    };close()
                                },accent)
                                else for(i in -1..1)drawCircle(accent,1.35f*u,Offset(x+i*5*u,y))
                            }
                        }
                        translate(center.x-h*1.2f,center.y-h*.5f){
                            with(sign){draw(Size(h*2.4f,h),colorFilter=ColorFilter.tint(ink))}
                        }
                    }else drawIntoCanvas{cc->
                        val canvas=cc.nativeCanvas
                        val anime=g=="Аниме"
                        paint.color=ink.toArgb()
                        paint.typeface=android.graphics.Typeface.create("sans-serif-black",1)
                        paint.textSize=size.height*.52f
                        paint.textAlign=android.graphics.Paint.Align.CENTER
                        paint.textSkewX=if(anime)-.22f else 0f
                        paint.letterSpacing=-.025f
                        val word=label.uppercase()
                        val w=paint.measureText(word)
                        canvas.save()
                        canvas.translate(center.x,center.y-if(anime)size.height*.08f else 0f)
                        canvas.scale(minOf(1f,size.width*.82f/w),1f)
                        if(anime)canvas.rotate(-5f)
                        canvas.drawText(word,0f,-(paint.ascent()+paint.descent())*.46f,paint)
                        canvas.restore()
                        if(anime){
                            paint.textSize=size.height*.16f;paint.textSkewX=0f;paint.letterSpacing=.38f
                            if(paint.hasGlyph("ア"))canvas.drawText("アニメ",center.x,size.height*.8f,paint)
                            else drawLine(ink,Offset(size.width*.33f,size.height*.77f),Offset(size.width*.67f,size.height*.71f),1.dp.toPx())
                        }
                    }
                }
            }
        }
    }
}

@Composable internal fun Anime19(modifier:Modifier){
    Box(modifier.clip(RoundedCornerShape(15.dp)),contentAlignment=Alignment.CenterStart){
        Image(androidx.compose.ui.res.painterResource(R.drawable.anima19),null,Modifier.matchParentSize(),contentScale=ContentScale.Crop)
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(Color.Black.copy(.72f),Color.Transparent))))
        Column(Modifier.padding(horizontal=18.dp)){
            Text("Аниме",fontSize=22.sp,fontWeight=FontWeight.Bold,color=Color.White)
            Text("Полный метр и сериалы",fontSize=13.sp,color=Color.White)
        }
    }
}
