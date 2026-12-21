package io.vesper.cinema
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.*
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],qualifiers="w392dp-h849dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class DeviceSmokeRei{
    @Test fun revealFullyResolvesAndDoesNotRepeat(){
        org.robolectric.shadows.ShadowChoreographer.setPaused(true)
        org.robolectric.shadows.ShadowChoreographer.setFrameDelay(java.time.Duration.ofMillis(16))
        Robolectric.buildActivity(ComponentActivity::class.java).setup().use{ctrl->
            val source=Bitmap.createBitmap(64,96,Bitmap.Config.ARGB_8888)
            source.eraseColor(android.graphics.Color.CYAN)
            val a=ctrl.get()
            val v=a.window.decorView
            a.setContent {
                Box(Modifier.fillMaxSize().background(Color.Black)){
                    Box(Modifier.fillMaxSize().reiPoster("test-poster",source).background(Color.Cyan))
                }
            }
            val main=Shadows.shadowOf(Looper.getMainLooper())
            fun advance(steps:Int){
                repeat(steps){main.idleFor(20,TimeUnit.MILLISECONDS)}
            }
            advance(3)
            val frame=Bitmap.createBitmap(v.width,v.height,Bitmap.Config.ARGB_8888)
            fun sample():Int{
                v.draw(Canvas(frame))
                return frame.getPixel(v.width*9/10,v.height/2)
            }
            Assert.assertNotEquals(android.graphics.Color.CYAN,sample())
            advance(60)
            Assert.assertEquals(android.graphics.Color.CYAN,sample())
            Assert.assertFalse(Rei.claim("test-poster"))
            Assert.assertFalse(source.isRecycled)
            source.recycle();frame.recycle()
        }
    }
}
