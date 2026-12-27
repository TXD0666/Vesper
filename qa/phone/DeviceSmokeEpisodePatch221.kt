@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
package io.vesper.cinema

import android.content.Intent
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.*
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],qualifiers="w820dp-h390dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class DeviceSmokeEpisodePatch221:DialogTestBase(){
    private fun root(v:View):RootForTest?{
        if(v is RootForTest)return v
        if(v is ViewGroup)for(i in 0 until v.childCount)root(v.getChildAt(i))?.let{return it}
        return null
    }
    private fun click(n:SemanticsNode,label:String):Boolean{
        val text=n.config.getOrNull(SemanticsProperties.Text)
        if(text?.any{it.text==label}==true&&n.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke()==true)return true
        return n.children.any{click(it,label)}
    }
    @Test fun actions(){
        Robolectric.buildActivity(ComponentActivity::class.java).setup().use{ctrl->
            val calls=mutableListOf<String>()
            val v=ctrl.get().window.decorView
            ctrl.get().setContent{
                MaterialTheme(colorScheme=darkColorScheme()){
                    EpisodeConnection221(Part22(2,1),"Тест","Источник не подтвердил выбор серии","",
                        {calls.add("retry")},{calls.add("source")},{calls.add("site")},{calls.add("cancel")})
                }
            }
            idle()
            snap(v,"actions221")
            Assert.assertTrue(calls.isEmpty())
            listOf("Повторить","Другой источник","Плеер сайта","Назад").forEach{
                Assert.assertTrue(click(root(v)!!.semanticsOwner.rootSemanticsNode,it))
            }
            Assert.assertEquals(listOf("retry","source","site","cancel"),calls)
        }
    }
    @Test fun overlay(){
        Robolectric.buildActivity(ComponentActivity::class.java).setup().use{ctrl->
            var count=0
            val v=ctrl.get().window.decorView
            ctrl.get().setContent{
                MaterialTheme(colorScheme=darkColorScheme()){
                    EpisodeOverlay22(null,0,"intro",{},{},{count++})
                }
            }
            idle()
            Assert.assertTrue(click(root(v)!!.semanticsOwner.rootSemanticsNode,"Пропустить интро"))
            Assert.assertEquals(1,count)
        }
    }
    @Test fun creditsDoNotChooseNextEpisode(){
        Robolectric.buildActivity(ComponentActivity::class.java).setup().use{ctrl->
            var count=0
            var next=0
            val v=ctrl.get().window.decorView
            ctrl.get().setContent{
                MaterialTheme(colorScheme=darkColorScheme()){
                    EpisodeOverlay22(Part22(1,2),8,"credits",{},{next++},{count++},true)
                }
            }
            idle()
            Assert.assertTrue(click(root(v)!!.semanticsOwner.rootSemanticsNode,"Пропустить титры"))
            Assert.assertEquals(1,count)
            Assert.assertEquals(0,next)
            Assert.assertTrue(click(root(v)!!.semanticsOwner.rootSemanticsNode,"Смотреть через 8 с"))
            Assert.assertEquals(1,next)
        }
    }
    @Test fun endOfSeasonWithBackup(){
        val pages=arrayListOf(WebProvider.LORD,WebProvider.MEDIA,WebProvider.LA).map{it.base+"/1-orbit.html"}
        val f=Film(title="Орбита",year="2023",kind="Сериал",url=pages[0])
        val intent=Intent().putExtra("film",f.json().toString()).putExtra("title",f.title)
            .putStringArrayListExtra("pages",ArrayList(pages))
        Robolectric.buildActivity(WebTheaterActivity::class.java,intent).setup().use{ctrl->
            val c=ctrl.get()
            fun call(name:String,vararg args:Any):Any?{
                val m=c.javaClass.declaredMethods.single{it.name==name&&it.parameterCount==args.size}
                m.isAccessible=true
                return m.invoke(c,*args)
            }
            call("setGrid22",Grid22(Part22(1,10),mapOf(1 to (1..10).toList(),2 to listOf(1,2))))
            val state=CinemaState(pos=3157000,duration=3157300,playing=true,ready=true,width=864,height=486,
                menus=listOf(ControlList("Звук",listOf("Русский","English"),0),ControlList("Качество",listOf("720p","480p"),1)),rate=1.5f)
            call("setControls",state)
            call("end22",state)
            Assert.assertEquals(Part22(2,1),call("getTarget22"))
            idle()
            snap(c.window.decorView,"connecting221")
            call("failure","Ошибка первого плеера")
            Assert.assertEquals(pages.last(),call("getCurrent"))
            Assert.assertEquals(Part22(2,1),call("getTarget22"))
            fun field(key:String)=c.javaClass.getDeclaredField(key).apply{isAccessible=true}.get(c)
            Assert.assertEquals("Русский",field("chosenVoice22"))
            Assert.assertEquals("480p",field("chosenQuality22"))
            Assert.assertEquals(1.5f,field("chosenRate22"))
            Assert.assertEquals(false,field("original"))
            call("failure","Ошибка резерва")
            idle()
            Assert.assertEquals("Ошибка резерва",call("getProblem221"))
            Assert.assertEquals(false,field("original"))
            Assert.assertEquals(pages.last(),call("getCurrent"))
            Assert.assertEquals(Part22(2,1),call("getTarget22"))
        }
    }
}
