package io.vesper.cinema

import android.annotation.SuppressLint
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.*
import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.*
import android.widget.*

/**
 * Isolated top-level web player. Keep the provider's page and controls intact.
 * Accept only validated public item pages; never import a site's cookies,
 * copy a third-party player's tokens or expose a native JavaScript interface.
 */
class WebTheaterActivity:ComponentActivity(){
 override fun onUserInteraction(){super.onUserInteraction();Continuum23.pulse(this)}
    private var browser:WebView?=null
    private var floating:View?=null
    private var callback:WebChromeClient.CustomViewCallback?=null
    private lateinit var root:FrameLayout
    private lateinit var status:TextView
    private lateinit var progress:ProgressBar
    private lateinit var name:TextView
    private lateinit var next:TextView
    private var pages by mutableStateOf(listOf<String>())
    private var index by mutableIntStateOf(0)
    private val attempted=mutableSetOf<String>()
    private var openedAt=0L
    private var reserveCheck=0L
    private fun collectReserves(){
        val movie=film?:return
        val opts=NexusPrefs.read(this)
        val results=WebCatalog.lateOptions(movie.entry(),opts)
        val ranked=Routes20.web(this,results,opts.preferred)
        val merged=appendPages201(pages,ranked,opts.enabled)
        if(merged.size==pages.size)return
        pages=merged
        next.text="Источник "+(index+1)+"/"+pages.size+" ›"
    }
    private fun pickSite21(){
        collectReserves()
        if(pages.size<2){manualNext();return}
        val snapshot=pages.toList()
        val net=Routes20.network(this)
        val items=snapshot.map{page->
            val source=WebProvider.entries.first{it.pageAllowed(page)}
            source.label+when(Routes20.played(net,page)){
                true->"   ·   уже запускался"
                false->"   ·   сбой"
                null->if(source.eclipse)"   ·   ECLIPSE" else "   ·   плеер сайта"
            }
        }
        android.app.AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Источник").setSingleChoiceItems(items.toTypedArray(),index){d,n->
                d.dismiss()
                val choice=pages.indexOf(snapshot[n])
                if(choice>=0&&(choice!=index||failed)){attempted.clear();load(choice)}
            }.show()
    }
    private fun manualNext(){
        attempted.clear()
        collectReserves()
        load((index+1)%pages.size)
    }
    private fun canFallback():Boolean{
        collectReserves()
        return NexusPrefs.read(this).fallback&&pages.any{it!=current&&it !in attempted}
    }
    private val current get()=pages[index]
    private val site get()=WebProvider.entries.first{it.pageAllowed(current)}
    private val store by lazy{Library(this)}
    private val journal by lazy{Journal(this)}
    private val probe by lazy{
        val episode=assets.open("episode22.js").bufferedReader().use{it.readText()}
        assets.open("theater.js").bufferedReader().use{it.readText()}.replace("/*episode22*/",episode+"(doc,prefs,state);")
    }
    private val requestedVoice by lazy{NexusPrefs.read(this).voice.takeIf{it in voiceLabels&&it!="Авто"}.orEmpty()}
    private var film:Film?=null
    private var session:Session?=null
    private val isSerial22 get()=film?.kind=="Сериал"
    private val prefs22 by lazy{getSharedPreferences("player_options",0)}
    private var grid22 by mutableStateOf<Grid22?>(null)
    private var sheet22 by mutableStateOf(false)
    private var sleeper22 by mutableStateOf(false)
    private var cancelled22:Part22?=null
    private var next22 by mutableStateOf<Part22?>(null)
    private var seconds22 by mutableIntStateOf(0)
    private var parts22=listOf<Chapter22>()
    private var target22 by mutableStateOf<Part22?>(null)
    private var serialToken22=0
    private var since22=0L
    private var skip22=""
    private var proof221 by mutableStateOf<EpisodeProof221?>(null)
    private var problem221 by mutableStateOf("")
    private var skipKind221 by mutableStateOf("")
    private var skipLabel221=""
    private var autoUsed221=false
    private var intro221 by mutableStateOf<IntroCheck221?>(null)
    private var observed221:Part22?=null
    private val switching221 get()=target22!=null||proof221!=null
    private val cadence23=Cadence23()
    private val managed221 get()=isSerial22&&!original
    private var recoveryWindow23=0L
    private val route23 by lazy{Recovery23(this){
        recoveryWindow23=now221+30000
        Routes20.resetNetwork()
        if(controls?.error==2)recover23()
    }}
    private fun recover23():Boolean{
        val state=latest?:return false
        if(recoveryWindow23<now221||paused||failed||original||switching221||state.ended||
            !resumeEligible(state.position,state.duration)||session==null)return false
        recoveryWindow23=0
        persist()
        toast22("Сеть изменилась · восстанавливаем просмотр")
        load(index)
        return true
    }
    private val now221 get()=android.os.SystemClock.elapsedRealtime()
    private var chosenVoice22=""
    private var chosenQuality22=""
    private var chosenRate22=1f
    private var waitPlay22=false
    private fun toast22(msg:String)=Toast.makeText(this,msg,Toast.LENGTH_SHORT).show()
    private fun cancel22(){
        cancelled22=grid22?.now
        next22=null
    }
    private val deadline221=Runnable{
        if(managed221&&!failed&&!paused&&switching221)failure("Не удалось запустить серию")
    }
    private fun schedule221(limit:Long){
        root.removeCallbacks(deadline221)
        root.postDelayed(deadline221,limit)
    }
    private fun resetIntro221(){
        skipKind221="";skipLabel221="";skip22="";intro221=null;autoUsed221=false
    }
    private fun requestSkip221(){
        if(intro221!=null||skip22.isNotBlank()||skipLabel221.isBlank()||switching221||failed||original||pip)return
        if(!isSerial22&&skipKind221!="credits")return
        skip22=skipLabel221
        if(skipKind221=="intro")autoUsed221=true
    }
    private fun introState221(result:org.json.JSONObject){
        skipLabel221=result.optString("skip22").take(50)
        skipKind221=result.optString("skipKind221").takeIf{
            skipTitle222(it).isNotBlank()&&(isSerial22||it=="credits")
        }.orEmpty()
        if(result.optBoolean("skipSent221")){
            intro221=IntroCheck221(result.optLong("skipFrom221"),now221,controls?.rate?:1f)
        }
        intro221?.let{
            when(it.read(result.optLong("position"),now221)){
                JumpStatus221.WAIT->return
                JumpStatus221.MOVED->{intro221=null;clock.reset();return}
                JumpStatus221.UNCHANGED->{intro221=null;toast22("Источник не подтвердил перемотку");return}
            }
        }
        if(managed221&&!sheet22&&!pip&&autoIntro221(prefs22.getBoolean("skipIntro221",false),skipKind221,
                result.optBoolean("playing")&&!result.optBoolean("restored"),autoUsed221))requestSkip221()
    }
    private fun rememberTracks221(){
        val screen=controls?:return
        chosenRate22=screen.rate
        screen.menus.firstOrNull{it.label=="Звук"}?.let{it.titles.getOrNull(it.current)}?.let{chosenVoice22=it}
        screen.menus.firstOrNull{it.label=="Качество"}?.let{it.titles.getOrNull(screen.confirmed192(it))}?.let{chosenQuality22=it}
    }
    private fun choose22(part:Part22){
        if(!managed221||!part.valid||switching221||failed)return
        sheet22=false
        next22=null
        if(grid22?.now==part){
            if(controls?.ended==true)send("seek",0)
            send("play")
            return
        }
        persist()
        val f=film?:return
        session=null;latest=null;clock=WebProgress()
        rememberTracks221()
        attempted.clear()
        resetIntro221()
        deck21.close()
        manual18=false;retried18=false;stalled18=0
        stage191="Выбираем серию…"
        schedule221(13500L)
        val warm=readyMark23?.takeIf{it.part==part&&readyRevision23==Link.revision}
        film=if(warm==null)f.pick22(this,part) else f.copy(webSeason=part.season,webEpisode=part.number,position=warm.resume,duration=warm.duration)
        readyMark23=null;readyPart23=null
        target22=part;serialToken22++
        since22=android.os.SystemClock.elapsedRealtime()
        pending191=null;pendingVoice20=null
        watch191.reset()
        restored=false;cancelled22=null
        send("pause")
    }
    private fun step22(forward:Boolean){
        val part=grid22?.step(forward,parts22)
        if(part!=null)choose22(part) else toast22(if(forward)"Следующая серия недоступна" else "Предыдущая серия недоступна")
    }
    private fun update22(result:org.json.JSONObject):Boolean{
        val fresh=Grid22.from(result)
        observed221=fresh?.now
        if(fresh!=null){
            if(fresh.now!=null&&grid22?.now!=fresh.now)resetIntro221()
            grid22=fresh
        }
        val target=target22
        if(target!=null){
            val elapsed=android.os.SystemClock.elapsedRealtime()-since22
            if(result.optBoolean("matched22")&&fresh?.now==target){
                proof221=EpisodeProof221(target)
                target22=null
                root.removeCallbacks(giveUp)
                restored=false;startSent=false;waitPlay22=true
                qualityRestored=false;voiceAttempted=true
                seasonAttempted=true;episodeAttempted=true
                controls=null
                stage191="Проверяем воспроизведение…"
                startupTime=android.os.SystemClock.elapsedRealtime()
                watch191.reset()
            }else if(elapsed>=4000&&result.optBoolean("missing22")||
                elapsed>=8500&&fresh==null&&result.optLong("duration")>0){
                failure("Источник не подтвердил выбор серии")
                return false
            }else return false
        }
        if(!switching221)introState221(result)
        return true
    }
    private var readyPart23:Part22?=null
    private var readyMark23:Mark22?=null
    private var readyRevision23=-1
    private fun prepare23(){
        val f=film?:return
        val part=grid22?.step(true,parts22)?:return
        if(readyPart23==part)return
        readyPart23=part;readyMark23=null
        val revision=Link.revision
        lifecycleScope.launch{
            val mark=withContext(Dispatchers.IO){Memory22.read(this@WebTheaterActivity,f.entry()).firstOrNull{it.part==part}}
            if(readyPart23==part&&revision==Link.revision){readyMark23=mark;readyRevision23=revision}
        }
        collectReserves()
    }
    private fun end22(s:CinemaState){
        if(!managed221||switching221||sheet22||pip||paused||s.seeking||s.error!=0){next22=null;return}
        val part=grid22?.now?:run{next22=null;return}
        val left=s.duration-s.pos
        if(left in 1000L..45000L&&s.playing&&!sleeper22&&prefs22.getBoolean("auto22",true))prepare23()
        if(left>12000){next22=null;cancelled22=null;return}
        val action=endAction22(s,sleeper22,part!=cancelled22&&prefs22.getBoolean("auto22",true))
        if(action==End22.WAIT){next22=null;return}
        if(action==End22.PAUSE){
            sleeper22=false
            cancel22()
            send("pause")
            toast22("Пауза после серии")
            return
        }
        val follow=grid22?.step(true,parts22)?:run{next22=null;return}
        next22=follow
        seconds22=((left+999)/1000).toInt().coerceIn(1,10)
        if(action==End22.ADVANCE){
            cancelled22=part
            choose22(follow)
        }
    }
    private var clock=WebProgress()
    private var latest:PlaybackSample?=null
    private var paused=true
    private var failed=false
    private var lastSave=0L
    private var ticks=0
    private var voiceAttempted=false
    private var seasonAttempted=false
    private var episodeAttempted=false
    private var restored=false
    private var centered=false
    private var generation=0
    private fun capture(sample:PlaybackSample){
        val f=film?:return
        val now=android.os.SystemClock.elapsedRealtime()
        val previous=latest
        if(previous!=null&&(previous.season!=sample.season||previous.episode!=sample.episode)){
            persist()
            session=null;latest=null;clock=WebProgress()
        }
        val moving=clock.advance(sample,now)
        if(session==null&&!moving)return
        if(moving&&session==null){
            Playback15.event(site,true)
            Routes20.observed(Routes20.network(this),current,true)
            Routes20.event(Routes20.network(this),site.domain,true)
            session=journal.begin(f,intent.getStringExtra("mood").orEmpty())
            lastSave=0
        }
        if(!sample.playing&&sample.position==0L&&!sample.ended)return
        latest=sample
        if(isTv)Now15.update(f,sample.position,sample.duration,sample.playing)
        if(lastSave==0L||now-lastSave>=10000||sample.ended||previous?.playing!=sample.playing)persist()
    }
    private fun persist(){
        val s=session?:return
        val frame=latest?:return
        val f=film?:return
        lastSave=android.os.SystemClock.elapsedRealtime()
        val done=frame.ended||!resumeEligible(frame.position,frame.duration)&&frame.position>0
        val updated=f.copy(url=current,alternatives=pages.filter{it!=current},position=if(done)0 else frame.position,
            duration=frame.duration,lastPlayed=System.currentTimeMillis(),webSeason=frame.season,webEpisode=frame.episode,
            note="Веб-плеер · "+site.label+frame.episodeLabel)
        if(f.kind=="Сериал"&&frame.season>0&&frame.episode>0){
            val part=Part22(frame.season,frame.episode)
            Memory22.save(this,f.entry(),listOf(Mark22(part,frame.position,frame.duration,updated.lastPlayed,done)))
        }
        film=updated
        store.upsert(updated)
        journal.save(s.copy(watched=clock.watched,position=frame.position,duration=frame.duration,finished=done))
    }
    private lateinit var topRow:LinearLayout
    private lateinit var cinema:androidx.compose.ui.platform.ComposeView
    private var controls by mutableStateOf<CinemaState?>(null)
    private var interval by mutableIntStateOf(0)
    private val rest by lazy{Intermission(this)}
    private var original=false
    private var missed=0
    private var startSent=false
    private var startupTime=0L
    private var pip=false
    private val runScript by lazy{assets.open("eclipse.js").bufferedReader().use{it.readText()}}
    private var loadingVideo21=false
    private var readable21=false
    private var unavailable21=0
    private var bootLevel21=0
    private val giveUp=Runnable{
        if(!paused&&controls==null&&!original&&!failed){
            if(managed221||(!opened||readable21)&&canFallback())failure("Не дождались видео")
            else {restorePage();tryFrame191=true}
        }
    }
    private var tryFrame191=false
    private fun restorePage(){
        reopening=null;pending191=null
        sheet22=false;next22=null;target22=null
        root.removeCallbacks(deadline221)
        proof221=null;problem221="";resetIntro221()
        if(failed&&managed221&&browser!=null){
            failed=false
            root.removeCallbacks(poll)
            root.postDelayed(poll,500)
        }
        tryFrame191=false
        Continuum23.video(this,0f)
        original=true
        root.removeCallbacks(giveUp)
        if(browser!=null&&!failed)send("close",0,0)
        topRow.visibility=View.VISIBLE
        cinema.visibility=View.GONE
        controls=null
        window.decorView.systemUiVisibility=View.SYSTEM_UI_FLAG_VISIBLE
        centered=false
    }
    private fun immersive(){
        window.decorView.systemUiVisibility=View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
    }
    private fun pip(){
        if(android.os.Build.VERSION.SDK_INT>=26&&runCatching{
            enterPictureInPictureMode(android.app.PictureInPictureParams.Builder().setAspectRatio(android.util.Rational(16,9)).build())
        }.getOrDefault(false))return
        Toast.makeText(this,"Режим недоступен",Toast.LENGTH_SHORT).show()
    }
    override fun onPictureInPictureModeChanged(active:Boolean,config:android.content.res.Configuration){
        super.onPictureInPictureModeChanged(active,config);pip=active
        if(::cinema.isInitialized&&!original){
            // Preserve the Compose timer and lock state while hiding controls in PiP.
            cinema.visibility=if(active)View.INVISIBLE else View.VISIBLE
            if(!active&&controls!=null)immersive()
        }
    }
    private var qualityRestored=false
    private var stalled18=0L
    private var retried18=false
    private var manual18=false
    private fun qualityKey18()="web."+site.key+if(isTv)".tv" else if(getSystemService(android.net.ConnectivityManager::class.java).isActiveNetworkMetered)".metered" else ".wifi"
    private fun autoTrack18(n:Int,group:Int){
        restoring18=true
        try{send("track",n,group)}finally{restoring18=false}
    }
    private var restoring18=false
    private val watch191=PlaybackWatch191()
    private var pending191 by mutableStateOf<Quality191?>(null)
    private var reopening:Reopen201?=null
    private var pendingVoice20:String?=null
    private var stage191 by mutableStateOf("")
    private fun captions191(){
        val prefs=getSharedPreferences("player_options",0)
        send("caption",prefs.getInt("webSubSize",100),prefs.getInt("webSubColor",0))
    }
    private fun send(action:String,value:Number=0,group:Int=0){
        val view=browser?:return
        if(action=="series22"){sheet22=true;next22=null;return}
        val args=org.json.JSONObject().put("serial22",isSerial22&&grid22?.now!=null).put("action",action).put("value",value).put("group",group)
        if(action=="track"){
            val groupData=controls?.menus?.getOrNull(group)?:return
            val label=groupData.titles.getOrNull(value.toInt())?:return
            args.put("label",groupData.label).put("expected",label)
            watch191.reset()
            if(groupData.label=="Звук"&&!restoring18){
                pendingVoice20=label.takeIf{it.length in 1..42}
            }
            if(groupData.label=="Качество"&&!restoring18){
                reopening=null
                manual18=true
                qualityRestored=true
                pending191=Quality191(label,android.os.SystemClock.elapsedRealtime())
            }
        }
        view.evaluateJavascript(runScript+"("+args+")",null)
    }
    private fun syncCinema(){
        val view=browser?:return
        if(original||paused||failed)return
        val epoch=generation
        val serialOrder=serialToken22
        view.evaluateJavascript(runScript+"({action:'read',serial22:"+(isSerial22&&grid22?.now!=null)+"})"){data->
            if(serialOrder!=serialToken22||target22!=null)return@evaluateJavascript
            if(view!==browser||generation!=epoch||original||paused||failed)return@evaluateJavascript
            val obj=data?.takeIf{it.length<30000&&it.startsWith("{")}?.let{runCatching{org.json.JSONObject(it)}.getOrNull()}
            if(obj!=null&&isSerial22&&grid22?.now!=null)obj.put("grid22",true).put("episode",grid22?.now?.number)
            val frame=obj?.let(CinemaState::from)
            if(frame==null||!obj.optBoolean("fitted")){
                if(++missed>=30&&controls!=null){
                    if(managed221||canFallback())failure("Плеер перестал отвечать") else restorePage()
                }
                return@evaluateJavascript
            }
            missed=0
            if(controls==null){
                root.removeCallbacks(giveUp)
                topRow.visibility=View.GONE;cinema.visibility=View.VISIBLE
                captions191()
                startupTime=android.os.SystemClock.elapsedRealtime()
                immersive()
            }
            if(controls?.menus?.none{it.label=="Звук"}!=false&&(requestedVoice.isEmpty()||reopening!=null||chosenVoice22.isNotBlank())){
                val voiceIndex=frame.menus.indexOfFirst{it.label=="Звук"}
                val track=frame.menus.getOrNull(voiceIndex)
                val saved=reopening?.voice?:chosenVoice22.takeIf{track!=null&&it in track.titles&&it.isNotBlank()}
                    ?:prefs22.getString("voice20."+site.key,"").orEmpty()
                if(track!=null&&saved.isNotBlank()&&saved in track.titles&&track.titles.getOrNull(track.current)!=saved){
                    controls=frame
                    autoTrack18(track.titles.indexOf(saved),voiceIndex)
                    if(reopening!=null)return@evaluateJavascript
                }
            }
            Continuum23.video(this,cadence23.sample(frame))
            val first22=controls==null
            controls=frame
            if(isSerial22){
                if(first22||ticks%10==0)Memory22.capabilities(this,current,frame,grid22)
                val proof=proof221
                if(proof!=null&&proof.accept(observed221,frame)){
                    proof221=null
                    root.removeCallbacks(deadline221)
                    attempted.clear()
                    clock.reset()
                }
                if(waitPlay22&&proof221==null&&frame.playing&&frame.ready){
                    waitPlay22=false
                    if(chosenRate22!=1f)send("rate",chosenRate22)
                }
                end22(frame)
                if(target22!=null)return@evaluateJavascript
            }
            val now=android.os.SystemClock.elapsedRealtime()
            val audio=frame.menus.firstOrNull{it.label=="Звук"}
            if(frame.ready&&!frame.seeking&&audio!=null&&pendingVoice20!=null&&audio.titles.getOrNull(audio.current)==pendingVoice20){
                getSharedPreferences("player_options",0).edit().putString("voice20."+site.key,pendingVoice20).apply()
                pendingVoice20=null
            }
            val resume=reopening
            if(resume!=null&&kotlin.math.abs(frame.duration-resume.duration)>12000){
                reopening=null
                if(managed221){failure("Длительность серии отличается");return@evaluateJavascript}
                restorePage()
                message("У другой версии отличается длительность · проверь позицию")
                return@evaluateJavascript
            }
            if(resume!=null&&frame.ready&&frame.playing&&frame.pos>0&&!frame.seeking){
                if(!restored){
                    if(resume.pos>350)send("seek",resume.pos)
                    if(resume.paused)send("pause")
                    if(resume.rate!=1f)send("rate",resume.rate)
                    restored=true
                    clock.reset()
                    return@evaluateJavascript
                }
                if(resume.rate!=1f&&frame.rate!=resume.rate)send("rate",resume.rate)
                if(pending191==null)reopening=null
            }
            pending191?.let{change->
                if(change.received(frame)&&now-change.requested>=750&&(resume==null||restored)){
                    getSharedPreferences("player_options",0).edit().putString(qualityKey18(),change.wanted).apply()
                    if(isSerial22)prefs22.edit().putString("episodeQuality22."+site.key,change.wanted).apply()
                    pending191=null
                    if(restored)reopening=null
                }else if(resume==null&&site.eclipse&&!pip&&!Mirror.live&&film!=null&&pendingVoice20==null){
                    val retry=change.reselect21(frame,now,film?.kind=="Сериал"||frame.menus.any{it.label=="Серия"||it.label=="Сезон"})
                    if(retry!=null){
                        load(index,retry)
                        return@evaluateJavascript
                    }
                }
                if(pending191!=null&&now-change.requested>=(if(resume==null)16000L else 65000L)){
                    pending191=null
                    reopening=null
                    Toast.makeText(this,"Смена качества не подтверждена · "+(frame.pixels192+" · Попробуй плеер сайта"),Toast.LENGTH_LONG).show()
                }
            }
            val issue=watch191.check(frame,now)
            if(issue!=null){
                watch191.reset()
                if(frame.error in 0..2&&recover23())return@evaluateJavascript
                if(managed221||canFallback())failure(issue)
                else{restorePage();message(issue+" · Коснись для повтора")}
                return@evaluateJavascript
            }
            val quality=frame.menus.indexOfFirst{it.label=="Качество"}
            if(resume!=null&&!startSent&&quality>=0&&bootLevel21<2){
                val q=frame.menus[quality]
                val pos=q.titles.indexOf(resume.label)
                if(pos>=0){
                    qualityRestored=true
                    if(pos!=q.current){
                        bootLevel21++
                        val command=org.json.JSONObject().put("action","track").put("group",quality)
                            .put("value",pos).put("label","Качество").put("expected",resume.label).put("beforePlay",true)
                        view.evaluateJavascript(runScript+"("+command+")",null)
                        return@evaluateJavascript
                    }
                }
            }
            if(!qualityRestored&&quality>=0){
                qualityRestored=true
                val q=frame.menus[quality]
                val pref=getSharedPreferences("player_options",0)
                val key=qualityKey18()
                val wanted=resume?.label?:chosenQuality22.ifBlank{
                    val level=if(isSerial22)pref.getString("episodeQuality22."+site.key,null) else null
                    level?:pref.getString(key,pref.getString("web."+site.key,"")).orEmpty()
                }
                val n=choose18(q.titles,wanted,if(isTv)0 else if(key.endsWith(".wifi"))1080 else 720)
                if(n>=0&&n!=q.current){
                    autoTrack18(n,quality)
                    if(resume!=null)return@evaluateJavascript
                }
            }
            if(frame.playing&&!frame.ready&&quality>=0&&!retried18&&!manual18){
                val time=android.os.SystemClock.elapsedRealtime()
                if(stalled18==0L)stalled18=time
                if(time-stalled18>=8000){
                    val q=frame.menus[quality]
                    val lower=choose18(q.titles,"",frame.height-1)
                    if(lower>=0&&lower!=q.current){
                        retried18=true
                        autoTrack18(lower,quality)
                        message("Буферизация · пробуем "+q.titles[lower])
                    }
                }
            }else{
                stalled18=0L
            }
            if(!startSent&&resume!=null&&quality<0&&now-startupTime<2500)return@evaluateJavascript
            if(!startSent){
                startSent=true
                if(!frame.playing)send(if(frame.pos>=500)"play" else "start")
            }else if(waitPlay22&&!frame.playing&&!frame.ended&&now-startupTime in 900L..7000L){
                send("play")
            }
            if(frame.ready&&frame.pos>0)startupTime=0
            if(startupTime>0&&android.os.SystemClock.elapsedRealtime()-startupTime>15000){
                if(managed221||canFallback())failure("Нет видео")
                else restorePage()
                return@evaluateJavascript
            }
            if(frame.playing&&frame.ready)rest.check(clock.watched,{send("pause")},{send("play")})
        }
    }
    private val poll=object:Runnable{
        override fun run(){
            val view=browser?:return
            if(paused||failed)return
            val age=android.os.SystemClock.elapsedRealtime()-openedAt
            if(age<60000&&age>=reserveCheck){collectReserves();reserveCheck=age+1600}
            val epoch=generation
            val f=film
            if(ticks%2==0&&Shield.enabled(this@WebTheaterActivity,site.key))view.evaluateJavascript(Shield.script,null)
            val order=serialToken22
            val early=ticks<18&&session==null&&!startSent
            val prefs=org.json.JSONObject()
                .put("selector",site.selector)
                .put("center",!centered&&controls==null)
                .put("voice",if(early&&!voiceAttempted&&reopening==null)requestedVoice else "")
                .put("season",if(early&&!seasonAttempted)f?.webSeason?:0 else 0)
                .put("episode",if(early&&!episodeAttempted)f?.webEpisode?:0 else 0)
                .put("duration",f?.duration?:0L)
                .put("serial",f?.kind=="Сериал").put("credits222",!original)
                .put("savedSeason",f?.webSeason?:0).put("savedEpisode",f?.webEpisode?:0)
                .put("resume",if(reopening!=null)0L else if(!restored&&f!=null&&resumeEligible(f.position,f.duration)&&
                    (!intent.getBooleanExtra("restart",false)||session!=null||generation>1))f.position else 0L)
            if(isSerial22&&!original){
                prefs.put("season",0).put("episode",0)
                target22?.let{prefs.put("jump22",org.json.JSONObject().put("id",order).put("season",it.season).put("episode",it.number))}
            }
            if(!original&&skip22.isNotBlank()){
                if(!switching221&&skip22==skipLabel221&&skipKind221.isNotBlank())
                    prefs.put("skip22",skip22).put("skipKind221",skipKind221)
                skip22=""
            }
            view.evaluateJavascript(probe+"("+prefs.toString()+")"){value->
                if(view!==browser||generation!=epoch||paused||failed)return@evaluateJavascript
                if(order!=serialToken22){
                    root.postDelayed(this,150L)
                    return@evaluateJavascript
                }
                val result=value?.takeIf{it.length<64000&&it.startsWith("{")}?.let{runCatching{org.json.JSONObject(it)}.getOrNull()}
                if(result?.optBoolean("found")==true){
                    ticks++
                    readable21=result.optBoolean("readable")
                    unavailable21=if(result.optBoolean("unavailable"))unavailable21+1 else 0
                    if(unavailable21>=3&&session==null){
                        failure("Сайт сообщил, что видео недоступно")
                        return@evaluateJavascript
                    }
                    if(!original&&controls==null&&!loadingVideo21&&result.optBoolean("loading")){
                        loadingVideo21=true
                        root.removeCallbacks(giveUp)
                        root.postDelayed(giveUp,if(reopening!=null)49000 else 33000)
                    }
                    if(!opened){
                        stage191=site.label+"   ·   Ожидаем первый кадр"
                        opened=true;root.removeCallbacks(waiting)
                        progress.visibility=View.GONE
                        message("")
                    }
                    if(isSerial22){
                        if(!original&&!update22(result)){
                            if(view===browser&&epoch==generation&&!failed)root.postDelayed(this,350L)
                            return@evaluateJavascript
                        }
                    }else if(!original)introState221(result)
                    val state=PlaybackSample.read(result)
                    if(state!=null||ticks>=4)centered=true
                    // For a provider with its own UI, opt into our controls only after
                    // its same-origin frame reports an actual playing video.
                    if(tryFrame191&&state?.playing==true){
                        tryFrame191=false
                        original=false
                        startSent=true
                    }
                    if(result.optBoolean("voice")){
                        voiceAttempted=true
                        Toast.makeText(this@WebTheaterActivity,"Выбрано в меню · "+requestedVoice,Toast.LENGTH_SHORT).show()
                    }
                    if(result.optString("changed")=="season")seasonAttempted=true
                    if(result.optString("changed")=="episode")episodeAttempted=true
                    if(!result.has("changed")&&!result.optBoolean("voice")&&ticks>=2)syncCinema()
                    if(result.optBoolean("restored")){
                        restored=true
                        clock.reset()
                    }else if(state!=null&&(reopening==null||restored)){
                        if(state.playing){restored=true;voiceAttempted=true}
                        if(!switching221&&(!isSerial22||grid22==null||state.episode>0&&grid22?.now==Part22(state.season,state.episode)))capture(state)
                    }
                }
                if(view===browser&&epoch==generation&&!failed)root.postDelayed(this,if(!original)500L else if(!opened||ticks<8)550L else 1800L)
            }
        }
    }
    private var opened=false
    private val waiting=Runnable{if(!opened)failure("Страница не ответила")}
    private fun message(text:String){
        status.text=text
        status.visibility=if(text.isBlank())View.GONE else View.VISIBLE
    }
    private fun dp(value:Int)=(value*resources.displayMetrics.density+.5f).toInt()
    private fun label(textValue:String,action:(()->Unit)?=null)=TextView(this).apply{
        text=textValue;setTextColor(Color.WHITE)
        setPadding(dp(10),dp(6),dp(10),dp(6));gravity=Gravity.CENTER_VERTICAL
        maxLines=1;ellipsize=android.text.TextUtils.TruncateAt.END;textSize=14f
        if(action!=null){minHeight=dp(44);setOnClickListener{action()}}
    }
    private fun closeFull(){
        val view=floating?:return
        root.removeView(view);floating=null
        val cb=callback;callback=null
        cb?.onCustomViewHidden()
        window.decorView.systemUiVisibility=View.SYSTEM_UI_FLAG_VISIBLE
    }
    override fun onBackPressed(){if(floating!=null)closeFull() else super.onBackPressed()}
    private var reserveDeadline21=0L
    private val waitReserve21=object:Runnable{
        override fun run(){
            if(!failed||paused||isFinishing||isDestroyed)return
            if(canFallback()){
                val n=nextIndex201(pages,index,attempted)?:return
                load(n)
            }else if(android.os.SystemClock.elapsedRealtime()<reserveDeadline21)root.postDelayed(this,450)
        }
    }
    private fun failure(reason:String){
        if(failed)return
        Playback15.event(site,false)
        Routes20.observed(Routes20.network(this),current,false)
        Routes20.event(Routes20.network(this),site.domain,false)
        if(managed221){
            if(!switching221)rememberTracks221()
            failed=true
            serialToken22++
            root.removeCallbacks(poll);root.removeCallbacks(waiting);root.removeCallbacks(deadline221)
            root.removeCallbacks(giveUp);root.removeCallbacks(waitReserve21)
            send("pause")
            next22=null;sheet22=false
            progress.visibility=View.GONE
            attempted.add(current)
            collectReserves()
            val backup=backup221(pages,current,attempted,NexusPrefs.read(this))
            if(backup!=null){
                toast22(site.label+" · Пробуем "+WebProvider.entries.first{it.pageAllowed(pages[backup])}.label)
                load(backup)
            }else{
                stage191=""
                problem221=reason
                cinema.visibility=View.VISIBLE
            }
            return
        }
        failed=true
        restorePage()
        root.removeCallbacks(poll)
        root.removeCallbacks(waiting)
        progress.visibility=View.GONE
        attempted.add(current)
        if(canFallback()){
            Toast.makeText(this,site.label+" · "+reason+". Открываем резерв.",Toast.LENGTH_SHORT).show()
            load(nextIndex201(pages,index,attempted)!!)
        }else{
            message(reason+" · Коснись для повтора")
            if(NexusPrefs.read(this).fallback){
                reserveDeadline21=android.os.SystemClock.elapsedRealtime()+6500
                root.postDelayed(waitReserve21,450)
            }
        }
    }
    @SuppressLint("SetJavaScriptEnabled")
    private fun load(number:Int,retry:Reopen201?=null){
        root.removeCallbacks(waitReserve21)
        root.removeCallbacks(deadline221)
        root.removeCallbacks(waiting)
        if(managed221&&!switching221&&!failed)rememberTracks221()
        Continuum23.video(this,cadence23.sample(CinemaState()))
        problem221="";proof221=null;observed221=null;resetIntro221()
        deck21.close()
        qualityRestored=false;manual18=false;retried18=false;stalled18=0L
        if(session!=null){persist();session=null;latest=null;clock=WebProgress()}
        generation++;ticks=0;voiceAttempted=false;seasonAttempted=false;episodeAttempted=false
        restored=false;centered=false;failed=false
        root.removeCallbacks(poll)
        clock.reset()
        closeFull()
        browser?.let{it.stopLoading();(it.parent as? ViewGroup)?.removeView(it);it.destroy()}
        browser=null
        index=number
        openedAt=android.os.SystemClock.elapsedRealtime()
        reserveCheck=900L
        readable21=false;loadingVideo21=false;unavailable21=0;bootLevel21=0
        reopening=retry
        manual18=retry!=null
        pending191=retry?.let{Quality191(it.label,openedAt)}
        pendingVoice20=null
        watch191.reset()
        stage191=if(retry!=null)"Меняем качество · "+retry.label+" · "+displayTime(retry.pos) else site.label+"   ·   Соединение "+(number+1)+" из "+pages.size
        root.removeCallbacks(giveUp)
        val preferCinema=getSharedPreferences("eclipse",0).getBoolean("player",true)
        tryFrame191=!site.eclipse&&preferCinema
        original=!site.eclipse||!preferCinema
        startSent=false;controls=null;missed=0
        target22=null;grid22=null;next22=null;sheet22=false;cancelled22=null
        waitPlay22=false
        if(!isSerial22){chosenQuality22="";chosenVoice22="";chosenRate22=1f}
        deck21.series=isSerial22
        if(isSerial22&&!original){
            val part=film?.let{Part22(it.webSeason,it.webEpisode)}
            if(part?.valid==true){
                target22=part;serialToken22++;since22=openedAt
                stage191="Подключаемся к источнику…"
                schedule221(20000L)
            }
        }
        topRow.visibility=if(original)View.VISIBLE else View.GONE
        cinema.visibility=if(original)View.GONE else View.VISIBLE
        if(!original){immersive();root.postDelayed(giveUp,if(retry!=null)50000 else 20000)}
        opened=false
        root.removeCallbacks(waiting)
        progress.visibility=View.VISIBLE
        val target=current
        val service=site
        name.text=service.label+"   ·   "+intent.getStringExtra("title").orEmpty()
        next.text=if(pages.size>1)"Источник "+(index+1)+"/"+pages.size+" ›" else "Обновить"
        message("Загружаем страницу…")
        val web=runCatching{WebView(this)}.getOrNull()
        if(web==null){if(managed221){failure("WebView недоступен");return};restorePage();message("WebView недоступен. Открой в браузере ↗");return}
        browser=web
        holder.addView(web,FrameLayout.LayoutParams(-1,-1))
        web.setBackgroundColor(Color.BLACK)
        with(web.settings){
            allowFileAccess=false;allowContentAccess=false
            mixedContentMode=WebSettings.MIXED_CONTENT_NEVER_ALLOW
            javaScriptEnabled=true;javaScriptCanOpenWindowsAutomatically=false
            setSupportMultipleWindows(true)
            domStorageEnabled=true;useWideViewPort=true;loadWithOverviewMode=true
            setGeolocationEnabled(false)
            mediaPlaybackRequiresUserGesture=original
            if(android.os.Build.VERSION.SDK_INT>=26)safeBrowsingEnabled=true
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(web,false)
        web.setDownloadListener{_,_,_,_,_->message("Скачивание с сайта отключено")}
        web.webChromeClient=object:WebChromeClient(){
            override fun onPermissionRequest(r:PermissionRequest){r.deny()}
            override fun onShowCustomView(v:View,cb:CustomViewCallback){
                if(floating!=null||browser!==web){cb.onCustomViewHidden();return}
                floating=v;callback=cb
                root.addView(v,FrameLayout.LayoutParams(-1,-1))
                window.decorView.systemUiVisibility=View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            }
            override fun onHideCustomView(){if(browser===web)closeFull()}
            override fun onJsPrompt(v:WebView,u:String,m:String,d:String?,r:JsPromptResult):Boolean{r.cancel();return true}
            override fun onJsAlert(v:WebView,u:String,m:String,r:JsResult):Boolean{r.cancel();return true}
            override fun onJsConfirm(v:WebView,u:String,m:String,r:JsResult):Boolean{r.cancel();return true}
        }
        val provider=site.key
        web.webViewClient=object:WebViewClient(){
            override fun shouldInterceptRequest(v:WebView,r:WebResourceRequest)=Shield.intercept(this@WebTheaterActivity,provider,r)
            override fun shouldOverrideUrlLoading(v:WebView,r:WebResourceRequest):Boolean{
                val url=r.url.toString()
                if(r.isForMainFrame)return url.substringBefore('#')!=target
                return r.url.scheme !in listOf("https","about","blob")
            }
            override fun onReceivedError(v:WebView,r:WebResourceRequest,e:WebResourceError){
                if(browser===web&&r.isForMainFrame&&!opened){
                    val why=when(e.errorCode){
                        ERROR_HOST_LOOKUP->"DNS · адрес не найден"
                        ERROR_TIMEOUT->"Таймаут подключения"
                        ERROR_FAILED_SSL_HANDSHAKE->"TLS · сертификат или дата"
                        else->"Сбой подключения"
                    }
                    root.post{if(browser===web)failure(why)}
                }
            }
            override fun onReceivedHttpError(v:WebView,r:WebResourceRequest,e:WebResourceResponse){
                if(browser===web&&r.isForMainFrame)root.post{if(browser===web)failure("HTTP "+e.statusCode)}
            }
            override fun onRenderProcessGone(v:WebView,detail:RenderProcessGoneDetail):Boolean{
                if(browser===v){
                    root.removeCallbacks(waiting);root.removeCallbacks(poll);closeFull();holder.removeView(v);browser=null;v.destroy()
                    failure("Плеер остановлен")
                }
                return true
            }
        }
        root.postDelayed(waiting,16000)
        web.loadUrl(target)
        if(!paused)root.postDelayed(poll,700)
    }
    private lateinit var holder:FrameLayout
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        film=runCatching{Film.from(org.json.JSONObject(intent.getStringExtra("film").orEmpty()))}.getOrNull()
        pages=(state?.getStringArrayList("pages")?:intent.getStringArrayListExtra("pages")).orEmpty()
            .filter{url->WebProvider.entries.any{it.pageAllowed(url)}}.distinct().take(WebProvider.entries.size)
        if(pages.isEmpty()){finish();return}
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.statusBarColor=Color.BLACK;window.navigationBarColor=Color.BLACK
        root=FrameLayout(this)
        val column=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(Color.BLACK)}
        root.addView(column,FrameLayout.LayoutParams(-1,-1))
        val row=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL;setPadding(dp(8),0,dp(8),0)}
        row.addView(label("‹ Назад"){finish()})
        name=label("")
        row.addView(name,LinearLayout.LayoutParams(0,-2,1f))
        next=label(""){pickSite21()}
        row.addView(next)
        row.addView(label("Браузер ↗"){
            runCatching{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(current)))}.onFailure{message("Нет браузера")}
        })
        if(!isTv&&Link.paired(this)!="")row.addView(label("На ТВ"){Mirror.show(this)})
        topRow=row;column.addView(row)
        progress=ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply{isIndeterminate=true;indeterminateTintList=android.content.res.ColorStateList.valueOf(Color.WHITE)}
        column.addView(progress,LinearLayout.LayoutParams(-1,dp(3)))
        status=label(""){attempted.clear();load(index)}
        column.addView(status)
        holder=FrameLayout(this)
        column.addView(holder,LinearLayout.LayoutParams(-1,0,1f))
        interval=rest.minutes
        cinema=androidx.compose.ui.platform.ComposeView(this).apply{
            setContent{
                val screen=controls
                val accent=androidx.compose.ui.graphics.Color.White
                androidx.compose.material3.MaterialTheme(colorScheme=androidx.compose.material3.darkColorScheme(primary=accent,onPrimary=androidx.compose.ui.graphics.Color.Black,secondary=accent)){
                    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides androidx.compose.ui.graphics.Color.White){
                    val entry=film?.entry()
                    val rows=if(isSerial22&&entry!=null)chapters22(entry) else emptyList()
                    SideEffect{parts22=rows}
                    val label=grid22?.now?.let{"   ·   С"+it.season+"  Э"+it.number}.orEmpty()
                    if(isSerial22&&(switching221||problem221.isNotBlank())){
                        EpisodeConnection221(target22?:proof221?.target?:grid22?.now,site.label,problem221,stage191,
                            {attempted.clear();load(index)},if(pages.size>1)({pickSite21()}) else null,
                            if(browser!=null)({restorePage()}) else null,{finish()})
                    }else if(screen!=null)EclipseControls(screen,intent.getStringExtra("title").orEmpty()+label,site.label,accent,
                        pages.size>1,::send,{finish()},::restorePage,{pickSite21()},
                        ::pip,interval,{interval=it;rest.choose(it,clock.watched)},remoteKey,pending191?.wanted.orEmpty(),deck21,serial22=isSerial22,
                        playbackOverlay={shown->
                            if(!sheet22&&!pip&&!original&&!switching221&&problem221.isEmpty()){
                                EpisodeOverlay22(next22,seconds22,if(intro221==null)skipKind221 else "",::cancel22,
                                    {next22?.let(::choose22)},::requestSkip221,shown)
                            }
                        })
                    else CinemaLoading(intent.getStringExtra("title").orEmpty(),accent,{finish()},::restorePage,film?.backdrop.orEmpty().ifBlank{film?.poster.orEmpty()},stage191)
                    if(isSerial22&&entry!=null&&screen!=null&&!switching221&&problem221.isEmpty()){
                        if(sheet22)EpisodeSheet22(entry,rows,grid22,grid22?.now,{sheet22=false},::choose22,sleeper22,
                            {sleeper22=!sleeper22;sheet22=false},{sheet22=false;restorePage()})
                    }
                    }
                }
            }
        }
        root.addView(cinema,FrameLayout.LayoutParams(-1,-1))
        setContentView(root)
        load((state?.getInt("index")?:0).coerceIn(pages.indices))
    }
    override fun onSaveInstanceState(out:Bundle){out.putInt("index",index);out.putStringArrayList("pages",ArrayList(pages));super.onSaveInstanceState(out)}
    private fun pauseBrowser(){
        if(paused)return
        paused=true;generation++
        root.removeCallbacks(deadline221)
        if(controls?.playing==true||switching221)send("pause")
        if(::root.isInitialized){root.removeCallbacks(poll);root.removeCallbacks(waiting)}
        persist();clock.reset()
        browser?.onPause()
    }
    override fun onPause(){
        route23.stop()
        watch191.reset()
        stalled18=0L
        if(isTv){Link.player=null;Now15.label=""} else {Mirror.command=null;if(Mirror.live)Mirror.stop(this)}
        // Android pauses the Activity when entering PiP. Keep the WebView
        // and progress sampling active while its window remains visible.
        if(!pip&&(android.os.Build.VERSION.SDK_INT<26||!isInPictureInPictureMode))pauseBrowser()
        super.onPause()
    }
    override fun onStop(){
        pauseBrowser()
        super.onStop()
    }
    private var remoteKey by mutableIntStateOf(0)
    private fun remote(k:String){
        remoteKey++
        val s=controls
        when(k){
            "back"->finish()
            "source"->{if(pages.size>1){manualNext()}}
            "toggle","ok"->if(s!=null&&!original)send("toggle") else{
                browser?.dispatchKeyEvent(android.view.KeyEvent(0,23))
                browser?.dispatchKeyEvent(android.view.KeyEvent(1,23))
            }
            "left","right"->if(s!=null)send("seek",(s.pos+if(k=="left")-10000 else 10000).coerceIn(0,s.duration))
            "louder","quieter"->volume18(this,k)
            "subs"->if(s!=null){
                val i=s.menus.indexOfFirst{it.label=="Субтитры"}
                val q=s.menus.getOrNull(i)
                if(q!=null&&q.titles.isNotEmpty()){
                    val n=(q.current+1)%q.titles.size
                    send("track",n,i);message("Субтитры · "+q.titles[n])
                }else message("Субтитры недоступны")
            }
            "quality"->if(s!=null){
                val i=s.menus.indexOfFirst{it.label=="Качество"}
                if(i>=0&&s.menus[i].titles.isNotEmpty()){
                    val q=s.menus[i]
                    val n=(q.current+1)%q.titles.size
                    send("track",n,i);message("Качество · "+q.titles[n])
                }else message((if(s.height>0)"Сейчас "+s.height+"p. "else "")+"Сайт не передал варианты качества")
            }
            "audio"->if(s!=null){
                val i=s.menus.indexOfFirst{it.label=="Звук"}
                if(i>=0&&s.menus[i].titles.isNotEmpty()){
                    val m=s.menus[i];val n=(m.current+1)%m.titles.size
                    send("track",n,i);message(m.titles[n])
                }else message("У этой версии нет выбора звука")
            }
        }
    }
    private val deck21=DeckKeys21()
    private fun tvMenu(pick:String=""){
        val s=controls?:return
        val rows=mutableListOf<Pair<String,()->Unit>>()
        rows.add("Качество   ·   "+(if(s.height>0)"${s.height}p" else "Авто") to {
            val index=s.menus.indexOfFirst{it.label=="Качество"}
            if(index<0)remote("quality")else{
                val q=s.menus[index]
                android.app.AlertDialog.Builder(this).setTitle("Качество").setSingleChoiceItems(q.titles.map(::qualityName22).toTypedArray(),s.confirmed192(q)){d,i->send("track",i,index);d.dismiss()}.show()
            }
        })
        for((i,m) in s.menus.withIndex())if(m.label !in listOf("Качество","Серия","Сезон"))rows.add(m.label+"   ·   "+m.caption() to {
            android.app.AlertDialog.Builder(this).setTitle(m.label).setSingleChoiceItems(m.titles.toTypedArray(),m.current){d,n->send("track",n,i);d.dismiss()}.show()
        })
        rows.add("Статистика видео" to {
            android.app.AlertDialog.Builder(this).setTitle(site.label).setMessage(s.details().joinToString("\n")).setPositiveButton("Готово",null).show()
        })
        rows.add("Размер субтитров" to {
            val sizes=listOf(80,100,120,140,160)
            val prefs=getSharedPreferences("player_options",0)
            android.app.AlertDialog.Builder(this).setTitle("Субтитры видео").setSingleChoiceItems(sizes.map{"$it%"}.toTypedArray(),sizes.indexOf(prefs.getInt("webSubSize",100))){d,n->
                prefs.edit().putInt("webSubSize",sizes[n]).apply()
                captions191();d.dismiss()
            }.show()
        })
        if(isSerial22)rows.add(0,"Серии" to {sheet22=true})
        val skipTitle=skipTitle222(skipKind221)
        if(skipTitle.isNotEmpty()&&intro221==null){
            val expected=skipLabel221
            rows.add(0,skipTitle to {if(skipLabel221==expected)requestSkip221()})
        }
        rows.add("Сначала" to {send("seek",0)})
        rows.add("Плеер сайта" to {restorePage()})
        if(pages.size>1)rows.add("Другой источник" to {remote("source")})
        if(pick.isNotEmpty()){
            val row=rows.firstOrNull{it.first.substringBefore("   ·")==pick}
            if(row!=null)row.second() else Toast.makeText(this,"$pick · недоступно",Toast.LENGTH_SHORT).show()
            return
        }
        android.app.AlertDialog.Builder(this).setTitle("ECLIPSE    /    Конец в "+clockAt(System.currentTimeMillis()+((s.duration-s.pos)/s.rate.coerceAtLeast(.5f)).toLong()))
            .setItems(rows.map{it.first}.toTypedArray()){_,n->rows[n].second()}.show()
    }
    override fun dispatchKeyEvent(e:android.view.KeyEvent):Boolean{
        if(switching221||problem221.isNotEmpty())return super.dispatchKeyEvent(e)
        if(isTv&&pages.isNotEmpty()){
            if(isSerial22&&!original&&controls!=null){
                if(e.keyCode in listOf(166,167)){
                    if(e.action==0&&e.repeatCount==0)step22(e.keyCode==166)
                    return true
                }
                if(next22!=null&&e.keyCode in listOf(4,23,66)){
                    if(e.action==0&&e.repeatCount==0){if(e.keyCode==4)cancel22()else next22?.let(::choose22)}
                    return true
                }
            }
            if(controls!=null&&!original&&e.action==0&&deck21.key(e.keyCode,e.repeatCount>0){pick->
                when(pick){
                    "play"->remote("toggle")
                    "Источник"->if(pages.size>1)pickSite21() else tvMenu()
                    "Ещё"->tvMenu()
                    else->tvMenu(pick)
                }
            }){remoteKey++;return true}
            val key=when(e.keyCode){
                82->"quality"
                166,167->"source"
                85,126,127->"toggle"
                23,66->if(controls!=null&&!original)"toggle" else ""
                21,22->if(controls!=null&&!original)if(e.keyCode==21)"left" else "right" else ""
                19->if(controls!=null&&!original)"menu" else ""
                20->if(controls!=null&&!original)"source" else ""
                else->""
            }
            if(key.isNotBlank()){
                if(e.action==0&&(e.repeatCount==0||key in listOf("left","right"))){
                    if((e.keyCode==82||key=="menu")&&controls!=null)tvMenu() else remote(key)
                }
                return true
            }
        }
        return super.dispatchKeyEvent(e)
    }
    override fun onResume(){
        watch191.reset()
        if(!isTv&&intent.getBooleanExtra("mirror14",false)){
            intent.removeExtra("mirror14")
            window.decorView.postDelayed({if(!isFinishing&&!isDestroyed&&hasWindowFocus())Mirror.show(this)},700)
        }
        
        if(isTv)Link.player=::remote else Mirror.command=::remote
        super.onResume()
        route23.start()
        if(!paused)return
        paused=false
        val web=browser?:return
        if(switching221&&!failed){
            since22=now221
            schedule221(15000L)
        }
        web.onResume()
        root.removeCallbacks(waiting)
        if(!opened&&!failed)root.postDelayed(waiting,21000)
        if(!original&&!failed&&controls==null){
            root.removeCallbacks(giveUp)
            root.postDelayed(giveUp,if(reopening!=null)49000 else if(loadingVideo21)33000 else 20000)
        }
        if(!failed)root.postDelayed(poll,500)
    }
    override fun onDestroy(){
        if(::root.isInitialized)root.removeCallbacks(deadline221)
        rest.close()
        if(::root.isInitialized){root.removeCallbacks(waitReserve21);root.removeCallbacks(giveUp)}
        if(::root.isInitialized){root.removeCallbacks(waiting);root.removeCallbacks(poll)}
        closeFull()
        val web=browser;browser=null
        web?.let{it.stopLoading();holder.removeView(it);it.destroy()}
        super.onDestroy()
    }

    @Deprecated("Compatibility with Activity and ComponentActivity")
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
        if(requestCode==1401)Mirror.grant(this,resultCode,data)else super.onActivityResult(requestCode,resultCode,data)
    }
    @Deprecated("Compatibility with Activity and ComponentActivity")
    override fun onRequestPermissionsResult(code:Int,permissions:Array<String>,results:IntArray){
        if(code==1402)Mirror.permission(this)else super.onRequestPermissionsResult(code,permissions,results)
    }
}
