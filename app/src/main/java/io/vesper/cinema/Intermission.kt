package io.vesper.cinema

import android.app.Activity
import android.view.Gravity
import android.widget.*
import android.graphics.Color
import android.os.SystemClock
import android.os.CountDownTimer

internal class Intermission(private val host:Activity){
    private val settings=host.getSharedPreferences("eclipse",0)
    var minutes=settings.getInt("break",0)
        private set
    private var mark=0L
    private var dialog:android.app.Dialog?=null
    fun choose(m:Int,watched:Long){
        minutes=m
        settings.edit().putInt("break",m).apply()
        mark=watched
    }
    fun check(watched:Long,pause:()->Unit,play:()->Unit){
        if(mark>watched)mark=0
        if(minutes<=0||watched-mark<minutes*60000L||host.isFinishing||host.isDestroyed||dialog!=null)return
        if(android.os.Build.VERSION.SDK_INT>=26&&host.isInPictureInPictureMode)return
        mark=watched
        pause()
        val d=android.app.Dialog(host)
        dialog=d
        val col=LinearLayout(host).apply{orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER;setBackgroundColor(Color.BLACK)}
        fun line(t:String,size:Float)=TextView(host).apply{
            text=t;textSize=size;gravity=Gravity.CENTER;setPadding(24,16,24,16)
            setTextColor(if(size>18f)Color.WHITE else 0xffd5bbff.toInt());col.addView(this)
        }
        line("V E S P E R    /    А Н Т Р А К Т",14f)
        val counter=line("10:00",42f)
        line("Время отдохнуть и попить воды",16f)
        val resume=line("▶   Продолжить",18f)
        resume.setOnClickListener{d.dismiss();play()}
        val timer=object:CountDownTimer(600000,1000){
            override fun onTick(ms:Long){counter.text=displayTime(ms+999)}
            override fun onFinish(){counter.text="Перерыв окончен"}
        }
        d.setContentView(col);d.setOnDismissListener{timer.cancel();dialog=null}
        d.show();d.window?.setLayout(-1,-1);timer.start()
    }
    fun close(){dialog?.dismiss()}
}
