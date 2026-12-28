package io.vesper.cinema

import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.EOFException
import java.security.MessageDigest

/** Only private, digest-bound fragments survive a transport interruption.
 * Final package, signing certificate and version verification is still mandatory in Core.
 */
internal class PartialUpdate20(dir:File,private val release:Release){
    init{
        require(release.digest.matches(Regex("[a-f0-9]{64}"))&&release.bytes in 1..Core.max.toLong())
        dir.mkdirs()
    }
    private val file=File(dir,release.digest+".part")
    init{
        dir.listFiles()?.filter{it!=file&&it.name.endsWith(".part")}?.forEach{it.delete()}
        if(file.length()>release.bytes)file.delete()
    }
    val offset get()=file.length()
    val complete get()=offset==release.bytes
    fun discard(){file.delete()}
    fun append(input:InputStream,code:Int,range:String?,length:Long,progress:((Long,Long)->Unit)?=null){
        val start=if(code==200)0L else offset
        val expected=release.bytes-start
        if(code!=200){
            if(code!=206||range!="bytes "+start+"-"+(release.bytes-1)+"/"+release.bytes){
                discard()
                error("Сервер не подтвердил диапазон APK. Повтори загрузку")
            }
        }
        require(expected>0&&(length<0||length==expected)){"Не совпадает размер APK"}
        FileOutputStream(file,start!=0L).use{out->
            val buf=ByteArray(65536)
            var remaining=expected
            while(remaining>0){
                val n=input.read(buf,0,minOf(remaining,buf.size.toLong()).toInt())
                if(n<=0)throw EOFException("Загрузка прервалась")
                out.write(buf,0,n)
                remaining-=n
                progress?.invoke(release.bytes-remaining,release.bytes)
            }
            out.fd.sync()
        }
    }
    fun verified():File{
        require(complete)
        val hash=MessageDigest.getInstance("SHA-256")
        file.inputStream().use{stream->
            val buf=ByteArray(65536)
            while(true){
                val n=stream.read(buf)
                if(n<=0)break
                hash.update(buf,0,n)
            }
        }
        if(hash.digest().hex13()!=release.digest){
            discard()
            error("SHA-256 не совпадает. Загрузи файл повторно")
        }
        return file
    }
}
