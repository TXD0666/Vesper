package io.vesper.cinema
import android.content.Context
import android.webkit.*
import java.io.ByteArrayInputStream

internal object Shield{
    val targets=setOf("doubleclick.net","googleadservices.com","googlesyndication.com","adfox.ru","adfox.yandex.ru","an.yandex.ru","yandexadexchange.net","adriver.ru","ad.mail.ru","adsterra.com","popads.net","popcash.net","propellerads.com","onclickads.net","ads.betweendigital.com","ads.betweendigital.ru","ads.adfox.ru","ads.adlook.me","adskeeper.com","adsrvr.org","adform.net","trafficjunky.net","advmusic.com","ads.adverticum.net","adservice.google.com","ads.pubmatic.com","mgid.com","moatads.com","banners.adfox.ru","ad.gnezdo.ru","adclick.g.doubleclick.net","mc.yandex.ru","top-fwz1.mail.ru","google-analytics.com")
    fun blocked(host:String):Boolean{
        val value=host.lowercase().trimEnd('.')
        return targets.any{it==value||value.endsWith("."+it)}
    }
    fun enabled(c:Context,key:String):Boolean{
        val p=c.getSharedPreferences("eclipse",0)
        return p.getBoolean("shield",true)&&p.getBoolean("shield."+key,true)
    }
    val count=java.util.concurrent.atomic.AtomicInteger()
    fun intercept(c:Context,key:String,r:WebResourceRequest):WebResourceResponse?{
        if(r.isForMainFrame||!blocked(r.url.host.orEmpty())||!enabled(c,key))return null
        count.incrementAndGet()
        return WebResourceResponse("text/plain","utf-8",204,"No Content",emptyMap(),ByteArrayInputStream(byteArrayOf()))
    }
    val script="""
    (function(){
      function check(d,depth){
        if(!d)return;
        if(!d.getElementById('vesper-shield')&&d.head){
           var s=d.createElement('style');s.id='vesper-shield';
           s.textContent='ins.adsbygoogle,[id^="yandex_rtb_"],.ad-banner,.ads-banner,.adfox,.adv-block,.adsbygoogle,.popup-ad{display:none!important}';
           d.head.appendChild(s)
        }
        var el=d.querySelectorAll('button,[role=button],.vjs-skip-button,.vast-skip-button,.ima-skip-button,.skip-ad,.jw-skip');
        for(var i=0;i<el.length;i++){
          var b=el[i], label=(b.innerText||b.getAttribute('aria-label')||'').trim();
          if(!b.disabled&&b.offsetWidth&&b.offsetHeight&&!b.closest('a,form,[aria-disabled=true]')&&
              /^(пропустить( рекламу)?|skip ad|skip ads)$/i.test(label)&&!b.dataset.vSkipped){
             b.dataset.vSkipped='yes';b.click();break
          }
        }
        if(depth<2)Array.from(d.querySelectorAll('iframe')).slice(0,8).forEach(function(f){try{check(f.contentDocument,depth+1)}catch(e){}});
      }
      check(document,0);
    })()
    """.trimIndent()
}
