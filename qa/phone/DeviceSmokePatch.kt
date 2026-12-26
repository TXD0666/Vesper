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

import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],qualifiers="w810dp-h960dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class DeviceSmokePatch:DialogTestBase(){
    @Test fun allType(){
        Robolectric.buildActivity(ComponentActivity::class.java).setup().use{ctrl->
            val context=ctrl.get()
            context.setContent{
                MaterialTheme(colorScheme=darkColorScheme()){
                    Column(Modifier.fillMaxSize().background(Color.Black).padding(10.dp)){
                        signs191.values.chunked(3).forEach{items->
                            Row(Modifier.height(94.dp)){
                                items.forEach{item->
                                    Box(Modifier.width(258.dp).height(94.dp),contentAlignment=Alignment.Center){
                                        Icon(painterResource(item),null,Modifier.size(212.dp,90.dp),tint=Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            idle()
            val b=snap(context.window.decorView,"genres191")
            signs191.keys.forEachIndexed{i,name->
                val x=10+i%3*258;val y=10+i/3*94
                Assert.assertTrue(name,bright(b,x,y,x+258,y+94)>100)
            }
        }
    }
    @Test @Config(qualifiers="w800dp-h360dp-land-mdpi")
    fun prepare(){
        Robolectric.buildActivity(ComponentActivity::class.java).setup().use{ctrl->
            ctrl.get().setContent{
                MaterialTheme(colorScheme=darkColorScheme()){
                    CinemaLoading("Спасти рядового Райана",Color.White,{},{},step="Источник   ·   Соединение 1 из 3")
                }
            }
            idle()
            snap(ctrl.get().window.decorView,"start191")
        }
    }
    @Test @Config(qualifiers="w392dp-h849dp-port-mdpi")
    fun taste(){
        Robolectric.buildActivity(ComponentActivity::class.java).setup().use{ctrl->
            val store=EclipsePrefs(ctrl.get())
            ctrl.get().setContent{
                MaterialTheme(colorScheme=darkColorScheme()){
                    Column(Modifier.fillMaxSize().background(Color.Black).padding(16.dp)){
                        GenreRail18("Вестерн"){}
                        TastePanel191(store,false)
                    }
                }
            }
            idle()
            val b=snap(ctrl.get().window.decorView,"taste191")
            Assert.assertTrue("Visible switch labels",bright(b,18,202,296,344)>550)
        }
    }
}
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],qualifiers="w392dp-h849dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class DeviceSmokePatchQuality:DialogTestBase(){
    @Test @Config(qualifiers="w800dp-h360dp-land-mdpi")
    fun quality(){
        Robolectric.buildActivity(ComponentActivity::class.java).setup().use{ctrl->
            var hit=-1
            val v=ctrl.get().window.decorView
            ctrl.get().setContent{
                MaterialTheme(colorScheme=darkColorScheme()){
                    Box(Modifier.fillMaxSize().background(Color.Black)){
                        EclipseControls(CinemaState(945000L,8420000L,height=720,width=1280,ready=true,menus=listOf(ControlList("Качество",listOf("Авто","480p","720p","1080p"),2),ControlList("Звук",listOf("Русский","English"),0))),"Пример","Тест",Color.White,true,{event,value,_->if(event=="track")hit=value.toInt()},{},{},{},{},0,{})
                    }
                }
            }
            idle()
            ctrl.windowFocusChanged(true)
            idle()
            val player=snap(v,"player191")
            var tinted=0
            for(x in 0 until player.width step 2)for(y in 0 until player.height step 2){
                val pixel=player.getPixel(x,y)
                if(kotlin.math.abs(android.graphics.Color.blue(pixel)-android.graphics.Color.red(pixel))>12)tinted++
            }
            Assert.assertTrue("Unexpected player accent pixels: "+tinted,tinted<80)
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
            Assert.assertTrue("Visible controls: "+visible,visible.contains("1080p")&&visible.contains("720p")&&visible.contains("480p"))
            val b=snap(v,"quality191")
            fun select(n:SemanticsNode):Boolean{
                val text=n.config.getOrNull(SemanticsProperties.Text)
                if(text?.any{it.text=="1080p"}==true&&n.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke()==true)return true
                return n.children.any{select(it)}
            }
            Assert.assertTrue(select(root.semanticsOwner.rootSemanticsNode))
            Assert.assertEquals(3,hit)
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],qualifiers="w392dp-h849dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class DeviceSmokeNexus201:DialogTestBase(){
    @Test fun panel(){
        Robolectric.buildActivity(ComponentActivity::class.java).setup().use{ctrl->
            val statuses=WebProvider.entries.associateWith{p->
                val hit=WebHit(p,"Пример","2014",false,p.base+"/123-example.html")
                if(p.eclipse)CheckResult(p,"Найден веб-плеер",WebOption(hit,emptyList(),1),850)
                else CheckResult(p,"Нет точного совпадения",elapsed=1200)
            }
            ctrl.get().setContent{
                MaterialTheme(colorScheme=darkColorScheme(primary=Color(0xFFFFB46A),onPrimary=Color.Black)){
                    NexusPanel("Пример · 2014",NexusPrefs(),statuses,false,{},{},{},{},emptyList(),{})
                }
            }
            idle()
            val b=snap(ShadowDialog.getLatestDialog().window!!.decorView,"nexus201")
            Assert.assertTrue(bright(b,0,20,b.width,b.height)>600)
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],qualifiers="w1024dp-h576dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class DeviceSmokeDeck21:DialogTestBase(){
    private fun draw(tv:Boolean,label:String){
        Robolectric.buildActivity(ComponentActivity::class.java).setup().use{ctrl->
            val context=ctrl.get()
            val keys=DeckKeys21()
            if(tv)for(key in listOf(20,22,22,22))keys.key(key,false){}
            context.setContent{
                MaterialTheme(colorScheme=darkColorScheme()){
                    Box(Modifier.fillMaxSize().background(Color(0xff183c45))){
                        EclipseControls(CinemaState(2184000L,6480000L,playing=true,height=800,width=1920,ready=true,
                            menus=listOf(ControlList("Качество",listOf("480p","720p","1080p"),2),
                                ControlList("Звук",listOf("Русский","English"),0),ControlList("Субтитры",listOf("Выкл","Русские"),0))),
                            "После заката","Тест",Color.White,true,{_,_,_->},{},{},{},{},0,{},deckKeys=keys,tvOverride=tv)
                    }
                }
            }
            idle()
            ctrl.windowFocusChanged(true)
            idle()
            val frame=snap(context.window.decorView,label)
            Assert.assertTrue(frame.width>frame.height)
            if(tv)Assert.assertEquals(3,keys.selected)
        }
    }
    @Test fun remoteBar()=draw(true,"deck21tv")
    @Test @Config(qualifiers="w1024dp-h720dp-land-mdpi") fun tablet()=draw(false,"deck21tablet")
    @Test @Config(qualifiers="w568dp-h320dp-land-mdpi") fun compact()=draw(false,"deck21phone")
}
