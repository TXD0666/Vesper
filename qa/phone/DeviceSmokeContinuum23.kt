package io.vesper.cinema
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],qualifiers="w392dp-h849dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class DeviceSmokeContinuum23:DialogTestBase(){
    private fun draw(name:String,tv:Boolean,loading:Boolean){
        val text="""## Движение
- При прокрутке VESPER запрашивает повышенную частоту экрана. В покое режим выбирает Android.
- Каталог заранее загружает соседние постеры в безлимитной сети.
## Плеер
- Добавлен пропуск титров, когда источник передаёт метку или кнопку.
- После обрыва связи плеер пробует продолжить просмотр с места остановки.
## Обновления
- Описание версии можно пролистать до конца. Во время загрузки видны скорость и оставшееся время.
## Для телевизора
- Читайте список изменений стрелками на пульте. Кнопки остаются на экране.
## Экономия энергии
- На устройствах с небольшим объёмом памяти уменьшены размеры кэша и буфера воспроизведения.
- Если включена экономия энергии, фоновые эффекты приостанавливаются.
## Диагностика
- В Director’s Cut можно посмотреть частоту экрана и оценку плавности интерфейса.
## Совместимость
- Один APK подходит для телефона, планшета и Android TV."""
        Assert.assertTrue(text.length>700)
        Robolectric.buildActivity(ComponentActivity::class.java).setup().use{ctrl->
            val a=ctrl.get()
            val v=a.window.decorView
            var accepted=0
            a.setContent{MaterialTheme(colorScheme=darkColorScheme()){
                Box(Modifier.fillMaxSize().background(Color.Black)){
                    UpdateBody23(Release("0.23.0",29,1L,text,"a".repeat(64),28504000,"VESPER 0.23.0 · CONTINUUM"),
                        "","",loading,if(loading)Transfer23(17102400,28504000,1920000) else null,tv,{},{},{accepted++})
                }
            }}
            idle()
            val b=snap(v,name)
            Assert.assertTrue(bright(b,0,0,b.width,b.height)>1200)
            if(tv){
                fun key(code:Int){
                    for(action in 0..1)a.dispatchKeyEvent(KeyEvent(action,code))
                    idle()
                }
                repeat(6){key(KeyEvent.KEYCODE_DPAD_DOWN)}
                val end=snap(v,name+"end")
                Assert.assertFalse(b.sameAs(end))
                Assert.assertEquals(0,accepted)
                key(KeyEvent.KEYCODE_DPAD_CENTER)
                Assert.assertEquals(1,accepted)
            }
        }
    }
    @Test fun phone()=draw("core23phone",false,false)
    @Test @Config(qualifiers="w900dp-h500dp-land-mdpi") fun television()=draw("core23tv",true,false)
    @Test @Config(qualifiers="w760dp-h340dp-land-mdpi") fun transfer()=draw("core23progress",false,true)
}
