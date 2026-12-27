package io.vesper.cinema
import android.content.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import java.util.Calendar

internal fun minutes15(raw:String):Int{
    val h=Regex("""(\d+)\s*(?:ч|h)""").find(raw)?.groupValues?.get(1)?.toIntOrNull()?:0
    return h*60+(Regex("""(\d+)\s*(?:мин|m)""").find(raw)?.groupValues?.get(1)?.toIntOrNull()?:raw.toIntOrNull()?:0)
}
internal fun rewind15(pos:Long,minutes:Int)=if(minutes<0)0L else (pos-60000L*minutes).coerceAtLeast(0)
internal fun midnight15(e:CinemaEntry)=listOf("триллер","детектив","ужас","мистик","нуар").any{e.genre.contains(it,true)}
internal fun end15(min:Int)=java.text.SimpleDateFormat("HH:mm",java.util.Locale.ROOT).format(java.util.Date(System.currentTimeMillis()+min*60000L))
internal fun replay15(c:Context,f:Film,offset:Long,tint:Int,enabled:List<WebProvider>):Boolean{
    val pages=(listOf(f.url)+f.alternatives).distinct().filter{url->enabled.any{it.pageAllowed(url)}}
    val web=WebProvider.entries.any{it.pageAllowed(f.url)}
    if(web&&pages.isEmpty())return false
    val intent=if(web)Intent(c,WebTheaterActivity::class.java).putStringArrayListExtra("pages",ArrayList(pages))
        .putExtra("film",f.copy(url=pages.first(),alternatives=pages.drop(1),position=offset).json().toString()).putExtra("title",f.title)
        else Intent(c,PlayerActivity::class.java).putExtra("id",f.id).putExtra("resume",offset)
    c.startActivity(intent.putExtra("accent",tint).putExtra("restart",offset==0L))
    return true
}
@Composable internal fun Memory15(f:Film,go:(Long)->Unit){
    var open by remember(f.id){mutableStateOf(false)}
    val ep=if(f.webEpisode>0)"  ·  S${f.webSeason} E${f.webEpisode}" else ""
    Column{
        if(f.duration>0)Box(Modifier.fillMaxWidth().height(3.dp).background(Color.White.copy(.18f))){
            Box(Modifier.fillMaxWidth((f.position.toFloat()/f.duration).coerceIn(0f,1f)).fillMaxHeight().background(Color(0xffcbb5ff)))
        }
        TextButton(onClick={open=true}){Text("MEMORY   ·   "+displayTime(f.position)+ep+"   ›")}
    }
    if(open)AlertDialog(onDismissRequest={open=false},title={Text("На чём остановились?")},text={
        Column(Modifier.verticalScroll(rememberScrollState())){
            Text(f.title+ep)
            Button(onClick={open=false;go(f.position)}){Text("Продолжить с "+displayTime(f.position))}
            Text("Я вообще ничего не помню",color=Color(0xffcfb4ff))
            for(n in listOf(5,15,30,-1)){
                val at=rewind15(f.position,n)
                if(at>0||n<0)TextButton(onClick={open=false;go(at)}){Text(if(n<0)"Начать сначала" else "−$n мин   ·   "+displayTime(at))}
            }
        }
    },confirmButton={TextButton(onClick={open=false}){Text("Назад")}})
}
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Lounge15(entries:List<CinemaEntry>,sessions:List<Session>,close:()->Unit,yesterday:Boolean=false,choose:(CinemaEntry)->Unit){
    val ctx=LocalContext.current
    var i by remember{mutableIntStateOf(Gallery15.id)}
    var section by remember{mutableIntStateOf(if(yesterday)2 else 0)}
    var taps by remember{mutableIntStateOf(0)}
    val clock=remember{clock19(Calendar.getInstance())}
    var max by remember{mutableIntStateOf(120)}
    var spin by remember{mutableIntStateOf(0)}
    val hour=Calendar.getInstance().get(11)
    val today=eveningDate(System.currentTimeMillis())
    val last=sessions.filter{it.evening!=today}.maxByOrNull{it.start}?.evening
    val done=sessions.filter{it.finished}
    Dialog(onDismissRequest=close,properties=androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth=false)){
        CompositionLocalProvider(LocalContentColor provides Color(0xfff5f5ff)){
        Column(Modifier.padding(14.dp).widthIn(max=530.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xff101015)).verticalScroll(rememberScrollState()).padding(18.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
            Row(verticalAlignment=Alignment.CenterVertically){Venus15(hues15[i/8],Modifier.width(161.dp).clickable{taps=(taps+1)%8});Spacer(Modifier.weight(1f));TextButton(onClick=close){Text("Закрыть")}}
            if(taps==7)Text("> VESPER / 00042\n> Леонардо оставил свободное место за столом.",color=champagne19,fontFamily=androidx.compose.ui.text.font.FontFamily.Monospace)
            else if(clock!=null)Text(clock,color=champagne19)
            FlowRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){
                listOf("На вечер","ARCHIVE","Вчера","VESPER ID","UNIVERSE").forEachIndexed{index,t->OutlinedButton(onClick={section=index}){Text(t)}}
            }
            if(section==4)Universe17(entries){close();choose(it)}
            else if(section==3)Recap17Pane(sessions)
            else if(section==1){
                Box(Modifier.fillMaxWidth().aspectRatio(2.4f).clip(RoundedCornerShape(14.dp))){Sky15(i,Modifier.fillMaxSize())}
                Text(artTitle(i)+"   ·   ${i+1}/32",color=hues15[i/8])
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    Button(onClick={i=(i+31)%32}){Text("‹")}
                    Button(onClick={Gallery15.pin(ctx,if(Gallery15.pinned==i)-1 else i)}){Text(if(Gallery15.pinned==i)"Открепить" else "Закрепить")}
                    Button(onClick={i=(i+1)%32}){Text("›")}
                }
                Text("Коллекция   /   "+done.map{it.filmId}.distinct().size+" завершено")
                val count=done.map{it.filmId}.distinct().size
                listOf("Тайная вечеря" to (count>=13),"42 · Ответ на всё" to (count>=42),"День сурка" to done.groupBy{it.filmId}.values.any{it.size>=5},"Режиссёрская версия" to done.any{it.watched>=14400000L}).forEach{(t,ok)->Text((if(ok)"✦   " else "○   ")+t,color=if(ok)hues15[i/8] else Color.LightGray)}
            }else if(section==2){
                Text(last?:"История прошлых вечеров пока пуста")
                val log=sessions.filter{it.evening==last}.sortedBy{it.start}
                for(s in log)Text(s.time+"   "+s.title+"  ·  "+s.progress+"%")
                if(log.isNotEmpty()){
                    Text("Время просмотра   "+displayTime(log.sumOf{it.watched}))
                    Text(if(log.any{it.category==Mood.OBLIVION})"Вы вышли в астрал. Временная линия восстановлена." else "Экипаж вернулся на Землю.",color=hues15[i/8])
                }
            }else{
                Text(if(hour<6)"MIDNIGHT   /   Для тех, кто ещё здесь" else "Во сколько закончим?",fontSize=19.sp)
                if(taps==7)Text("> VESPER / 00042\n> Леонардо оставил свободное место за столом.",color=champagne19,fontFamily=androidx.compose.ui.text.font.FontFamily.Monospace)
            else if(clock!=null)Text(clock,color=champagne19)
            FlowRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){
                    (listOf(90,120,180,0)+if(hour<6)listOf(-1) else emptyList()).forEach{n->
                        OutlinedButton(onClick={max=n;spin++}){Text((if(n==max)"✓ " else "")+when(n){0->"Любой";-1->"MIDNIGHT";else->"$n мин"})}
                    }
                }
                val movie=remember(max,spin,entries){
                    val all=entries.filter{it.kind!="Сериал"&&!it.id.startsWith("open-")&&when(max){-1->midnight15(it);0->true;else->minutes15(it.runtime) in 1..max}}
                    all.shuffled(kotlin.random.Random(spin/1000+today.hashCode())).let{it.getOrNull(spin%it.size.coerceAtLeast(1))}
                }
                if(movie==null)Text("Нет подходящих фильмов. Расширь диапазон.") else{
                    Row(verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(58.dp,84.dp).clip(RoundedCornerShape(9.dp))){
                        Sky15(i,Modifier.matchParentSize())
                        val image=movie.poster.ifBlank{movie.backdrop}
                        if(image.startsWith("https://"))coil.compose.AsyncImage(image,null,Modifier.matchParentSize(),contentScale=androidx.compose.ui.layout.ContentScale.Crop)
                    };Spacer(Modifier.width(14.dp));Text(movie.title,fontSize=22.sp,lineHeight=25.sp)}
                    Text(listOf(movie.year,movie.genre,movie.runtime).filter{it.isNotBlank()}.joinToString("  ·  "))
                    val min=minutes15(movie.runtime)
                    if(min>0)Text("Конец примерно в "+end15(min),color=hues15[i/8])
                    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        Button(onClick={close();choose(movie)}){Text("О фильме")}
                        OutlinedButton(onClick={spin++}){Text("Другой")}
                    }
                }
            }
        }
    }
}

}
