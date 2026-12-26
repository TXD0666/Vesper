package io.vesper.cinema

// Accumulate chroma by hue so an isolated bright pixel cannot dictate the theme.
internal fun posterAccent(pixels:IntArray):Int {
    val weights=DoubleArray(24)
    val rgb=Array(24){DoubleArray(3)}
    for(pixel in pixels){
        if(pixel ushr 24 < 180)continue
        val r=pixel shr 16 and 255
        val g=pixel shr 8 and 255
        val b=pixel and 255
        val top=maxOf(r,g,b)
        val low=minOf(r,g,b)
        val span=(top-low).toDouble()
        if(top<45||span<26)continue
        val hue=when(top){
            r->(g-b)/span
            g->2+(b-r)/span
            else->4+(r-g)/span
        }
        val slot=((hue+6)*4+.5).toInt()%24
        val weight=span*span/top
        weights[slot]+=weight
        rgb[slot][0]+=(r-low)/span*weight
        rgb[slot][1]+=(g-low)/span*weight
        rgb[slot][2]+=(b-low)/span*weight
    }
    val best=weights.indices.maxBy{weights[it]}
    if(weights[best]<pixels.size*1.5)return -1
    val c=rgb[best].map{(it/weights[best]*165+90).toInt().coerceIn(90,255)}
    val lift=if(c[1]<130&&c[0]<170)42 else 0
    return (255 shl 24) or ((c[0]+lift) shl 16) or ((c[1]+lift) shl 8) or c[2]
}
