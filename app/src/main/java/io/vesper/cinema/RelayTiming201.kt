package io.vesper.cinema

import java.nio.ByteBuffer

// Negotiated separately from the format used by older receivers. Audio and video
// share one sender clock, so a burst of packets retains its original spacing.
internal class RelayTiming201 {
    private var offset:Long?=null
    private var lastArrival=0L
    fun due(stamp:Long,arrival:Long):Long{
        require(stamp in 0..604800000L)
        val current=arrival-stamp
        val prev=offset
        // New lower delay becomes the baseline immediately. Allow slow clock drift,
        // never turn a brief pause on Wi-Fi into a permanently larger buffer.
        val next=when{
            prev==null||current-prev>1500||arrival-lastArrival>5000->current
            else->minOf(current,prev+((arrival-lastArrival).coerceAtLeast(0)/1000))
        }
        offset=next
        lastArrival=arrival
        return next+stamp
    }
    companion object{
        fun pack(stamp:Long,data:ByteArray):ByteArray=
            ByteBuffer.allocate(8+data.size).putLong(stamp).put(data).array()
        fun unpack(packet:ByteArray):Pair<Long,ByteArray>{
            require(packet.size>8)
            return ByteBuffer.wrap(packet).long to packet.copyOfRange(8,packet.size)
        }
    }
}

// Map encoder timestamps to the same elapsed-time origin as audio, without
// dating each frame by the time the previous network write completed.
internal class PresentationClock21 {
    private var baseUs=-1L
    private var lastUs=-1L
    private var baseMs=0L
    private var lastMs=0L
    fun frame(ptsUs:Long,now:Long):Long{
        var stamp=baseMs+(ptsUs-baseUs)/1000L
        if(baseUs<0||ptsUs<=lastUs||stamp>now+90||now-stamp>1000){
            baseUs=ptsUs
            baseMs=now
            stamp=now
        }
        lastUs=ptsUs
        lastMs=stamp.coerceIn(lastMs,maxOf(now,lastMs))
        return lastMs
    }
}

// Stereo PCM16 at 48 kHz. A read may return less than one block.
internal class PcmClock21 {
    private var endBytes=-1L
    fun frame(bytes:Int,now:Long):Long{
        require(bytes>0)
        val predicted=endBytes+bytes
        endBytes=if(endBytes<0||predicted>(now+50)*192L||predicted<(now-250)*192L)now*192L else predicted
        return (endBytes-bytes).coerceAtLeast(0L)/192L
    }
}
