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
 private fun dp(v:Int)=(v*resources.displayMetrics.density+.5f).toInt()
 private fun glass()=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(0xE626303F.toInt(),0xE010131A.toInt())).apply{cornerRadius=dp(16).toFloat();setStroke(dp(1),0x554F6688)}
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
 surface=PlayerView(this).apply{setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING);controllerShowTimeoutMs=3500;useController=true;setShowSubtitleButton(true)}
 root.addView(surface,FrameLayout.LayoutParams(-1,-1))
 errorText=TextView(this).apply{textSize=16f;setTextColor(Color.WHITE);gravity=Gravity.CENTER;setPadding(32,32,32,32);setBackgroundColor(0xE0101116.toInt());visibility=View.GONE;setOnClickListener{retry()}}
 root.addView(errorText,FrameLayout.LayoutParams(-1,-2,Gravity.CENTER))
 topBar=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;background=glass();setPadding(dp(6),dp(2),dp(6),dp(2))}
 fun action(title:String,fn:()->Unit)=TextView(this).apply{text=title;textSize=14f;setTextColor(0xFFF2F4F8.toInt());gravity=Gravity.CENTER;minHeight=dp(44);setPadding(dp(12),0,dp(12),0);setOnClickListener{fn()}}
 topBar.addView(action("‹"){finish()})
 topBar.addView(TextView(this).apply{text=f.title;setTextColor(Color.WHITE);textSize=16f;maxLines=1;ellipsize=android.text.TextUtils.TruncateAt.END},LinearLayout.LayoutParams(0,-2,1f))
 topBar.addView(action("Скорость"){val speeds=floatArrayOf(.5f,.75f,1f,1.25f,1.5f,2f);AlertDialog.Builder(this).setTitle("Скорость").setItems(speeds.map{it.toString()+"×"}.toTypedArray()){_,i->player?.setPlaybackSpeed(speeds[i])}.show()})
 if(Build.VERSION.SDK_INT>=26&&packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE))topBar.addView(action("PiP"){runCatching{enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16,9)).build())}})
 topBar.addView(action("Внешний"){openExternal()})
 root.addView(topBar,FrameLayout.LayoutParams(-1,-2,Gravity.TOP).apply{setMargins(dp(20),dp(12),dp(20),0)})
 surface.setControllerVisibilityListener(PlayerView.ControllerVisibilityListener{visibility->topBar.visibility=if(Build.VERSION.SDK_INT>=26&&isInPictureInPictureMode)View.GONE else visibility})
 errorText.background=glass()
 setContentView(root)
 }
 @Suppress("DEPRECATION") private fun immersive(){window.decorView.systemUiVisibility=View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION}
 override fun onWindowFocusChanged(hasFocus:Boolean){super.onWindowFocusChanged(hasFocus);if(hasFocus)immersive()}
 override fun onStart(){super.onStart();openPlayer()}
 private fun openPlayer(){val f=film?:return;if(player!=null||!::surface.isInitialized)return;prepared=false
 val http=DefaultHttpDataSource.Factory().setUserAgent("VESPER/0.4").setConnectTimeoutMs(8000).setReadTimeoutMs(10000).setAllowCrossProtocolRedirects(false)
 val factory=DefaultDataSource.Factory(this,http)
 val p=ExoPlayer.Builder(this).setMediaSourceFactory(DefaultMediaSourceFactory(factory)).build();player=p;surface.player=p;errorText.visibility=View.VISIBLE;errorText.text="Подключаем видео…";errorText.isClickable=false
 p.addListener(object:Player.Listener{override fun onPlaybackStateChanged(state:Int){if(state==Player.STATE_READY){handler.removeCallbacks(timeout);prepared=true;errorText.visibility=View.GONE;library.get(f.id)?.let{if(it.url!=currentUrl)library.upsert(it.copy(url=currentUrl))}};if(state==Player.STATE_BUFFERING){handler.removeCallbacks(timeout);handler.postDelayed(timeout,25000);errorText.text="Буферизация…\n"+(Uri.parse(currentUrl).host?:"Локальный файл");errorText.isClickable=false;errorText.visibility=View.VISIBLE};if(state==Player.STATE_ENDED){position=0;library.updateProgress(f.id,0,p.duration.coerceAtLeast(0))}}
 override fun onPlayerError(error:PlaybackException){val cause=generateSequence<Throwable>(error){it.cause}.take(8).toList().last();fallbackOrError(error.errorCodeName+"\n"+cause.javaClass.simpleName)}})
 p.setMediaItem(MediaItem.fromUri(Uri.parse(currentUrl)));p.seekTo(position);p.playWhenReady=playWhenReady;p.prepare();handler.postDelayed(tick,5000)}
 private fun fallbackOrError(message:String){handler.removeCallbacks(timeout);val p=player;if(p!=null&&alternates.isNotEmpty()){if(prepared&&p.playbackState!=Player.STATE_IDLE)position=p.currentPosition.coerceAtLeast(0);prepared=false;currentUrl=alternates.removeAt(0);errorText.text="Переключаем источник…";errorText.isClickable=false;errorText.visibility=View.VISIBLE;p.setMediaItem(MediaItem.fromUri(Uri.parse(currentUrl)));p.seekTo(position);p.prepare();p.playWhenReady=true}else showFailure(message)}
 private fun openExternal(){try{val uri=Uri.parse(currentUrl);val intent=Intent(Intent.ACTION_VIEW).setDataAndType(uri,"video/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(intent,"Внешний плеер"))}catch(e:Exception){showFailure("Нет совместимого внешнего плеера")}}
 override fun onPictureInPictureModeChanged(inPip:Boolean,newConfig:android.content.res.Configuration){super.onPictureInPictureModeChanged(inPip,newConfig);if(inPip){surface.hideController();topBar.visibility=View.GONE}else surface.showController()}
 private fun retry(){val p=player?:return;errorText.text="Повторное подключение…";errorText.isClickable=false;p.prepare();p.playWhenReady=true}
 private fun save(){val p=player?:return;val f=film?:return;if(!prepared)return;position=if(p.playbackState==Player.STATE_ENDED)0 else p.currentPosition.coerceAtLeast(0);library.updateProgress(f.id,position,if(p.duration==C.TIME_UNSET)0 else p.duration.coerceAtLeast(0))}
 override fun onSaveInstanceState(out:Bundle){save();out.putLong("pos",position);out.putString("url",currentUrl);out.putStringArrayList("alternates",ArrayList(alternates));out.putBoolean("play",player?.playWhenReady?:playWhenReady);super.onSaveInstanceState(out)}
 override fun onStop(){handler.removeCallbacks(timeout);handler.removeCallbacks(tick);save();player?.let{playWhenReady=it.playWhenReady;surface.player=null;it.release()};player=null;super.onStop()}
}