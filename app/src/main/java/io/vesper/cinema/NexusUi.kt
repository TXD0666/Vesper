package io.vesper.cinema

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val dim=Color(0xFFBBBBBF)

@Composable internal fun SourceLine(options:NexusPrefs,checks:Map<WebProvider,CheckResult>,pending:Boolean,direct:Int?=null,show:()->Unit){
    val accent=MaterialTheme.colorScheme.primary
    val available=checks.values.count{it.option!=null}
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(accent.copy(.075f))
        .clickable(onClick=show).padding(horizontal=16.dp,vertical=13.dp),verticalAlignment=Alignment.CenterVertically){
        if(pending)CircularProgressIndicator(Modifier.size(12.dp),strokeWidth=1.5.dp)
        else Box(Modifier.size(8.dp).background(if(available>0||(direct?:0)>0)accent else dim,CircleShape))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)){
            Text("NEXUS   /   "+when{
                direct!=null&&direct>0->"ВИДЕО · "+direct
                options.enabled.isEmpty()->"ВЫКЛ."
                pending->"ПОИСК · "+checks.size+" / "+options.enabled.size
                else->"САЙТЫ · $available ИЗ "+options.enabled.size
            },color=accent,letterSpacing=1.6.sp,fontSize=10.sp,fontWeight=FontWeight.Bold)
            Text("Озвучка · "+options.voice,color=Color.White,fontSize=14.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
        Text("Источники  ›",color=accent,fontSize=13.sp,fontWeight=FontWeight.SemiBold)
    }
}

