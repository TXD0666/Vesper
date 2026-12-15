package io.vesper.cinema
import android.net.Uri
import java.net.URI
object Obsidian {
 val nativeAvailable=runCatching { System.loadLibrary("obsidian_engine") }.isSuccess
 private external fun nativeClassify(value:String):Int
 fun classify(value:String):Int {
 val fallback=when(Uri.parse(value).scheme?.lowercase()){ "https"->1; "content"->2; else->0 }
 val type=if(nativeAvailable) runCatching { nativeClassify(value) }.getOrDefault(fallback) else fallback
 if(type==1){val uri=runCatching{URI(value)}.getOrNull()?:return 0;if(uri.host.isNullOrBlank()||uri.userInfo!=null)return 0}
 if(type==2&&Uri.parse(value).authority.isNullOrBlank())return 0
 return type
 }
}