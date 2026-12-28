package io.vesper.cinema
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.*
import android.app.AlertDialog
import android.app.PictureInPictureParams
import android.content.Intent
import android.os.Build
import android.util.Rational
import android.graphics.drawable.GradientDrawable
import android.widget.LinearLayout
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.TrackSelectionOverride
import android.widget.SeekBar
import android.app.Dialog
import android.graphics.drawable.ColorDrawable
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
@androidx.media3.common.util.UnstableApi
class PlayerActivity:ComponentActivity(){
 override fun onUserInteraction(){super.onUserInteraction();Continuum23.pulse(this)}
 private var incoming:FileSession?=null
 private lateinit var library:Library
 private lateinit var surface:PlayerView
 private lateinit var errorText:TextView
 private var player:ExoPlayer?=null
 private var film:Film?=null
 private var position=0L
 private var playWhenReady=true
 private val journal by lazy{Journal(this)}
 private var watched=WatchClock()
 private val rest by lazy{Intermission(this)}
 private var session:Session?=null
 private var alreadyWatched=0L
 private var mood=""
 private val loadMessage=Runnable{
    if(player?.playbackState==Player.STATE_BUFFERING&&(Build.VERSION.SDK_INT<26||!isInPictureInPictureMode)){
        errorText.text=if(prepared)"Загрузка…" else "Ожидаем первый кадр…"
        errorText.visibility=View.VISIBLE
    }
 }
 private fun logWatch(playing:Boolean,ended:Boolean=false){
    val p=player?:return
    val current=film?:return
    if(playing&&session==null)session=journal.begin(current,mood)
    val old=session?:return
    val elapsed=watched.update(playing,android.os.SystemClock.elapsedRealtime())
    val d=p.duration.takeIf{it>0}?:old.duration
    if(isTv)Now15.update(current,p.currentPosition,d,playing)
    val pos=if(ended)d else if(prepared)p.currentPosition.coerceAtLeast(0) else old.position
    val row=old.copy(watched=alreadyWatched+elapsed,position=pos,duration=d,finished=old.finished||ended)
    if(row!=old)journal.save(row)
    session=row
    if(playing)rest.check(elapsed,{p.pause()},{player?.play()})
 }
 private var prepared=false
 private var alternates=mutableListOf<String>()
 private var currentUrl=""
 private lateinit var controls:FrameLayout
 private lateinit var unlock21:TextView
 private val keys21=DeckKeys21()
 private var local22=listOf<Pair<Part22,Film>>()
 private fun openLocal22(row:Film){
    cancelNext()
    if(row.id==film?.id){player?.seekTo(0);player?.play();return}
    save()
    startActivity(Intent(this,PlayerActivity::class.java).putExtra("id",row.id).putExtra("mood",mood)
        .putExtra("sleepAt",sleepAt).putStringArrayListExtra("alternatives",ArrayList(row.alternatives)))
    finish()
 }
 private fun localMenu22(){
    menu("Серии",local22.map{(part,f)->
        val time=if(resumeEligible(f.position,f.duration))"   ·   "+displayTime(f.position) else ""
        val label=if(f.id==film?.id)"✓  "+part.label+"  ·  Сначала" else part.label+time
        label to {openLocal22(f)}
    })
 }
 private var scene21 by mutableStateOf(CinemaState())
 private var scrub21 by mutableStateOf<Long?>(null)
 private var activeMenu:Dialog?=null
 private fun fade23(){
    keys21.close()
    controls.animate().cancel()
    if(!motionAllowed(this)||Continuum23.reduced){controls.visibility=View.GONE;return}
    controls.animate().alpha(0f).setDuration(155).withEndAction{controls.visibility=View.GONE;controls.alpha=1f}.start()
 }
 private val hideControls=Runnable{if(::controls.isInitialized&&player?.isPlaying==true&&activeMenu==null&&scrub21==null)fade23()}
 private val uiTick=object:Runnable{override fun run(){
    if(player==null)return
    val shown=controls.visibility==View.VISIBLE
    if(shown)refreshControls()
    handler.postDelayed(this,if(shown)250 else 1000)
 }}
 private fun dp(v:Int)=(v*resources.displayMetrics.density+.5f).toInt()
 private fun glass()=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(0xEE101010.toInt(),0xEE000000.toInt())).apply{cornerRadius=dp(32).toFloat();setStroke(dp(1),0x55FFFFFF)}
 private val handler=Handler(Looper.getMainLooper())
 private val timeout=Runnable { val p=player; if(p!=null&&p.playbackState==Player.STATE_BUFFERING){if(prepared)position=p.currentPosition.coerceAtLeast(0);p.stop();fallbackOrError("Источник не ответил вовремя")} }
 private fun showFailure(message:String){handler.removeCallbacks(loadMessage);handler.removeCallbacks(timeout);val host=Uri.parse(currentUrl).host.orEmpty();errorText.text=message+"\n"+host+"\n"+NetworkStatus.describe(this)+"\nНажми для повтора";errorText.isClickable=true;errorText.visibility=View.VISIBLE}
 private var preparedNext23:Film?=null
 private val tick=object:Runnable{override fun run(){
    save()
    val p=player?:return
    val current=film
    if(p.isPlaying&&p.duration-p.currentPosition in 8000L..55000L&&current!=null&&
        preparedNext23==null&&options.getBoolean("next",false)&&local22.size>1){
        preparedNext23=nextLocal22(current,local22,true)
        val address=preparedNext23?.url.orEmpty()
        if(address.startsWith("content://")&&!Continuum23.lowRam){
            val uri=Uri.parse(address)
            if(uri.authority=="media"||uri.authority=="com.android.externalstorage.documents"){
                lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO){
                    runCatching{contentResolver.openInputStream(uri)?.use{it.read(ByteArray(128*1024))}}
                }
            }
        }
    }
    handler.postDelayed(this,5000)
 }}
 override fun onCreate(state:Bundle?){
 super.onCreate(state);library=Library(this);incoming=FileReceiver.session?.takeIf{isTv&&it.film.id==intent.getStringExtra("incoming")}
 film=incoming?.film?:intent.getStringExtra("id")?.let(library::get);val f=film
 if(f==null||incoming==null&&Obsidian.classify(f.url)==0){finish();return}
 if(incoming==null){
    local22=localSeries22(f,library.all())
    keys21.series=local22.size>1
 }
 mood=intent.getStringExtra("mood").orEmpty()
 session=state?.getString("session")?.let(journal::get)
 alreadyWatched=session?.watched?:0L
 currentUrl=state?.getString("url")?:f.url
 alternates=(state?.getStringArrayList("alternates")?:intent.getStringArrayListExtra("alternatives")?:ArrayList(f.alternatives)).filter{Obsidian.classify(it)==1&&it!=currentUrl}.distinct().take(16).toMutableList()
 position=state?.getLong("pos")?:if(intent.getBooleanExtra("restart",false))0 else intent.getLongExtra("resume",f.position)
 playWhenReady=state?.getBoolean("play",true)?:true
 window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);immersive()
 val root=FrameLayout(this).apply{setBackgroundColor(Color.BLACK)}
 surface=PlayerView(this).apply{setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER);controllerShowTimeoutMs=3500;useController=false}
 sleepAt=state?.getLong("sleepAt")?:intent.getLongExtra("sleepAt",0L)
 if(sleepAt>0)handler.postDelayed(sleep,(sleepAt-android.os.SystemClock.elapsedRealtime()).coerceAtLeast(0L))
 if(options.contains("captionScale"))subtitles(options.getInt("captionScale",100))
 root.addView(surface,FrameLayout.LayoutParams(-1,-1))
 errorText=TextView(this).apply{textSize=13f;setTextColor(Color.WHITE);gravity=Gravity.CENTER;setPadding(dp(18),dp(10),dp(18),dp(10));setBackgroundColor(0xEE000000.toInt());visibility=View.GONE;setOnClickListener{retry()}}
 root.addView(errorText,FrameLayout.LayoutParams(-2,-2,Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply{topMargin=dp(65)})
 controls=FrameLayout(this)
 controls.setOnClickListener{toggleControls()}
 root.addView(controls,FrameLayout.LayoutParams(-1,-1))
 val deck=androidx.compose.ui.platform.ComposeView(this).apply{
    setContent{
        androidx.compose.material3.MaterialTheme(colorScheme=androidx.compose.material3.darkColorScheme()){
            CinemaDeck21(scene21,f.title,isTv,keys21.selected,!isTv&&Link.paired(this@PlayerActivity)!="",
                true,if(keys21.series)listOf("Серии") else emptyList(),if(targetHeight20>0)"${targetHeight20}p" else "",scrub21,{value->
                if(value==null){
                    scrub21?.let{player?.takeIf{p->p.isCurrentMediaItemSeekable}?.seekTo(it)}
                    showControls()
                }else handler.removeCallbacks(hideControls)
                scrub21=value
            },::deckAction)
        }
    }
 }
 controls.addView(deck,FrameLayout.LayoutParams(-1,-1))
 root.setOnClickListener{toggleControls()};surface.setOnClickListener{toggleControls()}
 val hint=TextView(this).apply{
    background=glass();setTextColor(Color.WHITE);setPadding(dp(18),dp(9),dp(18),dp(9))
    visibility=View.GONE
 }
 root.addView(hint,FrameLayout.LayoutParams(-2,-2,Gravity.CENTER))
 val dismiss=Runnable{hint.visibility=View.GONE}
 fun feedback(value:String){
    handler.removeCallbacks(dismiss);hint.text=value;hint.visibility=View.VISIBLE
    handler.postDelayed(dismiss,850)
 }
 val unlock=action("Разблокировать"){locked=false;showControls()}.apply{
    background=glass();visibility=View.GONE
 }
 root.addView(unlock,FrameLayout.LayoutParams(-2,-2,Gravity.TOP or Gravity.END).apply{setMargins(0,dp(16),dp(20),0)})
 unlock.setOnClickListener{locked=false;unlock.visibility=View.GONE;showControls()}
 unlock21=unlock
 nextBanner=action(""){cancelNext()}.apply{visibility=View.GONE;background=glass()}
 root.addView(nextBanner,FrameLayout.LayoutParams(-2,-2,Gravity.CENTER))
 val detector=android.view.GestureDetector(this,object:android.view.GestureDetector.SimpleOnGestureListener(){
    var brightness=.5f
    var volume=1f
    override fun onDown(e:android.view.MotionEvent):Boolean{
        brightness=window.attributes.screenBrightness.takeIf{it>=0} ?:
            (android.provider.Settings.System.getInt(contentResolver,android.provider.Settings.System.SCREEN_BRIGHTNESS,128)/255f)
        volume=player?.volume?:1f
        return true
    }
    override fun onLongPress(e:android.view.MotionEvent){
        val p=player?:return
        if(locked||!p.isPlaying||normalSpeed!=null)return
        normalSpeed=p.playbackParameters.speed
        p.setPlaybackSpeed(2f)
        feedback("Ускорение  ×2")
        handler.removeCallbacks(dismiss)
    }
    override fun onSingleTapConfirmed(e:android.view.MotionEvent):Boolean{
        if(!locked)toggleControls()
        return true
    }
    override fun onDoubleTap(e:android.view.MotionEvent):Boolean{
        val p=player?:return true
        if(locked||!p.isCurrentMediaItemSeekable)return true
        val back=e.x<root.width/2
        val end=p.duration.takeIf{it>0}?:Long.MAX_VALUE
        p.seekTo((p.currentPosition+(if(back)-10000L else 10000L)).coerceIn(0L,end))
        feedback(if(back)"−10 с" else "+10 с")
        return true
    }
    override fun onScroll(e1:android.view.MotionEvent?,e2:android.view.MotionEvent,distanceX:Float,distanceY:Float):Boolean{
        if(locked||e1==null)return true
        val dy=e1.y-e2.y
        if(kotlin.math.abs(dy)<kotlin.math.abs(e1.x-e2.x))return true
        val delta=dy/root.height.coerceAtLeast(1)
        if(e1.x<root.width/2){
            val level=(brightness+delta).coerceIn(.03f,1f)
            window.attributes=window.attributes.apply{screenBrightness=level}
            feedback("Яркость "+(level*100).toInt()+"%")
        }else{
            val level=(volume+delta).coerceIn(0f,1f)
            player?.volume=level
            feedback("Громкость "+(level*100).toInt()+"%")
        }
        return true
    }
 })
 val gestures=View.OnTouchListener{_,event->
    detector.onTouchEvent(event)
    if(event.actionMasked==android.view.MotionEvent.ACTION_UP||event.actionMasked==android.view.MotionEvent.ACTION_CANCEL){
        if(normalSpeed!=null){restoreSpeed();hint.visibility=View.GONE}
    }
    true
 }
 surface.setOnTouchListener(gestures)
 controls.setOnTouchListener(gestures)
 errorText.background=glass();errorText.bringToFront()
 setContentView(root)
 }
 private fun action(title:String,fn:()->Unit)=TextView(this).apply{text=title;textSize=14f;setTextColor(0xFFFFFFFF.toInt());gravity=Gravity.CENTER;minHeight=dp(42);setPadding(dp(10),0,dp(10),0);isFocusable=true;setOnClickListener{fn()}}
 private fun fmt(ms:Long):String{val sec=ms.coerceAtLeast(0)/1000;return if(sec>=3600)String.format(java.util.Locale.US,"%d:%02d:%02d",sec/3600,sec%3600/60,sec%60)else String.format(java.util.Locale.US,"%02d:%02d",sec/60,sec%60)}
 private fun deckAction(key:String){
    showControls()
    when(key){
        "back"->finish()
        "tv"->cast14()
        "lock"->{locked=true;controls.visibility=View.GONE;unlock21.visibility=View.VISIBLE}
        "play"->player?.let{p->
            if(p.playbackState==Player.STATE_ENDED){cancelNext();session=null;alreadyWatched=0;watched=WatchClock();p.seekTo(0);p.play()}
            else if(p.playWhenReady)p.pause() else p.play()
            refreshControls()
        }
        "prev","next"->player?.let{p->if(p.isCurrentMediaItemSeekable)
            p.seekTo((p.currentPosition+if(key=="prev")-10000L else 10000L).coerceIn(0,p.duration.takeIf{it>0}?:Long.MAX_VALUE))}
        "Серии"->localMenu22()
        "Звук"->tracksMenu(C.TRACK_TYPE_AUDIO)
        "Субтитры"->tracksMenu(C.TRACK_TYPE_TEXT)
        "Качество"->tracksMenu(C.TRACK_TYPE_VIDEO)
        "Источник"->sourceMenu()
        "speed"->menu("Скорость",listOf(.5f,.75f,1f,1.25f,1.5f,2f).map{v->"$v×" to {player?.setPlaybackSpeed(v);Unit}})
        "fit"->surface.resizeMode=if(surface.resizeMode==AspectRatioFrameLayout.RESIZE_MODE_FIT)AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
        else->moreMenu()
    }
 }
 private fun refreshControls(){
    val p=player?:return
    val pos=p.currentPosition.coerceAtLeast(0)
    scene21=CinemaState(pos,p.duration.coerceAtLeast(0),p.isPlaying,
      listOf(ControlList("Звук",emptyList(),-1),ControlList("Субтитры",emptyList(),-1)),
      height=p.videoSize.height,width=p.videoSize.width,ready=p.playbackState==Player.STATE_READY,buffer=(p.totalBufferedDuration/1000).toInt(),rate=p.playbackParameters.speed)
 }
 private var targetHeight20 by mutableIntStateOf(0)
 private val retryLevel21=Runnable{
    val p=player?:return@Runnable
    confirm20()
    if(targetHeight20>0&&p.isCurrentMediaItemSeekable&&!p.isCurrentMediaItemLive&&p.playbackState==Player.STATE_READY){
        // Discard the old rendition still held in SampleQueue after an in-buffer seek.
        val at=p.currentPosition.coerceAtLeast(0)
        p.stop()
        p.seekTo(at)
        p.prepare()
    }
 }
 private var targetWidth20=0
 private var rendered20=false
 private val unconfirmed20=Runnable{
    if(targetHeight20!=0){
        targetHeight20=0
        android.widget.Toast.makeText(this,"Смена не подтверждена · "+(player?.videoSize?.height?:0)+"p",android.widget.Toast.LENGTH_LONG).show()
        refreshControls()
    }
 }
 private fun confirm20(){
    val p=player?:return
    if(targetHeight20<=0||p.videoSize.height!=targetHeight20||
       targetWidth20>0&&p.videoSize.width!=targetWidth20)return
    handler.removeCallbacks(unconfirmed20)
    options.edit().putInt(heightKey(),targetHeight20).apply()
    targetHeight20=0
    refreshControls()
 }
 private fun clearTarget20(){
    handler.removeCallbacks(retryLevel21)
    targetHeight20=0
    handler.removeCallbacks(unconfirmed20)
 }

 private fun showControls(){if(locked)return;if(!::controls.isInitialized)return;if(Build.VERSION.SDK_INT>=26&&isInPictureInPictureMode)return;controls.animate().cancel()
    if(controls.visibility!=View.VISIBLE){
        refreshControls()
        controls.visibility=View.VISIBLE
        controls.alpha=if(motionAllowed(this)&&!Continuum23.reduced)0f else 1f
    }
    if(controls.alpha<1f)controls.animate().alpha(1f).setDuration(125).start()
    handler.removeCallbacks(hideControls);handler.postDelayed(hideControls,4000)}
 private var locked=false
 private fun toggleControls(){if(controls.visibility==View.VISIBLE){handler.removeCallbacks(hideControls);fade23()}else showControls()}
 private fun menu(title:String,choices:List<Pair<String,()->Unit>>){activeMenu?.dismiss();handler.removeCallbacks(hideControls);val d=Dialog(this);activeMenu=d
 val body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;background=glass();setPadding(dp(18),dp(12),dp(18),dp(12))}
 body.addView(TextView(this).apply{text=title;textSize=20f;setTextColor(Color.WHITE);setPadding(dp(8),dp(6),0,dp(8))})
 val scroll=android.widget.ScrollView(this);val list=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
 choices.forEach{(label,fn)->list.addView(action(label){d.dismiss();fn()}.apply{
    gravity=Gravity.CENTER_VERTICAL;minHeight=dp(48);textSize=16f
    fun highlight(on:Boolean){
        setTextColor(if(on)Color.BLACK else Color.WHITE)
        background=GradientDrawable().apply{cornerRadius=dp(14).toFloat();setColor(if(on)Color.WHITE else if(label.startsWith("✓"))0x33FFFFFF else Color.TRANSPARENT)}
    }
    highlight(false)
    setOnFocusChangeListener{_,focused->highlight(focused)}
 })};scroll.addView(list)
 body.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
 body.addView(action("Закрыть"){d.dismiss()})
 d.setContentView(body);d.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT));d.setOnDismissListener{activeMenu=null;showControls()};d.show();val width=dp(350).coerceAtMost(resources.displayMetrics.widthPixels-dp(30))
 body.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED))
 val height=(body.measuredHeight+dp(4)).coerceAtMost((resources.displayMetrics.heightPixels*.9f).toInt())
 d.window?.setLayout(width,height)
 d.window?.setGravity(Gravity.END or Gravity.CENTER_VERTICAL)
 d.window?.attributes=d.window?.attributes?.apply{x=dp(14);dimAmount=.38f}
 }
 private fun tracksMenu(type:Int){val p=player?:return
 val list=mutableListOf<Pair<String,()->Unit>>()
 val reset={
    val b=p.trackSelectionParameters.buildUpon().clearOverridesOfType(type).setTrackTypeDisabled(type,false)
    if(type==C.TRACK_TYPE_VIDEO){
        clearTarget20()
        options.edit().putInt(heightKey(),0).apply()
        b.setMinVideoSize(0,0).setMaxVideoSize(Int.MAX_VALUE,Int.MAX_VALUE)
    }
    p.trackSelectionParameters=b.build()
 }
 if(type!=C.TRACK_TYPE_TEXT)list.add("Авто" to reset)
 if(type==C.TRACK_TYPE_TEXT)list.add("Выключить" to {p.trackSelectionParameters=p.trackSelectionParameters.buildUpon().clearOverridesOfType(type).setTrackTypeDisabled(type,true).build()})
 val options=p.currentTracks.groups.filter{it.type==type}.flatMap{g->(0 until g.length).filter{g.isTrackSupported(it)}.map{i->g to i}}
 val sorted=if(type==C.TRACK_TYPE_VIDEO)options.sortedByDescending{(g,i)->g.getTrackFormat(i).height}else options
 sorted.forEach{(g,i)->val f=g.getTrackFormat(i);val label=when(type){C.TRACK_TYPE_VIDEO->listOf(if(f.height>0)"${f.height}p" else "Видео",if(f.bitrate>0)"%.1f Мбит/с".format(f.bitrate/1000000.0)else "").filter{it.isNotBlank()}.joinToString(" · ");else->listOf(f.label.orEmpty(),f.language?.takeIf{it!="und"}?.let{java.util.Locale.forLanguageTag(it).getDisplayLanguage(java.util.Locale("ru"))}.orEmpty(),if(type==C.TRACK_TYPE_AUDIO&&f.channelCount>0)"${f.channelCount} кан." else "").filter{it.isNotBlank()}.joinToString(" · ").ifBlank{"Дорожка "+(i+1)}}
 val active=if(type==C.TRACK_TYPE_VIDEO)g.isTrackSelected(i)&&p.videoSize.height==f.height&&p.videoSize.width==f.width else g.isTrackSelected(i)
 list.add((if(active)"✓  " else "")+label to {
    if(type==C.TRACK_TYPE_VIDEO&&f.height>0){
        clearTarget20()
        targetHeight20=f.height
        targetWidth20=f.width
        handler.postDelayed(retryLevel21,3500)
        handler.postDelayed(unconfirmed20,18000)
    }
    if(type==C.TRACK_TYPE_AUDIO)f.language?.takeIf{it!="und"}?.let{language->
        this@PlayerActivity.options.edit().putString("audio",language).apply()
    }
    p.trackSelectionParameters=p.trackSelectionParameters.buildUpon().setTrackTypeDisabled(type,false).apply{if(type==C.TRACK_TYPE_VIDEO){
        if(f.width>0&&f.height>0)setMinVideoSize(f.width,f.height).setMaxVideoSize(f.width,f.height)
        else setMinVideoSize(0,0).setMaxVideoSize(Int.MAX_VALUE,Int.MAX_VALUE)
    }}.setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup,i)).build()
    if(type==C.TRACK_TYPE_VIDEO){
        if(!active&&p.isCurrentMediaItemSeekable)p.seekTo(p.currentPosition.coerceAtLeast(0))
        confirm20()
    }
 })
 }
 if(sorted.isEmpty()){list.clear();list.add("Дорожки отсутствуют" to {})}
 if(type==C.TRACK_TYPE_VIDEO){
    if(sorted.map{(g,i)->g.getTrackFormat(i).height}.distinct().size<=1){
        list.removeAll{it.first=="Авто"}
        if(sourceLinks().size>1)list.add("Другой источник" to {sourceMenu()})
    }
    (listOf(currentUrl)+alternates+(film?.alternatives?:emptyList())).distinct().filter{it!=currentUrl}.forEach{url->
        if(url.startsWith("https://upload.wikimedia.org/"))list.add(streamName(url)+"  ·  Commons" to {switchTo(url)})
    }
 }
 menu(when(type){C.TRACK_TYPE_VIDEO->if(p.videoSize.height>0)"Сейчас · "+p.videoSize.width+" × "+p.videoSize.height else "Качество видео";C.TRACK_TYPE_AUDIO->"Аудиодорожки";else->"Субтитры"},list)
 }
 private fun sourceLinks()=(listOf(currentUrl)+alternates+listOfNotNull(film?.url)+(film?.alternatives?:emptyList())).distinct().filter{Obsidian.classify(it)>0}
 private fun switchTo(url:String){
    if(url==currentUrl)return
    val p=player?:return
    if(prepared)position=p.currentPosition.coerceAtLeast(0)
    prepared=false
    alternates=sourceLinks().filter{it!=url}.toMutableList()
    clearTarget20();rendered20=false
    currentUrl=url
    handler.removeCallbacks(reconnect)
    p.trackSelectionParameters=p.trackSelectionParameters.buildUpon().clearOverrides().setMinVideoSize(0,0).setMaxVideoSize(Int.MAX_VALUE,Int.MAX_VALUE).build()
    p.setMediaItem(media191(url),position)
    p.prepare()
 }
 private fun sourceMenu(){
    menu("Источники",sourceLinks().map{u->
        val title=(if(u==currentUrl)"✓  " else "")+(Uri.parse(u).host?:"Локальный файл")+"  ·  "+streamName(u)
        title to {switchTo(u)}
    })
 }
 private val options by lazy{getSharedPreferences("player_options",0)}
 private var retryCount=0
 private fun resume23(){
    val p=player?:return
    if(p.playerError?.errorCode !in listOf(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT))return
    handler.removeCallbacks(reconnect)
    if(position>0L&&!p.isCurrentMediaItemLive)p.seekTo(position)
    p.prepare()
 }
 private val reconnect=Runnable{resume23()}
 private val route23 by lazy{Recovery23(this){resume23()}}
 private var normalSpeed:Float?=null
 private fun restoreSpeed(){normalSpeed?.let{player?.setPlaybackSpeed(it)};normalSpeed=null}
 private var sleepAt=0L
 private val sleep=Runnable{
    sleepAt=0L
    cancelNext()
    player?.pause()
    playWhenReady=false
    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    showControls()
 }
 private fun setSleep(minutes:Int){
    handler.removeCallbacks(sleep)
    sleepAt=if(minutes==0)0L else android.os.SystemClock.elapsedRealtime()+minutes*60000L
    if(minutes>0)handler.postDelayed(sleep,minutes*60000L)
    android.widget.Toast.makeText(this,if(minutes==0)"Таймер выключен" else "Пауза через $minutes мин",android.widget.Toast.LENGTH_SHORT).show()
 }
 private lateinit var nextBanner:TextView
 private var queued:Film?=null
 private var seconds=0
 private fun cancelNext(){
    handler.removeCallbacks(advance)
    queued=null
    if(::nextBanner.isInitialized)nextBanner.visibility=View.GONE
 }
 private val advance=object:Runnable{
    override fun run(){
        val next=queued?:return
        if(player?.playbackState!=Player.STATE_ENDED){cancelNext();return}
        if(seconds>0){
            nextBanner.text="Следующая серия через "+seconds+" с   ·   Отмена"
            nextBanner.visibility=View.VISIBLE
            seconds--
            handler.postDelayed(this,1000)
        }else{
            cancelNext()
            startActivity(Intent(this@PlayerActivity,PlayerActivity::class.java).putExtra("id",next.id).putExtra("mood",mood)
                .putExtra("sleepAt",sleepAt).putStringArrayListExtra("alternatives",ArrayList(next.alternatives)))
            finish()
        }
    }
 }
 private fun nextEpisode(current:Film){
    if(!options.getBoolean("next",false))return
    queued=preparedNext23?:nextLocal22(current,local22,true)?:return
    seconds=10
    advance.run()
 }
 private fun subtitles(percent:Int){
    options.edit().putInt("captionScale",percent).apply()
    surface.subtitleView?.apply{
        setApplyEmbeddedFontSizes(false)
        setFractionalTextSize(.0533f*percent/100f)
    }
 }
 private fun moreMenu(){menu("VESPER   /   ECLIPSE",listOf(
    "Качество видео" to {tracksMenu(C.TRACK_TYPE_VIDEO)},
    "Сведения о видео" to {
        player?.let{p->
            val f=p.videoFormat
            val info=listOfNotNull(f?.let{"${it.width} × ${it.height}"},f?.sampleMimeType,f?.codecs,
                f?.frameRate?.takeIf{it>0}?.let{"%.1f кадр/с".format(it)},f?.bitrate?.takeIf{it>0}?.let{"%.1f Мбит/с".format(it/1000000.0)},
                when(f?.colorInfo?.colorTransfer){C.COLOR_TRANSFER_ST2084->"HDR · PQ";C.COLOR_TRANSFER_HLG->"HDR · HLG";else->null},
                "Буфер · "+fmt(p.totalBufferedDuration),if(p.duration>0)"Конец в "+clockAt(System.currentTimeMillis()+((p.duration-p.currentPosition)/p.playbackParameters.speed).toLong())else null)
            AlertDialog.Builder(this).setTitle("ECLIPSE").setMessage(info.joinToString("\n")).setPositiveButton("Готово",null).show()
        };Unit
    },
    "Начать сначала" to {player?.seekTo(0);Unit},
    "Что я пропустил?   −3 мин" to {player?.let{it.seekTo((it.currentPosition-180000).coerceAtLeast(0))};Unit},
    "Антракт" to {menu("Перерыв каждые",listOf(0,15,30,45,60,90).map{m->(if(m==0)"Выключить" else "$m мин") to {rest.choose(m,watched.total)}})},
    ("Таймер сна"+if(sleepAt>0)"  ·  "+((sleepAt-android.os.SystemClock.elapsedRealtime())/60000+1)+" мин" else "") to {
       menu("Приостановить через",listOf(0,15,30,45,60,90).map{m->(if(m==0)"Выключить" else "$m мин") to {setSleep(m)}})
    },
    "Размер субтитров" to {menu("Субтитры",listOf(75,100,125,150,175).map{v->"$v %" to {subtitles(v)}})},
    "Язык озвучки" to {menu("Предпочтительный язык",listOf("ru" to "Русский","en" to "Английский","ja" to "Японский","" to "Системный").map{(code,label)->
         label to {
            options.edit().putString("audio",code).apply()
            player?.let{p->p.trackSelectionParameters=p.trackSelectionParameters.buildUpon().clearOverridesOfType(C.TRACK_TYPE_AUDIO).setPreferredAudioLanguage(code.takeIf{it.isNotBlank()}).build()}
            Unit
         }
    })},
    ("Следующая серия · "+if(options.getBoolean("next",false))"вкл" else "выкл") to {
       options.edit().putBoolean("next",!options.getBoolean("next",false)).apply()
    },
    "Скорость" to {menu("Скорость",listOf(.5f,.75f,1f,1.25f,1.5f,2f).map{s->"${s}×" to {player?.setPlaybackSpeed(s);Unit}})},"Масштаб" to {surface.resizeMode=if(surface.resizeMode==AspectRatioFrameLayout.RESIZE_MODE_FIT)AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT},"Внешний плеер" to {openExternal()},"Картинка в картинке" to {if(Build.VERSION.SDK_INT>=26&&packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE))runCatching{enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16,9)).build())}}))}
 @Suppress("DEPRECATION") private fun immersive(){window.decorView.systemUiVisibility=View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION}
 override fun onWindowFocusChanged(hasFocus:Boolean){super.onWindowFocusChanged(hasFocus);if(hasFocus)immersive()}
 override fun onStart(){super.onStart();if(currentUrl.startsWith("https://"))route23.start();openPlayer()}
 private fun cast14(){
    val f=film?:return
    if(!canSendFile(f.url)||currentUrl!=f.url){Mirror.show(this);return}
    val items=mutableListOf<Pair<String,()->Unit>>()
    if(FileRelayService.sending)items.add("Остановить передачу" to {stopService(Intent(this,FileRelayService::class.java));Unit})
    else items.add("Передать файл · можно погасить экран" to {
        player?.pause();save()
        val svc=Intent(this,FileRelayService::class.java).putExtra("film",f.id).putExtra("pos",position)
        runCatching{if(Build.VERSION.SDK_INT>=26)startForegroundService(svc)else startService(svc)}
            .onFailure{showFailure("Передача недоступна")}.onSuccess{finish()}
        Unit
    })
    items.add("Показ экрана · с разрешения Android" to {Mirror.show(this)})
    menu("RELAY   /   На ТВ",items)
 }
 private fun media191(address:String):MediaItem{
    val resolved=MediaServers.authenticated(this,address)
    val builder=MediaItem.Builder().setUri(Uri.parse(resolved))
    if(resolved.startsWith("https://"))CinemaCatalog.format191(resolved)?.let{builder.setMimeType(it)}
    return builder.build()
 }
 private fun heightKey()=if(isTv)"height.tv" else if(getSystemService(android.net.ConnectivityManager::class.java).isActiveNetworkMetered)"height.metered" else "height.wifi"
 private fun openPlayer(){val f=film?:return;if(player!=null||!::surface.isInitialized)return;prepared=false
 val http=DefaultHttpDataSource.Factory().setUserAgent("VESPER/0.23.0").setConnectTimeoutMs(8000).setReadTimeoutMs(10000).setAllowCrossProtocolRedirects(false)
 val source=incoming
 val factory:androidx.media3.datasource.DataSource.Factory=if(source==null)DefaultDataSource.Factory(this,http)
    else androidx.media3.datasource.DataSource.Factory{RemoteFile(source)}
 val profile=bufferProfile23(currentUrl)
 val buffer=androidx.media3.exoplayer.DefaultLoadControl.Builder()
    .setBufferDurationsMs(profile.min,profile.max,profile.start,profile.resume).build()
 val renderers=androidx.media3.exoplayer.DefaultRenderersFactory(this).setEnableDecoderFallback(true)
 rendered20=false
 val p=ExoPlayer.Builder(this,renderers).setLoadControl(buffer).setMediaSourceFactory(DefaultMediaSourceFactory(factory)).build();player=p;surface.player=p
 p.setVideoChangeFrameRateStrategy(C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_ONLY_IF_SEAMLESS)
 errorText.visibility=View.GONE;errorText.text="Подключаем видео…";errorText.isClickable=false
 val cap=options.getInt(heightKey(),if(isTv)0 else if(heightKey()=="height.metered")720 else 1080)
 if(cap>0)p.trackSelectionParameters=p.trackSelectionParameters.buildUpon().setMaxVideoSize(Int.MAX_VALUE,cap).build()
 options.getString("audio","")?.takeIf{it.isNotBlank()}?.let{lang->
    p.trackSelectionParameters=p.trackSelectionParameters.buildUpon().setPreferredAudioLanguage(lang).build()
 }
 p.addListener(object:Player.Listener{
 override fun onRenderedFirstFrame(){
    if(!rendered20){
        rendered20=true
        Routes20.event(Routes20.network(this@PlayerActivity),Routes20.host(currentUrl),true)
    }
    confirm20()
 }
 override fun onVideoSizeChanged(videoSize:androidx.media3.common.VideoSize){confirm20()}
 override fun onPlaybackStateChanged(state:Int){handler.removeCallbacks(loadMessage);if(state==Player.STATE_READY){retryCount=0;handler.removeCallbacks(timeout);prepared=true;refreshControls();errorText.visibility=View.GONE;library.get(f.id)?.let{if(it.url!=currentUrl)library.upsert(it.copy(url=currentUrl,alternatives=(listOf(it.url)+it.alternatives).distinct().filter{u->u!=currentUrl}))}};if(state==Player.STATE_BUFFERING){handler.removeCallbacks(timeout);handler.postDelayed(timeout,if(!rendered20&&alternates.isNotEmpty())8500L else 22000L);errorText.isClickable=false;handler.postDelayed(loadMessage,850)};if(state==Player.STATE_ENDED){logWatch(false,true);if(session==null)return;position=0;library.updateProgress(f.id,0,p.duration.coerceAtLeast(0));nextEpisode(f)}}
 override fun onIsPlayingChanged(isPlaying:Boolean){logWatch(isPlaying);refreshControls();if(isPlaying){window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);showControls()}}
 override fun onPlayerError(error:PlaybackException){
 if(prepared)position=p.currentPosition.coerceAtLeast(0)
 if(retryCount<(if(alternates.isEmpty())2 else 1)&&error.errorCode in listOf(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT)){
    handler.removeCallbacks(timeout)
    retryCount++
    errorText.text="Восстанавливаем соединение · $retryCount/2"
    errorText.isClickable=false
    errorText.visibility=View.VISIBLE
    handler.postDelayed(reconnect,1500L*retryCount)
    return
 }
 val cause=generateSequence<Throwable>(error){it.cause}.take(8).toList().last();fallbackOrError(error.errorCodeName+"\n"+cause.javaClass.simpleName)}})
 p.setMediaItem(media191(currentUrl));p.seekTo(position);p.playWhenReady=playWhenReady;p.prepare();handler.postDelayed(tick,5000);handler.post(uiTick);showControls()}
 private fun fallbackOrError(message:String){
    Routes20.event(Routes20.network(this),Routes20.host(currentUrl),false)
    clearTarget20();rendered20=false
    handler.removeCallbacks(timeout);val p=player;if(p!=null&&alternates.isNotEmpty()){if(prepared&&p.playbackState!=Player.STATE_IDLE)position=p.currentPosition.coerceAtLeast(0);prepared=false;currentUrl=alternates.removeAt(0);p.trackSelectionParameters=p.trackSelectionParameters.buildUpon().clearOverrides().setMinVideoSize(0,0).setMaxVideoSize(Int.MAX_VALUE,Int.MAX_VALUE).build();errorText.text="Переключаем источник…";errorText.isClickable=false;errorText.visibility=View.VISIBLE;p.setMediaItem(media191(currentUrl));p.seekTo(position);p.prepare()}else showFailure(message)}
 private fun openExternal(){if(incoming!=null)return;try{val uri=Uri.parse(currentUrl);val intent=Intent(Intent.ACTION_VIEW).setDataAndType(uri,"video/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(intent,"Внешний плеер"))}catch(e:Exception){showFailure("Нет совместимого внешнего плеера")}}
 override fun onPictureInPictureModeChanged(inPip:Boolean,newConfig:android.content.res.Configuration){super.onPictureInPictureModeChanged(inPip,newConfig);if(::controls.isInitialized){if(inPip)controls.visibility=View.GONE else showControls()}}
 private fun retry(){val p=player?:return;errorText.text="Повторное подключение…";errorText.isClickable=false;p.prepare();p.playWhenReady=true}
 private fun save(){val p=player?:return;val f=film?:return;if(!prepared||session==null)return;logWatch(p.isPlaying,p.playbackState==Player.STATE_ENDED);position=if(p.playbackState==Player.STATE_ENDED)0 else p.currentPosition.coerceAtLeast(0);if(incoming!=null){incoming?.save(position,p.duration);return};library.updateProgress(f.id,position,if(p.duration==C.TIME_UNSET)0 else p.duration.coerceAtLeast(0))}
 override fun onSaveInstanceState(out:Bundle){save();out.putString("session",session?.uid);out.putLong("sleepAt",sleepAt);out.putLong("pos",position);out.putString("url",currentUrl);out.putStringArrayList("alternates",ArrayList(alternates));out.putBoolean("play",player?.playWhenReady?:playWhenReady);super.onSaveInstanceState(out)}
 override fun onDestroy(){incoming?.close();rest.close();handler.removeCallbacksAndMessages(null);super.onDestroy()}
 private fun remote13(k:String){
    val p=player?:return
    when(k){
        "quality"->tracksMenu(C.TRACK_TYPE_VIDEO)
        "subs"->tracksMenu(C.TRACK_TYPE_TEXT)
        "louder","quieter"->volume18(this,k)
        "audio"->tracksMenu(C.TRACK_TYPE_AUDIO)
        "source"->sourceMenu()
        "toggle","ok"->if(p.isPlaying)p.pause() else p.play()
        "back"->finish()
        "left","right"->p.seekTo((p.currentPosition+if(k=="left")-10000 else 10000).coerceAtLeast(0))
    }
    showControls()
 }
 override fun onResume(){
        if(!isTv&&intent.getBooleanExtra("mirror14",false)){
            intent.removeExtra("mirror14")
            window.decorView.postDelayed({if(!isFinishing&&!isDestroyed&&hasWindowFocus())cast14()},700)
        }
        super.onResume();if(isTv)Link.player=::remote13 else Mirror.command=::remote13}
 override fun dispatchKeyEvent(e:android.view.KeyEvent):Boolean{
    if(isTv&&keys21.series&&e.keyCode in listOf(166,167)){
        if(e.action==0&&e.repeatCount==0)film?.let{f->
            nextLocal22(f,local22,e.keyCode==166)?.let(::openLocal22)?:android.widget.Toast.makeText(this,"Серия недоступна",0).show()
        }
        return true
    }
    if(isTv&&queued!=null&&e.keyCode==4){if(e.action==0)cancelNext();return true}
    if(isTv&&e.action==0&&keys21.key(e.keyCode,e.repeatCount>0,::deckAction)){
        if(activeMenu==null)showControls()
        return true
    }
    if(isTv&&e.keyCode in listOf(19,20,82)){
        if(e.action==0&&e.repeatCount==0)when(e.keyCode){19->moreMenu();20->sourceMenu();else->tracksMenu(C.TRACK_TYPE_VIDEO)}
        return true
    }
    if(isTv&&e.keyCode in listOf(21,22,23,66,85)){
        if(e.action==0&&(e.repeatCount==0||e.keyCode in 21..22))remote13(when(e.keyCode){21->"left";22->"right";else->"toggle"})
        return true
    }
    return super.dispatchKeyEvent(e)
 }
 override fun onPause(){if(isTv){Link.player=null;Now15.label=""} else {Mirror.command=null;if(Mirror.live)Mirror.stop(this)};save();super.onPause()}
 override fun onStop(){route23.stop();if(::controls.isInitialized)controls.animate().cancel();clearTarget20();restoreSpeed();cancelNext();handler.removeCallbacks(reconnect);handler.removeCallbacks(timeout);handler.removeCallbacks(tick);handler.removeCallbacks(uiTick);handler.removeCallbacks(hideControls);activeMenu?.dismiss();handler.removeCallbacks(loadMessage);save();logWatch(false);player?.let{playWhenReady=it.playWhenReady;surface.player=null;it.release()};player=null;super.onStop()}

    @Deprecated("Compatibility with Activity and ComponentActivity")
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
        if(requestCode==1401)Mirror.grant(this,resultCode,data)else super.onActivityResult(requestCode,resultCode,data)
    }
    @Deprecated("Compatibility with Activity and ComponentActivity")
    override fun onRequestPermissionsResult(code:Int,permissions:Array<String>,results:IntArray){
        if(code==1402)Mirror.permission(this)else super.onRequestPermissionsResult(code,permissions,results)
    }
}
