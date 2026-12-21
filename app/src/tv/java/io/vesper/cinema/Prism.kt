package io.vesper.cinema
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import coil.imageLoader
import coil.request.ImageRequest
import kotlinx.coroutines.*

internal val Prism=compositionLocalOf{lavender}
private val palette=android.util.LruCache<String,Int>(120)
@Composable internal fun prismColor(entry:CinemaEntry?,enabled:Boolean):Color {
    val context=LocalContext.current
    val images=listOfNotNull(entry?.poster,entry?.backdrop).distinct().filter{it.startsWith("https://")}
    var tint by remember{mutableStateOf(lavender)}
    LaunchedEffect(images,enabled){
        if(!enabled||images.isEmpty()){tint=lavender;return@LaunchedEffect}
        for(url in images){
            val color=palette.get(url)?:withContext(Dispatchers.IO){
                val req=ImageRequest.Builder(context).data(url).size(80,100).allowHardware(false).build()
                val bitmap=(context.imageLoader.execute(req).drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
                    ?:return@withContext null
                val px=IntArray(576){i->bitmap.getPixel((2*(i%24)+1)*bitmap.width/48,(2*(i/24)+1)*bitmap.height/48)}
                posterAccent(px).also{palette.put(url,it)}
            }
            if(color!=null&&color!=-1){tint=Color(color);return@LaunchedEffect}
        }
        tint=lavender
    }
    return animateColorAsState(tint,tween(if(LocalOptics.current.effects)650 else 0),label="poster").value
}
