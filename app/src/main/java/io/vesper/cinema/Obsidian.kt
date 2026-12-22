package io.vesper.cinema
import android.net.Uri
import java.net.URI
object Obsidian {
 val nativeAvailable=runCatching { System.loadLibrary("obsidian_engine") }.isSuccess
 private external fun nativeClassify(value:String):Int
 private external fun nativeScore(query:String,title:String):Int
 fun score(query:String,title:String):Int {
 fun norm(s:String)=s.lowercase(java.util.Locale.ROOT).replace('ё','е').filter{it.isLetterOrDigit()}
 val a=norm(query);val b=norm(title);val fallback=if(a.isEmpty()||b.isEmpty())0 else if(a==b)100 else if(b.contains(a))86 else 0
 return if(nativeAvailable)runCatching{nativeScore(query,title)}.getOrDefault(fallback)else fallback
 }
 fun classify(value:String):Int {
 val fallback=when(value.substringBefore(':').lowercase()){ "https"->1; "content"->2; else->0 }
 val type=if(nativeAvailable) runCatching { nativeClassify(value) }.getOrDefault(fallback) else fallback
 if(type==1){val uri=runCatching{URI(value)}.getOrNull()?:return 0;if(uri.host.isNullOrBlank()||uri.userInfo!=null)return 0}
 if(type==2&&Uri.parse(value).authority.isNullOrBlank())return 0
 return type
 }
}