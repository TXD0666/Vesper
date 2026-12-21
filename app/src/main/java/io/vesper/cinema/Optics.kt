package io.vesper.cinema
import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
data class OpticsConfig(val theme:String="Obsidian",val mode:String="Balanced"){
 val accent:Color get()=when(theme){"Abyss"->ice;"Eclipse"->lavender;"Supernova"->Color(0xffffce71);"Blood Moon"->coral;"Oblivion"->Color(0xffdf8aff);"Phantom"->Color(0xFFB5A0DA);"Mercury"->Color(0xFFC7CED8);"Crimson"->Color(0xFFCE6775);else->Color.White}
 val background:Color get()=Color.Black
 val effects:Boolean get()=mode!="Performance"
 val glass:Boolean get()=mode!="Performance"
 companion object {
 fun read(c:Context):OpticsConfig{val p=c.getSharedPreferences("vesper_optics",Context.MODE_PRIVATE);return OpticsConfig(p.getString("theme","Obsidian")?:"Obsidian",p.getString("mode","Balanced")?:"Balanced")}
 fun save(c:Context,v:OpticsConfig){c.getSharedPreferences("vesper_optics",Context.MODE_PRIVATE).edit().putString("theme",v.theme).putString("mode",v.mode).apply()}
 }
}
val LocalOptics=staticCompositionLocalOf{OpticsConfig()}
