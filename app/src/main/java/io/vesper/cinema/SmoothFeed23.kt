package io.vesper.cinema

import android.content.Context
import android.net.ConnectivityManager
import androidx.compose.animation.core.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import coil.imageLoader
import coil.request.ImageRequest
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

private val warmers23=Semaphore(2)
internal fun poster23(c:Context,url:String,tv:Boolean=false)=ImageRequest.Builder(c).data(url)
    .size(if(tv)420 else 360,if(tv)610 else 518).build()

internal fun upcoming23(lastVisible:Int,total:Int,backwards:Boolean=false):List<Int>{
    if(lastVisible !in 0 until total)return emptyList()
    return (1..3).map{lastVisible+if(backwards)-it else it}.filter{it in 0 until total}
}

// Bound speculative work across all shelves. Actual visible cards always load independently.
@Composable internal fun Warm23(state:LazyListState,items:List<CinemaEntry>,columns:Int=1,headers:Int=0,tv:Boolean=false){
    if(Continuum23.reduced||items.isEmpty())return
    val c=LocalContext.current
    LaunchedEffect(state,items,columns,headers,tv){
        val cm=c.getSystemService(ConnectivityManager::class.java)
        var previous=-1
        var back=false
        snapshotFlow{
            val rows=state.layoutInfo.visibleItemsInfo
            Triple(rows.firstOrNull()?.index?:-1,rows.lastOrNull()?.index?:-1,state.isScrollInProgress)
        }.collectLatest{(first,last,moving)->
            if(last<headers)return@collectLatest
            if(first!=previous)back=previous>=0&&first<previous
            previous=first
            if(moving){delay(120);if(state.isScrollInProgress)return@collectLatest}
            else delay(140)
            if(cm.activeNetwork==null||cm.isActiveNetworkMetered)return@collectLatest
            val index=if(back)(first-headers)*columns else (last-headers+1)*columns-1
            upcoming23(index,items.size,back).map{items[it].poster}.distinct()
                .filter{it.startsWith("https://")&&'?' !in it&&'@' !in it}
                .forEach{url->warmers23.withPermit{
                    ensureActive()
                    c.imageLoader.execute(poster23(c,url,tv))
                }}
        }
    }
}

internal fun Modifier.press23(onClick:()->Unit):Modifier=composed{
    val events=remember{MutableInteractionSource()}
    val down by events.collectIsPressedAsState()
    val scale=animateFloatAsState(if(down&&!Continuum23.reduced).973f else 1f,
        animationSpec=tween(if(down)75 else 140),label="poster press")
    graphicsLayer{scaleX=scale.value;scaleY=scale.value}.clickable(events,null,onClick=onClick)
}
