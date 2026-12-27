package io.vesper.cinema
import org.junit.Assert.*
import org.junit.Test
class NeonTest {
 @Test fun neutral(){assertEquals(-1,posterAccent(IntArray(576){0xff888888.toInt()}))}
 @Test fun redWins(){val c=posterAccent(IntArray(576){if(it==1)0xff0000ff.toInt() else 0xffaa1111.toInt()});assertEquals(255,c shr 16 and 255);assertTrue((c and 255)<120)}
 @Test fun transparent(){assertEquals(-1,posterAccent(IntArray(576){0x0000ff00}))}
}
