package io.vesper.cinema

internal data class Window16(val width:Int,val height:Int,val scale:Float,val mode:String="auto"){
    val tablet=mode!="phone" && width>=(if(mode=="tablet")540 else 600) && height>=480
    val space=width-(if(tablet) 84 else 0)-40
    val modes=when {
        !tablet -> 1
        space>=800*scale.coerceIn(1f,1.35f) -> 4
        else -> 2
    }
    val posters=if(tablet)((space+11)/148).coerceIn(3,10) else 3
    val split=tablet && width>=800 && width>=height && scale<=1.5f
}
