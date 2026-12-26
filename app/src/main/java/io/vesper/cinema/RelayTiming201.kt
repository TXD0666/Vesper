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
