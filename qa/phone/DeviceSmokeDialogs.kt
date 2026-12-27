@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
package io.vesper.cinema
import androidx.compose.ui.unit.dp
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.*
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
import org.robolectric.shadows.ShadowDialog
import java.util.concurrent.TimeUnit

abstract class DialogTestBase{
    @Before fun init(){
        org.robolectric.shadows.ShadowChoreographer.setPaused(true)
        org.robolectric.shadows.ShadowChoreographer.setFrameDelay(java.time.Duration.ofMillis(16))
    }
    protected fun idle(){
        repeat(30){Shadows.shadowOf(Looper.getMainLooper()).idleFor(20,TimeUnit.MILLISECONDS)}
    }
    protected fun snap(v:View,name:String):Bitmap{
        val b=Bitmap.createBitmap(v.width,v.height,Bitmap.Config.ARGB_8888)
        v.draw(Canvas(b))
        java.io.FileOutputStream("build/device-"+name+".png").use{b.compress(Bitmap.CompressFormat.PNG,100,it)}
        return b
    }
    protected fun bright(b:Bitmap,left:Int,top:Int,right:Int,bottom:Int):Int{
        var n=0
        for(x in left until right)for(y in top until bottom){
            val c=b.getPixel(x,y)
            if(android.graphics.Color.red(c)>165&&android.graphics.Color.green(c)>165&&android.graphics.Color.blue(c)>165)n++
        }
        return n
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],qualifiers="w392dp-h849dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class DeviceSmokeDialogs:DialogTestBase(){
    @Test fun signatureAndGenreArt(){
        Robolectric.buildActivity(ComponentActivity::class.java).setup().use{ctrl->
            val context=ctrl.get()
            val icon=context.getDrawable(R.drawable.ic_vesper)!!
            val banner=context.getDrawable(R.drawable.tv_banner)!!
            Assert.assertEquals(icon.intrinsicWidth,icon.intrinsicHeight)
            Assert.assertEquals(16*banner.intrinsicHeight,9*banner.intrinsicWidth)
            context.setContent{
                MaterialTheme(colorScheme=darkColorScheme()){
                    Column(Modifier.fillMaxSize().background(Color.Black).padding(18.dp)){
                        Venus15(champagne19,Modifier.fillMaxWidth())
                        GenreRail18("Аниме"){}
                        Anime19(Modifier.fillMaxWidth().height(116.dp))
                        Spacer(Modifier.height(16.dp))
                        Passport19(emptyList(),Orbit19(genres=listOf("Драма" to 54,"Боевик" to 46)),emptyList()){}
                    }
                }
            }
            idle()
            val b=snap(context.window.decorView,"edition19")
            Assert.assertTrue(bright(b,20,40,b.width-20,140)>300)
        }
    }

    @Test fun lounge(){
        Robolectric.buildActivity(ComponentActivity::class.java).setup().use{ctrl->
            ctrl.get().setContent{
                MaterialTheme(colorScheme=darkColorScheme()){
                    Lounge15(listOf(CinemaEntry("f","Гринч",year="2018",genre="Мультфильм, Комедия",runtime="85 мин")),emptyList(),{},choose={})
                }
            }
            idle()
            val b=snap(ShadowDialog.getLatestDialog().window!!.decorView,"lounge18")
            Assert.assertTrue(bright(b,0,0,b.width,b.height)>1200)
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],qualifiers="w392dp-h849dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class DeviceSmokeDialogsQuality:DialogTestBase(){
    @Test @Config(qualifiers="w800dp-h360dp-land-mdpi")
    fun quality(){
        Robolectric.buildActivity(ComponentActivity::class.java).setup().use{ctrl->
            val v=ctrl.get().window.decorView
            ctrl.get().setContent{
                MaterialTheme(colorScheme=darkColorScheme()){
                    Box(Modifier.fillMaxSize().background(Color.Black)){
                        EclipseControls(CinemaState(945000L,8420000L,height=720,ready=true),"Пример","Тест",Color.White,true,{_,_,_->},{},{},{},{},0,{})
                    }
                }
            }
            idle()
            ctrl.windowFocusChanged(true)
            idle()
            snap(v,"controls18")
            fun compose(view:View):RootForTest?{
                if(view is RootForTest)return view
                if(view is ViewGroup)for(i in 0 until view.childCount)compose(view.getChildAt(i))?.let{return it}
                return null
            }
            fun open(n:SemanticsNode):Boolean{
                val text=n.config.getOrNull(SemanticsProperties.Text)
                if(text?.any{it.text.startsWith("Качество")}==true&&n.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke()==true)return true
                return n.children.any{open(it)}
            }
            Assert.assertTrue("Open quality",open(compose(v)!!.semanticsOwner.rootSemanticsNode))
            val root=compose(v)!!
            repeat(8){
                androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
                Thread.sleep(35)
                idle()
                root.measureAndLayoutForTest()
                v.draw(Canvas())
            }
            fun description(n:SemanticsNode):String{
                return n.config.getOrNull(SemanticsProperties.Text)?.joinToString().orEmpty()+n.children.joinToString{description(it)}
            }
            val visible=description(root.semanticsOwner.rootSemanticsNode)
            Assert.assertTrue("Visible controls: "+visible,visible.contains("Источник не передал"))
            val b=snap(v,"quality18")
            Assert.assertTrue("Quality description",bright(b,b.width-315,75,b.width-20,175)>280)
        }
    }
}
