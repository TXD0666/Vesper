package io.vesper.cinema

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

@Composable internal fun Score19(e:CinemaEntry,modifier:Modifier){
    val score=e.score19()
    if(score<=0)return
    val tone=when{score>=8.5->champagne19;score>=7->Color(0xff9bf2cc);else->Color(0xffe6e2fc)}
    Text(e.rating,modifier.padding(7.dp).background(tone,RoundedCornerShape(6.dp)).padding(horizontal=6.dp,vertical=2.dp),
        color=Color(0xff11111b),fontSize=12.sp,lineHeight=14.sp,maxLines=1,fontWeight=FontWeight.Bold)
}

@Composable internal fun Picks19(title:String,reason:String,entries:List<CinemaEntry>,expand:()->Unit,open:(CinemaEntry)->Unit){
    if(entries.isEmpty())return
    Column{
        Row(verticalAlignment=Alignment.CenterVertically){
            Text(title,Modifier.weight(1f),fontSize=21.sp,color=Color.White,fontWeight=FontWeight.Bold)
            TextButton(onClick=expand){Text("Все  ›",color=champagne19)}
        }
        if(reason.isNotBlank())Text(reason,Modifier.padding(bottom=12.dp),fontSize=13.sp,lineHeight=17.sp,color=Color(0xffd0cddd),maxLines=2,overflow=TextOverflow.Ellipsis)
        LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp)){
            items(entries.take(10),key={it.stamp}){e->
                Column(Modifier.width(139.dp).clickable{open(e)}){
                    Box{
                        Art(e,Modifier.fillMaxWidth().aspectRatio(.70f).clip(RoundedCornerShape(13.dp)))
                        Score19(e,Modifier.align(Alignment.TopStart))
                    }
                    Text(e.title,Modifier.padding(top=6.dp),color=Color.White,fontSize=14.sp,lineHeight=17.sp,fontWeight=FontWeight.Medium,maxLines=2,overflow=TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable internal fun Passport19(sessions:List<Session>,orbit:Orbit19,relics:List<Relic>,open:()->Unit){
    val count=remember(sessions){sessions.filter{it.finished&&it.evening.startsWith(yearNow.toString())}.distinctBy{it.filmId}.size}
    val earned=relics.count{it.earned}
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(21.dp)).background(Brush.linearGradient(listOf(Color(0xff242037),Color(0xff090910)))).clickable(onClick=open)){
        Image(painterResource(R.drawable.orbit19),null,Modifier.align(Alignment.TopEnd).offset(x=26.dp,y=(-18).dp).size(157.dp).graphicsLayer{alpha=.65f})
        Column(Modifier.padding(17.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text("VESPER   /   "+yearNow,color=champagne19,fontSize=12.sp,letterSpacing=2.sp)
            Text(if(count>0)"Досмотрено за год  ·  "+count else "Паспорт зрителя",Modifier.fillMaxWidth(.77f),fontWeight=FontWeight.Bold,color=Color.White,fontSize=20.sp,lineHeight=24.sp)
            if(orbit.genres.isNotEmpty()){
                Text("Любимые жанры",color=Color(0xffd9d3e8),fontSize=13.sp)
                orbit.genres.forEach{(genre,percent)->
                    Row(Modifier.fillMaxWidth(.82f),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
                        Text(genre,Modifier.weight(1.3f),fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis,color=Color.White)
                        Box(Modifier.weight(1f).height(4.dp).background(Color.White.copy(.17f),RoundedCornerShape(3.dp))){
                            Box(Modifier.fillMaxHeight().fillMaxWidth(percent/100f).background(Color(0xffc7adff),RoundedCornerShape(3.dp)))
                        }
                        Text("$percent%",fontSize=12.sp,color=Color.White)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("Достижения   "+earned+" / "+relics.size+"    ›",color=Color.White,fontSize=15.sp,fontWeight=FontWeight.Medium)
            val last=relics.lastOrNull{it.earned}
            Text(last?.let{"✧   "+it.title} ?: "Досмотри фильм, чтобы начать коллекцию",color=champagne19,fontSize=13.sp)
        }
    }
}

internal fun secret19(q:String)=when(q.trim().uppercase()){
    "42"->"Ответ найден. Осталось вспомнить вопрос."
    "REI"->"零   /   Всё начинается с нуля."
    "OBLIVION"->"Если мы уже смотрели этот фильм, кто стёр воспоминания?"
    "DA VINCI","ДА ВИНЧИ"->"Место за столом для тринадцатого зрителя."
    "HELLO WORLD"->"Hello, зритель. Сеанс начался."
    "ADMIN"->"Хорошая попытка."
    "VESPER"->"Венера уже на небе. Пора выбрать фильм."
    "Я НЕ ЗНАЮ"->"Доверить выбор ORACLE"
    "ЧТО МЫ ВЧЕРА СМОТРЕЛИ","ЧТО МЫ ВЧЕРА СМОТРЕЛИ?"->"Открыть прошлый вечер"
    else->null
}
internal fun clock19(c:java.util.Calendar):String?{
    val hour=c.get(11)
    val minute=c.get(12)
    return when{
        hour==3&&minute==33->"03:33   /   У горизонта событий время замерло."
        hour==4&&minute==4->"04:04   /   Сон не найден."
        hour==11&&minute==11->"✦   11:11   Загадай фильм."
        c.get(5)==13&&c.get(7)==6->"Пятница, 13-е. Кажется, за окном кто-то есть."
        c.get(2)==11&&c.get(5)==31->"Последний сеанс года. Успеем до полуночи?"
        c.get(2)==3&&c.get(5)==1->"Сегодня все спойлеры выдуманы."
        else->null
    }
}
