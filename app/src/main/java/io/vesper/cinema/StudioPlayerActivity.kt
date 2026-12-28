package io.vesper.cinema

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.webkit.*
import android.widget.*

internal fun officialEmbed(url:String)=listOf(
    """https://rutube\.ru/play/embed/[a-f0-9]{32}/?""",
    """https://vk\.com/video_ext\.php\?oid=-?\d+&id=\d+""",
    """https://www\.youtube\.com/embed/[\w-]{11}""",
    """https://player\.vimeo\.com/video/[1-9]\d{1,11}""",
    """https://ok\.ru/videoembed/[1-9]\d{2,18}""",
    """https://kinescope\.io/embed/[a-zA-Z0-9]{20,24}""",
    """https://www\.dailymotion\.com/embed/video/[a-zA-Z0-9]{5,14}"""
).any{Regex(it).matches(url)}

// The official frame stays in control. No JS bridge, media extraction or
// fabricated native progress for visits to another player's page.
class StudioPlayerActivity:Activity(){
 override fun onUserInteraction(){super.onUserInteraction();Continuum23.pulse(this)}
    private var web:WebView?=null
    private var overlay:View?=null
    private var callback:WebChromeClient.CustomViewCallback?=null
    private fun leaveFullscreen(){
        overlay?.let{(it.parent as? FrameLayout)?.removeView(it)}
        overlay=null
        callback?.onCustomViewHidden()
        callback=null
    }
    override fun onBackPressed(){if(overlay!=null)leaveFullscreen() else finish()}
    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        val frame=intent.getStringExtra("embed").orEmpty()
        if(!officialEmbed(frame)){finish();return}
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.statusBarColor=Color.BLACK
        window.navigationBarColor=Color.BLACK
        val root=FrameLayout(this)
        val body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(Color.BLACK)}
        root.addView(body,FrameLayout.LayoutParams(-1,-1))
        val row=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL}
        fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
        fun label(value:String)=TextView(this).apply{
            setTextColor(Color.WHITE);text=value;textSize=14f;gravity=Gravity.CENTER_VERTICAL
            maxLines=1;ellipsize=android.text.TextUtils.TruncateAt.END;setPadding(dp(13),0,dp(13),0);minHeight=dp(46)
        }
        row.addView(label("‹   Назад").apply{setOnClickListener{finish()}})
        row.addView(label(intent.getStringExtra("title").orEmpty()+"   ·   "+intent.getStringExtra("service").orEmpty()),LinearLayout.LayoutParams(0,-2,1f))
        row.addView(label("На сайте  ↗").apply{
            setTextColor(Color.WHITE)
            setOnClickListener{
                val external=intent.getStringExtra("external").orEmpty()
                if(Obsidian.classify(external)==1)runCatching{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(external)))}.onFailure{
                    Toast.makeText(this@StudioPlayerActivity,"Нет приложения для ссылки",Toast.LENGTH_SHORT).show()
                }
            }
        })
        body.addView(row)
        setContentView(root)
        val browser=runCatching{WebView(this)}.getOrNull()
        if(browser==null){body.addView(label("WebView недоступен. Открой фильм на сайте."));return}
        web=browser
        body.addView(browser,LinearLayout.LayoutParams(-1,0,1f))
        browser.setBackgroundColor(Color.BLACK)
        with(browser.settings){
            allowFileAccess=false
            allowContentAccess=false
            mixedContentMode=WebSettings.MIXED_CONTENT_NEVER_ALLOW
            javaScriptEnabled=true
            javaScriptCanOpenWindowsAutomatically=false
            domStorageEnabled=true
            mediaPlaybackRequiresUserGesture=true
        }
        browser.webViewClient=object:WebViewClient(){
            override fun shouldOverrideUrlLoading(view:WebView,request:WebResourceRequest)=
                request.isForMainFrame||request.url.scheme!="https"
        }
        browser.webChromeClient=object:WebChromeClient(){
            override fun onShowCustomView(view:View,cb:CustomViewCallback){
                if(overlay!=null){cb.onCustomViewHidden();return}
                overlay=view;callback=cb
                root.addView(view,FrameLayout.LayoutParams(-1,-1))
            }
            override fun onHideCustomView(){leaveFullscreen()}
        }
        val html="""<!doctype html><meta name="viewport" content="width=device-width,initial-scale=1">
           <style>body{margin:0;background:#000}iframe{position:absolute;width:100%;height:100%;border:0}</style>
           <iframe src="${frame.replace("&","&amp;")}" allow="fullscreen; encrypted-media; picture-in-picture" allowfullscreen></iframe>"""
        browser.loadDataWithBaseURL("https://"+packageName+"/",html,"text/html","UTF-8",null)
    }
    override fun onPause(){web?.onPause();super.onPause()}
    override fun onResume(){super.onResume();web?.onResume()}
    override fun onDestroy(){
        leaveFullscreen()
        web?.let{(it.parent as? LinearLayout)?.removeView(it);it.destroy()}
        web=null
        super.onDestroy()
    }
}
