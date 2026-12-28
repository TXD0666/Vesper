package io.vesper.cinema

import android.app.Activity
import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

internal val Context.trinityMode get()=getSharedPreferences("trinity",0).getString("layout","auto")?:"auto"

internal fun tvLayout(mode:String,type:Int,leanback:Boolean):Boolean=when(mode){
    "tv"->true
    "phone","tablet"->false
    else->type==Configuration.UI_MODE_TYPE_TELEVISION || leanback
}

internal val Context.isTv:Boolean get(){
    val type=resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK
    return tvLayout(trinityMode,type,packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
        || getSystemService(UiModeManager::class.java)?.currentModeType==Configuration.UI_MODE_TYPE_TELEVISION)
}

internal fun Activity.switchTrinity(mode:String){
    getSharedPreferences("trinity",0).edit().putString("layout",mode).apply()
    startActivity(Intent(this,NocturneActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
}

@Composable internal fun TrinityPanel(tv:Boolean){
    val c=LocalContext.current
    val settings=c.getSharedPreferences("trinity",0)
    val mode=c.trinityMode
    var expand by remember{mutableStateOf(false)}
    var transfer by remember{mutableStateOf(false)}
    val choices=linkedMapOf("auto" to "Авто","tv" to "ТВ")
    if(c.packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)||!tv){
        choices["phone"]="Телефон"
        choices["tablet"]="Планшет"
    }
    val screen=if(tv)"ТВ" else if(window16().tablet)"Планшет" else "Телефон"
    @Composable fun action(text:String,doIt:()->Unit){
        if(tv)Chip13(text,act=doIt) else OutlinedButton(onClick=doIt){Text(text)}
    }
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(7.dp)){
        Text("TRINITY   /   $screen",fontWeight=FontWeight.Bold,fontSize=18.sp)
        action("Режим экрана   ·   "+choices[mode].orEmpty()+"   ▾"){expand=!expand}
        if(expand){
            Text("Авто учитывает тип устройства и размер окна. При смене режима откроется главная.",fontSize=14.sp,color=Color.LightGray)
            for((id,title) in choices)action((if(mode==id)"✓   " else "")+title){
                expand=false
                if(id!=mode)(c as? Activity)?.switchTrinity(id)
            }
        }
        action("Перенос из VESPER TV   "+if(transfer)"−" else "+"){transfer=!transfer}
        if(transfer)Text("1. Оставь старый VESPER TV на телевизоре. Подключи оба устройства к одной домашней сети. Открой LINK на старом ТВ и отсканируй личный QR телефоном.\n\n2. На телефоне открой Настройки → CONNECT / LINK → Синхронизировать. Дождись подтверждения.\n\n3. Открой LINK уже в новом VESPER на ТВ, отсканируй новый личный QR и повтори синхронизацию. Проверь список и прогресс до удаления старого приложения.\n\nLINK объединяет «Хочу посмотреть» и недавний прогресс веб-фильмов. Настройки, ключи и локальные файлы остаются на старом устройстве.",color=Color.LightGray,fontSize=14.sp,lineHeight=20.sp)
        Text("DIRECTOR’S CUT",fontWeight=FontWeight.SemiBold,letterSpacing=2.sp,fontSize=14.sp)
        var smooth by remember{mutableStateOf(settings.getBoolean("smooth23",true))}
        var metrics by remember{mutableStateOf(false)}
        action("CONTINUUM   ·   "+if(smooth)"Адаптивно" else "Системный режим"){
            smooth=!smooth
            settings.edit().putBoolean("smooth23",smooth).apply()
            Continuum23.settings()
        }
        action("Диагностика плавности  "+if(metrics)"−" else "+"){metrics=!metrics}
        if(metrics){
            val stats by produceState("",c){
                while(true){
                    value=Continuum23.stats(c)+"\n"+Pulse.diagnostics23(c)
                    kotlinx.coroutines.delay(750)
                }
            }
            Text(stats,color=Color.White,fontSize=14.sp,lineHeight=20.sp)
            Text("FPS и время отрисовки — оценка по последнему движению интерфейса. Частоту экрана выбирает Android.",fontSize=13.sp,color=Color.LightGray)
        }
        action("REI Minimal   ·   "+if(Rei.enabled)"Вкл" else "Выкл"){
            Rei.enabled=!Rei.enabled;settings.edit().putBoolean("rei",Rei.enabled).apply()
        }
        if(Rei.enabled){
            action("Хроматическая аберрация   ·   "+Rei.chroma+"%"){
                Rei.chroma=when(Rei.chroma){0->8;8->16;else->0}
                settings.edit().putInt("chroma",Rei.chroma).apply()
            }
            action("Повторить заставку"){Rei.preview++}
            Text(if(LocalOptics.current.effects&&motionAllowed(c))"Бесшумное появление логотипа и обложек. Видеоряд остаётся без эффектов." else "Анимации приостановлены. Проверь режим графики и системные анимации.",color=Color.LightGray,fontSize=13.sp)
        }
        var after by remember{mutableStateOf(EclipsePrefs(c).bool("afterglow",true))}
        action("AFTERGLOW   ·   "+if(after)"Вкл" else "Выкл"){
            after=!after;EclipsePrefs(c).set("afterglow",after)
        }
        if(!tv)action("Тактильный отклик   ·   "+if(Rei.haptics)"Вкл" else "Выкл"){
            Rei.haptics=!Rei.haptics;settings.edit().putBoolean("haptics",Rei.haptics).apply()
        }
    }
}