@Composable internal fun NexusPanel(film:String,opts:NexusPrefs,checks:Map<WebProvider,CheckResult>,
    pending:Boolean,save:(NexusPrefs)->Unit,refresh:()->Unit,launch:((WebOption)->Unit)?,dismiss:()->Unit,direct:List<String>,open:(String)->Unit,movie21:CinemaEntry?=null){
    VesperSheet("NEXUS",dismiss,expanded=true){
        Text(film,fontWeight=FontWeight.SemiBold,fontSize=17.sp,color=MaterialTheme.colorScheme.primary)
        if(direct.isNotEmpty()){
            Text("Прямое видео · "+direct.size,color=Color.White,fontWeight=FontWeight.Bold)
            direct.forEach{url->
                val info=Direct20.info(url)
                TextButton(onClick={open(url)},modifier=Modifier.fillMaxWidth()){
                    Column(Modifier.fillMaxWidth()){
                        Text(info?.label?:Routes20.host(url),color=Color.White,fontWeight=FontWeight.SemiBold)
                        Text(info?.summary?:streamName(url),color=dim,fontSize=13.sp)
                        info?.let{Text(it.licence,color=dim,fontSize=11.sp)}
                    }
                }
            }
        }
        val context=LocalContext.current
        val available=checks.values.count{it.option!=null&&it.provider in opts.enabled}
        val net=Routes20.network(context)
        val route=when(net){
            "vpn"->"VPN активен"
            "offline"->"Нет подключения"
            "mobile"->"Мобильная сеть · без VPN"
            "wifi"->"Wi-Fi · без VPN"
            "wired"->"Кабель · без VPN"
            else->"Текущая сеть"
        }
        Text(route,color=dim,fontSize=13.sp)
        Text("NEXUS 3.0    ·    Сайтов · "+WebProvider.entries.size+"    /    Страниц с плеером · "+available,color=Color.White,fontWeight=FontWeight.Bold)
        val started=checks.values.count{r->r.provider in opts.enabled&&r.option?.hit?.page?.let{Routes20.played(net,it)}==true}
        if(started>0)Text("Видео запускалось в этой сети · $started",color=Color(0xFFAAE9C0),fontSize=14.sp)
        if(pending)LinearProgressIndicator(progress={checks.size.toFloat()/opts.enabled.size.coerceAtLeast(1)},modifier=Modifier.fillMaxWidth())
        if(!pending&&checks.isNotEmpty()&&available==0&&direct.isEmpty())
            Text(pulseSummary(checks.values),color=Color.White,fontSize=14.sp)
        Row(verticalAlignment=Alignment.CenterVertically){
            Text("При ошибке сменить сайт",Modifier.weight(1f),fontSize=14.sp,color=Color.White)
            Switch(opts.fallback,onCheckedChange={save(opts.copy(fallback=it))})
        }
        if(movie21!=null)ServicesPanel18(movie21)
        Text("Любимая озвучка",fontWeight=FontWeight.SemiBold)
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(7.dp)){
            for(v in voiceLabels)Pill(v,opts.voice==v){save(opts.copy(voice=v))}
        }
        Text("Отмечаем запуск, когда видео пошло. Некоторые плееры сайта не сообщают о воспроизведении.",fontSize=12.sp,color=dim,lineHeight=17.sp)
        val order=if(pending)WebProvider.entries.sortedByDescending{it.eclipse}
            else WebProvider.entries.sortedWith(compareByDescending<WebProvider>{it in opts.enabled}
                .thenByDescending{checks[it]?.option!=null}.thenByDescending{site->checks[site]?.option?.let{Routes20.priority(net,it,opts.preferred,android.os.SystemClock.elapsedRealtime())}?:-40}
                .thenByDescending{Routes20.rank(net,it.domain)}.thenByDescending{it.eclipse}
                .thenBy{checks[it]?.elapsed?:Long.MAX_VALUE})
        for(p in order)key(p.key){
            val checked=p in opts.enabled
            val result=checks[p]
            val option=result?.option
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF18181B)).padding(horizontal=14.dp,vertical=9.dp)){
                Row(verticalAlignment=Alignment.CenterVertically){
                    Column(Modifier.weight(1f)){
                        Text(p.label+(if(p.eclipse)"  ·  ECLIPSE" else ""),fontSize=16.sp,fontWeight=FontWeight.SemiBold)
                        Text(when{
                            !checked->"Поиск выключен"
                            result==null->if(pending)"Проверяем…" else "Ещё не проверяли"
                            option!=null&&Routes20.played(net,option.hit.page)==true->"Видео запускалось на этом устройстве"
                            option!=null&&Routes20.played(net,option.hit.page)==false->"Сбой запуска этого фильма"
                            result.option!=null&&Routes20.rank(net,p.domain)<0->"Был сбой запуска · можно повторить"
                            option!=null->if(p.eclipse)"Плеер найден · запуск не проверен" else "Плеер сайта · запуск не проверен"
                            result.status=="HTTP 403"->"Сайт отклонил запрос · 403"
                            else->result.status+" · "+result.elapsed+" мс"
                        },fontSize=12.sp,lineHeight=16.sp,color=dim)
                    }
                    Switch(checked,onCheckedChange={on->
                        save(opts.copy(enabled=WebProvider.entries.filter{if(it==p)on else it in opts.enabled},
                            preferred=if(!on&&p.key==opts.preferred)"" else opts.preferred))
                    })
                }
                if(result!=null&&checked){
                    Text("Проверено в "+clockAt(result.timestamp)+"  ·  "+p.domain,color=dim,fontSize=11.sp)
                    if(option!=null){
                        val capabilities=Memory22.seen(context,option.hit.page)
                        if(capabilities.isNotBlank())Text("В плеере · $capabilities",color=Color(0xFFA9E2C2),fontSize=13.sp)
                        if(option.voices.isNotEmpty())Text("По карточке · "+option.voices.joinToString("  /  "),fontSize=12.sp,lineHeight=17.sp,color=dim)
                        if(launch!=null)TextButton(onClick={launch(option)}){Text("▶   Открыть плеер")}
                    }
                }
            }
        }
        OutlinedButton(onClick=refresh,enabled=!pending&&opts.enabled.isNotEmpty(),modifier=Modifier.fillMaxWidth()){
            Text(if(pending)"Проверяем…" else "Обновить результаты")
        }
        Text("Открывать первым",fontWeight=FontWeight.SemiBold)
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(7.dp)){
            Pill("Авто",opts.preferred.isBlank()){save(opts.copy(preferred=""))}
            for(p in opts.enabled)Pill(p.label,opts.preferred==p.key){save(opts.copy(preferred=p.key))}
        }
        Text("Сайты получают название и год. Найденный плеер может зависеть от региона или содержать рекламу. Не вводи на сторонних страницах пароли или данные карты.",fontSize=12.sp,color=dim,lineHeight=17.sp)
        Button(onClick=dismiss,modifier=Modifier.fillMaxWidth()){Text("Готово")}
    }
}

internal fun eveningNote(entry:CinemaEntry):String=when(entry.title){
    "Интерстеллар"->"Один час на планете Миллер — семь лет на Земле. Завтра на работу можно не идти."
    "Дюна"->"Спайс есть. А кто забыл лёд?"
    "Во все тяжкие"->"После первой серии все химики. После третьей уже звонят Солу."
    "Начало"->"Если уснёшь, фильм продолжится внутри."
    "Форсаж"->"За семью. И за того, кто сегодня вызовет такси."
    "Мальчишник в Вегасе"->"Документалка о том, зачем мы сделали «Вспомнить прошлое»."
    "Оппенгеймер"->"Три часа. Отличный повод заранее договориться, кто ставит на паузу."
    else->""
}
