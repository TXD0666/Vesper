package io.vesper.cinema
import java.io.*
import java.security.*
import java.nio.ByteBuffer
import javax.crypto.*
import javax.crypto.spec.*

/** One authenticated stream per cast. No URLs or player credentials cross this socket. */
internal class RelayWire(private val input:DataInputStream,private val output:DataOutputStream,
                        private val tx:SecretKeySpec,private val rx:SecretKeySpec){
    private var sent=0L
    private var got=0L
    private fun cipher(key:SecretKeySpec,seq:Long,mode:Int):Cipher{
        val nonce=ByteBuffer.allocate(12).putInt(14).putLong(seq).array()
        return Cipher.getInstance("AES/GCM/NoPadding").apply{init(mode,key,GCMParameterSpec(128,nonce))}
    }
    @Synchronized fun write(type:Int,bytes:ByteArray){
        require(bytes.size<=3_000_000)
        val data=cipher(tx,sent++,Cipher.ENCRYPT_MODE).doFinal(byteArrayOf(type.toByte())+bytes)
        output.writeInt(data.size);output.write(data);output.flush()
    }
    fun read():Pair<Int,ByteArray>{
        val n=input.readInt()
        require(n in 17..3_000_017)
        val data=ByteArray(n);input.readFully(data)
        val frame=cipher(rx,got++,Cipher.DECRYPT_MODE).doFinal(data)
        return frame[0].toInt() to frame.copyOfRange(1,frame.size)
    }
    companion object{
        const val HELLO="VESPER MIRROR/1"
        fun connect(src:InputStream,sink:OutputStream,secret:String,phone:Boolean,domain:String="mirror"):RelayWire{
            require(secret.matches(Regex("[a-f0-9]{32}")))
            val input=DataInputStream(src)
            val output=DataOutputStream(sink.buffered())
            val ours=ByteArray(32).also{SecureRandom().nextBytes(it)}
            val peer=ByteArray(32)
            output.write(ours);output.flush();input.readFully(peer)
            val seed=if(phone)ours+peer else peer+ours
            fun derive(label:String)=Mac.getInstance("HmacSHA256").run{
                init(SecretKeySpec(secret.toByteArray(),"HmacSHA256"))
                doFinal((domain+"/"+label).toByteArray()+seed)
            }
            val me=if(phone)"phone" else "screen"
            val other=if(phone)"screen" else "phone"
            output.write(derive("proof/$me"));output.flush()
            val proof=ByteArray(32);input.readFully(proof)
            require(MessageDigest.isEqual(proof,derive("proof/$other")))
            return RelayWire(input,output,SecretKeySpec(derive("media/$me"),"AES"),SecretKeySpec(derive("media/$other"),"AES"))
        }
    }
}
