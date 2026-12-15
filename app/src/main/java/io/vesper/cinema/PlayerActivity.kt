package io.vesper.cinema
import android.app.Activity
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
class PlayerActivity:Activity(){
 private lateinit var library:Library
 private lateinit var surface:PlayerView
 private lateinit var errorText:TextView
 private var player:ExoPlayer?=null
 private var film:Film?=null
 private var position=0L
 private var playWhenReady=true
 private var prepared=false
 private var alternates=mutableListOf<String>()
 private var currentUrl=""
 private lateinit var topBar:LinearLayout
 private lateinit var controls:FrameLayout
 private lateinit var playButton:TextView
 private lateinit var time:TextView
 private lateinit var seek:SeekBar
 private lateinit var quality:TextView
 private var dragging=false
 private var activeMenu:Dialog?=null
 private val hideControls=Runnable{if(::controls.isInitialized&&player?.isPlaying==true&&activeMenu==null)controls.visibility=View.GONE}
 private val uiTick=object:Runnable{override fun run(){refreshControls();if(player!=null)handler.postDelayed(this,350)}}
 private fun dp(v:Int)=(v*resources.displayMetrics.density+.5f).toInt()
 private fun glass()=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(0xE626303F.toInt(),0xE010131A.toInt())).apply{cornerRadius=dp(32).toFloat();setStroke(dp(1),0x554F6688)}
 private val handler=Handler(Looper.getMainLooper())
 private val timeout=Runnable { val p=player; if(p!=null&&p.playbackState==Player.STATE_BUFFERING){if(prepared)position=p.currentPosition.coerceAtLeast(0);p.stop();fallbackOrError("Источник не ответил вовремя (25 сек.)")} }
 private fun showFailure(message:String){handler.removeCallbacks(timeout);val host=Uri.parse(currentUrl).host.orEmpty();errorText.text=message+"\n"+host+"\n"+NetworkStatus.describe(this)+"\nНажми для повтора";errorText.isClickable=true;errorText.visibility=View.VISIBLE}
 private val tick=object:Runnable{override fun run(){save();if(player!=null)handler.postDelayed(this,5000)}}
 override fun onCreate(state:Bundle?){
 super.onCreate(state);library=Library(this);film=intent.getStringExtra("id")?.let(library::get);val f=film
 if(f==null||Obsidian.classify(f.url)==0){finish();return}
 currentUrl=state?.getString("url")?:f.url
 alternates=(state?.getStringArrayList("alternates")?:intent.getStringArrayListExtra("alternatives")?:arrayListOf()).filter{Obsidian.classify(it)==1&&it!=currentUrl}.distinct().take(4).toMutableList()
 position=state?.getLong("pos")?:if(intent.getBooleanExtra("restart",false))0 else f.position
 playWhenReady=state?.getBoolean("play",true)?:true
 window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);immersive()
 val root=FrameLayout(this).apply{setBackgroundColor(Color.BLACK)}
 surface=PlayerView(this).apply{setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING);controllerShowTimeoutMs=3500;useController=false}
 root.addView(surface,FrameLayout.LayoutParams(-1,-1))
 errorText=TextView(this).apply{textSize=16f;setTextColor(Color.WHITE);gravity=Gravity.CENTER;setPadding(32,32,32,32);setBackgroundColor(0xE0101116.toInt());visibility=View.GONE;setOnClickListener{retry()}}
 root.addView(errorText,FrameLayout.LayoutParams(-1,-2,Gravity.CENTER))
 controls=FrameLayout(this)
 controls.setOnClickListener{toggleControls()}
 root.addView(controls,FrameLayout.LayoutParams(-1,-1))
 fun row()=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
 topBar=row().apply{background=glass();setPadding(dp(6),0,dp(6),0)}
 topBar.addView(action("‹"){finish()})
 topBar.addView(TextView(this).apply{text=f.title;setTextColor(Color.WHITE);textSize=16f;maxLines=1;ellipsize=android.text.TextUtils.TruncateAt.END},LinearLayout.LayoutParams(0,-2,1f))
 topBar.addView(action("···"){moreMenu()})
 controls.addView(topBar,FrameLayout.LayoutParams(-1,-2,Gravity.TOP).apply{setMargins(dp(24),dp(12),dp(24),0)})
 val center=row().apply{gravity=Gravity.CENTER}
 center.addView(action("−10"){player?.let{it.seekTo((it.currentPosition-10000).coerceAtLeast(0))};showControls()})
 playButton=action("Ⅱ"){player?.let{if(it.isPlaying)it.pause()else it.play()};refreshControls();showControls()}.apply{textSize=29f;background=glass();minWidth=dp(66)}
 center.addView(playButton,LinearLayout.LayoutParams(dp(66),dp(60)).apply{setMargins(dp(20),0,dp(20),0)})
 center.addView(action("+10"){player?.let{it.seekTo(if(it.duration>0)(it.currentPosition+10000).coerceAtMost(it.duration)else it.currentPosition+10000)};showControls()})
 controls.addView(center,FrameLayout.LayoutParams(-2,-2,Gravity.CENTER))
 val lower=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;background=glass();setPadding(dp(14),dp(5),dp(14),dp(5))}
 seek=SeekBar(this).apply{max=1000;progressTintList=android.content.res.ColorStateList.valueOf(0xFFB8C7EE.toInt());thumbTintList=progressTintList;setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{override fun onStartTrackingTouch(s:SeekBar){dragging=true;handler.removeCallbacks(hideControls)};override fun onStopTrackingTouch(s:SeekBar){player?.let{if(it.duration>0)it.seekTo(it.duration*s.progress/1000)};dragging=false;showControls()};override fun onProgressChanged(s:SeekBar,progress:Int,fromUser:Boolean){if(fromUser)player?.let{if(it.duration>0)time.text=fmt(it.duration*progress/1000)+" / "+fmt(it.duration)}}})}
 lower.addView(seek,LinearLayout.LayoutParams(-1,dp(30)))
 val tools=row()
 time=TextView(this).apply{setTextColor(Color.WHITE);textSize=12f;text="00:00 / 00:00"}
 tools.addView(time,LinearLayout.LayoutParams(0,-2,1f))
 quality=action("Авто"){tracksMenu(C.TRACK_TYPE_VIDEO)}
 tools.addView(quality)
 tools.addView(action("Звук"){tracksMenu(C.TRACK_TYPE_AUDIO)})
 tools.addView(action("Субтитры"){tracksMenu(C.TRACK_TYPE_TEXT)})
 tools.addView(action("Источник"){sourceMenu()})
 lower.addView(tools)
 controls.addView(lower,FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM).apply{setMargins(dp(24),0,dp(24),dp(12))})
 root.setOnClickListener{toggleControls()};surface.setOnClickListener{toggleControls()}
 errorText.background=glass();errorText.bringToFront()
 setContentView(root)
 }
 private fun action(title:String,fn:()->Unit)=TextView(this).apply{text=title;textSize=14f;setTextColor(0xFFF2F4F8.toInt());gravity=Gravity.CENTER;minHeight=dp(42);setPadding(dp(10),0,dp(10),0);isFocusable=true;setOnClickListener{fn()}}
 private fun fmt(ms:Long):String{val sec=ms.coerceAtLeast(0)/1000;return if(sec>=3600)String.format(java.util.Locale.US,"%d:%02d:%02d",sec/3600,sec%3600/60,sec%60)else String.format(java.util.Locale.US,"%02d:%02d",sec/60,sec%60)}
 private fun refreshControls(){val p=player?:return;if(!::seek.isInitialized)return;playButton.text=if(p.isPlaying)"Ⅱ" else "▶";val d=p.duration;seek.isEnabled=d>0&&p.isCurrentMediaItemSeekable;if(!dragging){seek.progress=if(d>0)(p.currentPosition*1000/d).coerceIn(0,1000).toInt()else 0;time.text=fmt(p.currentPosition)+" / "+if(d>0)fmt(d)else "—"};val h=p.videoFormat?.height?:0;quality.text=if(h>0)"${h}p" else "Качество"}
 private fun showControls(){if(!::controls.isInitialized)return;if(Build.VERSION.SDK_INT>=26&&isInPictureInPictureMode)return;controls.visibility=View.VISIBLE;handler.removeCallbacks(hideControls);handler.postDelayed(hideControls,4000)}
 private fun toggleControls(){if(controls.visibility==View.VISIBLE){handler.removeCallbacks(hideControls);controls.visibility=View.GONE}else showControls()}
 private fun menu(title:String,choices:List<Pair<String,()->Unit>>){activeMenu?.dismiss();handler.removeCallbacks(hideControls);val d=Dialog(this);activeMenu=d
 val body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;background=glass();setPadding(dp(18),dp(12),dp(18),dp(12))}
 body.addView(TextView(this).apply{text=title;textSize=20f;setTextColor(Color.WHITE);setPadding(dp(8),dp(6),0,dp(8))})
 val scroll=android.widget.ScrollView(this);val list=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
 choices.forEach{(label,fn)->list.addView(action(label){d.dismiss();fn()}.apply{gravity=Gravity.CENTER_VERTICAL})};scroll.addView(list)
 body.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
 body.addView(action("Закрыть"){d.dismiss()})
 d.setContentView(body);d.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT));d.setOnDismissListener{activeMenu=null;showControls()};d.show();d.window?.setLayout(dp(340).coerceAtMost(resources.displayMetrics.widthPixels-dp(24)),(resources.displayMetrics.heightPixels*.88f).toInt())
 }
 private fun tracksMenu(type:Int){val p=player?:return
 val list=mutableListOf<Pair<String,()->Unit>>()
 val reset={p.trackSelectionParameters=p.trackSelectionParameters.buildUpon().clearOverridesOfType(type).setTrackTypeDisabled(type,false).build()}
 list.add("Авто" to reset)
 if(type==C.TRACK_TYPE_TEXT)list.add("Выключить" to {p.trackSelectionParameters=p.trackSelectionParameters.buildUpon().clearOverridesOfType(type).setTrackTypeDisabled(type,true).build()})
 val options=p.currentTracks.groups.filter{it.type==type}.flatMap{g->(0 until g.length).filter{g.isTrackSupported(it)}.map{i->g to i}}
 val sorted=if(type==C.TRACK_TYPE_VIDEO)options.sortedByDescending{(g,i)->g.getTrackFormat(i).height}else options
 sorted.forEach{(g,i)->val f=g.getTrackFormat(i);val label=when(type){C.TRACK_TYPE_VIDEO->listOf(if(f.height>0)"${f.height}p" else "Видео",if(f.bitrate>0)"%.1f Мбит/с".format(f.bitrate/1000000.0)else "").filter{it.isNotBlank()}.joinToString(" · ");else->listOf(f.label.orEmpty(),f.language.orEmpty(),if(type==C.TRACK_TYPE_AUDIO&&f.channelCount>0)"${f.channelCount} ch" else "").filter{it.isNotBlank()}.joinToString(" · ").ifBlank{"Дорожка "+(i+1)}}
 list.add((if(g.isTrackSelected(i))"✓  " else "")+label to {p.trackSelectionParameters=p.trackSelectionParameters.buildUpon().setTrackTypeDisabled(type,false).setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup,i)).build()})
 }
 if(sorted.isEmpty())list.add("Нет дополнительных дорожек" to {})
 menu(when(type){C.TRACK_TYPE_VIDEO->"Качество видео";C.TRACK_TYPE_AUDIO->"Аудиодорожки";else->"Субтитры"},list)
 }
 private fun sourceMenu(){val links=(listOf(currentUrl)+alternates+(film?.alternatives?:emptyList())).distinct().filter{Obsidian.classify(it)>0};menu("Источники",links.mapIndexed{i,u->(if(u==currentUrl)"✓ " else "")+"${i+1}. "+(Uri.parse(u).host?:"Локальный файл") to {if(u!=currentUrl){val old=currentUrl;val p=player;if(p!=null){position=p.currentPosition.coerceAtLeast(0);prepared=false;currentUrl=u;alternates=(links.filter{it!=u}).toMutableList();p.trackSelectionParameters=p.trackSelectionParameters.buildUpon().clearOverrides().build();p.setMediaItem(MediaItem.fromUri(Uri.parse(u)));p.seekTo(position);p.prepare();p.playWhenReady=true}}}})}
 private fun moreMenu(){menu("OBSIDIAN CINEMA",listOf("Скорость" to {menu("Скорость",listOf(.5f,.75f,1f,1.25f,1.5f,2f).map{s->"${s}×" to {player?.setPlaybackSpeed(s);Unit}})},"Масштаб" to {surface.resizeMode=if(surface.resizeMode==AspectRatioFrameLayout.RESIZE_MODE_FIT)AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT},"Внешний плеер" to {openExternal()},"Картинка в картинке" to {if(Build.VERSION.SDK_INT>=26&&packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE))runCatching{enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16,9)).build())}}))}
 @Suppress("DEPRECATION") private fun immersive(){window.decorView.systemUiVisibility=View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION}
 override fun onWindowFocusChanged(hasFocus:Boolean){super.onWindowFocusChanged(hasFocus);if(hasFocus)immersive()}
 override fun onStart(){super.onStart();openPlayer()}
 private fun openPlayer(){val f=film?:return;if(player!=null||!::surface.isInitialized)return;prepared=false
 val http=DefaultHttpDataSource.Factory().setUserAgent("VESPER/0.4").setConnectTimeoutMs(8000).setReadTimeoutMs(10000).setAllowCrossProtocolRedirects(false)
 val factory=DefaultDataSource.Factory(this,http)
 val p=ExoPlayer.Builder(this).setMediaSourceFactory(DefaultMediaSourceFactory(factory)).build();player=p;surface.player=p;errorText.visibility=View.VISIBLE;errorText.text="Подключаем видео…";errorText.isClickable=false
 p.addListener(object:Player.Listener{override fun onPlaybackStateChanged(state:Int){if(state==Player.STATE_READY){handler.removeCallbacks(timeout);prepared=true;refreshControls();errorText.visibility=View.GONE;library.get(f.id)?.let{if(it.url!=currentUrl)library.upsert(it.copy(url=currentUrl))}};if(state==Player.STATE_BUFFERING){handler.removeCallbacks(timeout);handler.postDelayed(timeout,25000);errorText.text="Буферизация…\n"+(Uri.parse(currentUrl).host?:"Локальный файл");errorText.isClickable=false;errorText.visibility=View.VISIBLE};if(state==Player.STATE_ENDED){position=0;library.updateProgress(f.id,0,p.duration.coerceAtLeast(0))}}
 override fun onIsPlayingChanged(isPlaying:Boolean){refreshControls();if(isPlaying)showControls()}
 override fun onPlayerError(error:PlaybackException){val cause=generateSequence<Throwable>(error){it.cause}.take(8).toList().last();fallbackOrError(error.errorCodeName+"\n"+cause.javaClass.simpleName)}})
 p.setMediaItem(MediaItem.fromUri(Uri.parse(currentUrl)));p.seekTo(position);p.playWhenReady=playWhenReady;p.prepare();handler.postDelayed(tick,5000);handler.post(uiTick);showControls()}
 private fun fallbackOrError(message:String){handler.removeCallbacks(timeout);val p=player;if(p!=null&&alternates.isNotEmpty()){if(prepared&&p.playbackState!=Player.STATE_IDLE)position=p.currentPosition.coerceAtLeast(0);prepared=false;currentUrl=alternates.removeAt(0);errorText.text="Переключаем источник…";errorText.isClickable=false;errorText.visibility=View.VISIBLE;p.setMediaItem(MediaItem.fromUri(Uri.parse(currentUrl)));p.seekTo(position);p.prepare();p.playWhenReady=true}else showFailure(message)}
 private fun openExternal(){try{val uri=Uri.parse(currentUrl);val intent=Intent(Intent.ACTION_VIEW).setDataAndType(uri,"video/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(intent,"Внешний плеер"))}catch(e:Exception){showFailure("Нет совместимого внешнего плеера")}}
 override fun onPictureInPictureModeChanged(inPip:Boolean,newConfig:android.content.res.Configuration){super.onPictureInPictureModeChanged(inPip,newConfig);if(::controls.isInitialized){if(inPip)controls.visibility=View.GONE else showControls()}}
 private fun retry(){val p=player?:return;errorText.text="Повторное подключение…";errorText.isClickable=false;p.prepare();p.playWhenReady=true}
 private fun save(){val p=player?:return;val f=film?:return;if(!prepared)return;position=if(p.playbackState==Player.STATE_ENDED)0 else p.currentPosition.coerceAtLeast(0);library.updateProgress(f.id,position,if(p.duration==C.TIME_UNSET)0 else p.duration.coerceAtLeast(0))}
 override fun onSaveInstanceState(out:Bundle){save();out.putLong("pos",position);out.putString("url",currentUrl);out.putStringArrayList("alternates",ArrayList(alternates));out.putBoolean("play",player?.playWhenReady?:playWhenReady);super.onSaveInstanceState(out)}
 override fun onStop(){handler.removeCallbacks(timeout);handler.removeCallbacks(tick);handler.removeCallbacks(uiTick);handler.removeCallbacks(hideControls);activeMenu?.dismiss();save();player?.let{playWhenReady=it.playWhenReady;surface.player=null;it.release()};player=null;super.onStop()}
}