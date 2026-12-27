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

abstract class EpisodeDialogTest22:DialogTestBase(){
    protected fun screen(showList:Boolean,tv:Boolean,tag:String){
        Robolectric.buildActivity(ComponentActivity::class.java).setup().use{ctrl->
            val c=ctrl.get()
            var requested=false
            var selected:Part22?=null
            val m=CinemaEntry("qa22","Тихая орбита","Quiet Orbit","2025","Сериал")
            Memory22.save(c,m,listOf(Mark22(Part22(1,1),2500000,2500000,5,true),Mark22(Part22(1,2),1141000,2500000,6,false)))
            val rows=listOf("Сигнал","Точка сближения","Обратный отсчёт","Долгая ночь").mapIndexed{i,t->Chapter22(Part22(1,i+1),t,42)}
            val k=DeckKeys21().apply{series=true}
            if(tv)for(key in listOf(20,22))k.key(key,false){}
            c.setContent{
                MaterialTheme(colorScheme=darkColorScheme()){
                    Box(Modifier.fillMaxSize().background(Color(0xff183c45))){
                        EclipseControls(CinemaState(1141000,2500000,true,menus=listOf(ControlList("Звук",listOf("Русский","English"),0),
                            ControlList("Субтитры",listOf("Выкл","Русские"),0),ControlList("Качество",listOf("480p","720p","1080p"),1)),
                            height=530,width=1272,ready=true),"Тихая орбита · С1 Э2","Тест",Color.White,true,{cmd,_,_->requested=cmd=="series22"},{},{},{},{},0,{},
                            waitingQuality="1080p",deckKeys=k,tvOverride=tv,serial22=true)
                        if(showList)EpisodeSheet22(m,rows,Grid22(Part22(1,2),mapOf(1 to (1..4).toList(),2 to listOf(1,2),3 to listOf(1))),
                            Part22(1,2),{},{selected=it},false,{},{})
                    }
                }
            }
            idle()
            ctrl.windowFocusChanged(true)
            idle()
            val view=if(showList)ShadowDialog.getLatestDialog().window!!.decorView else c.window.decorView
            val b=snap(view,tag)
            Assert.assertTrue(bright(b,0,0,b.width,b.height)>220)
            if(tv)Assert.assertEquals(1,k.selected)
            fun root(v:View):RootForTest?{
                if(v is RootForTest)return v
                if(v is ViewGroup)for(i in 0 until v.childCount)root(v.getChildAt(i))?.let{return it}
                return null
            }
            fun click(n:SemanticsNode,label:String):Boolean{
                val text=n.config.getOrNull(SemanticsProperties.Text)
                if(text?.any{it.text==label}==true&&n.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke()==true)return true
                return n.children.any{click(it,label)}
            }
            val ui=root(view)!!
            if(!showList){
                Assert.assertTrue(click(ui.semanticsOwner.rootSemanticsNode,"Серии"))
                Assert.assertTrue(requested)
            }else if(tag=="panel22"){
                // Robolectric focuses the activity, so deliver focus to the dialog as well.
                view.dispatchWindowFocusChanged(true)
                idle()
                Assert.assertTrue(click(ui.semanticsOwner.rootSemanticsNode,"Сезон 2"))
                val parent=root(c.window.decorView)!!
                fun hasEpisode(n:SemanticsNode):Boolean =
                    n.config.getOrNull(SemanticsProperties.Text)?.any{it.text=="Серия 1"}==true||
                        n.children.any{hasEpisode(it)}
                for(i in 0 until 40){
                    androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
                    Thread.sleep(35)
                    idle()
                    parent.measureAndLayoutForTest()
                    c.window.decorView.draw(Canvas())
                    ui.measureAndLayoutForTest()
                    view.draw(Canvas())
                    if(hasEpisode(ui.semanticsOwner.rootSemanticsNode))break
                }
                snap(view,"changed22")
                Assert.assertTrue("Select S02E01",click(ui.semanticsOwner.rootSemanticsNode,"Серия 1"))
                Assert.assertEquals(Part22(2,1),selected)
            }
        }
    }
}

// A separate Robolectric sandbox keeps Compose's dialog frame clock independent of other displays.
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],qualifiers="w820dp-h390dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class DeviceSmokeEpisodePanel22:EpisodeDialogTest22(){
    @Test fun panel()=screen(true,false,"panel22")
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],qualifiers="w820dp-h390dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class DeviceSmokeEpisode22:EpisodeDialogTest22(){
    @Test fun pending()=screen(false,false,"pending22")
    @Test @Config(qualifiers="w1024dp-h576dp-land-mdpi") fun tvDeck()=screen(false,true,"tv22")
    @Test @Config(qualifiers="w568dp-h320dp-land-mdpi") fun small()=screen(true,false,"small22")
    @Test fun syncProgress(){
        Robolectric.buildActivity(ComponentActivity::class.java).setup().use{ctrl->
            val c=ctrl.get()
            val page=WebProvider.LORD.base+"/43-show.html"
            val f=Film(title="Пример",year="2023",kind="Сериал",url=page,webEpisode=1,webSeason=2)
            val e=f.entry()
            Memory22.save(c,e,listOf(Mark22(Part22(2,2),55123,1900000,100,false)))
            val payload=Memory22.sync(c,f,org.json.JSONObject(),45)
            Memory22.clear(c)
            Memory22.receive(c,e,payload,page,true)
            Assert.assertEquals(55123L,f.pick22(c,Part22(2,2)).position)
            Assert.assertEquals(0L,f.pick22(c,Part22(2,3)).position)
            Memory22.remove(c,e)
            Assert.assertTrue(Memory22.read(c,e).isEmpty())
        }
    }
}
