@file:Suppress("DEPRECATION")
package io.github.heapy.icu4k.util

import com.ibm.icu.impl.Utility as SourceUtility
import com.ibm.icu.util.CompactByteArray as SourceByte
import com.ibm.icu.util.CompactCharArray as SourceChar
import kotlin.random.Random
import kotlin.test.*

class CompactArrayOracleTest {
    @Test fun byteBlocksAfterEditsAndRleRestore() {
        val random = Random(400)
        for (exhaustive in listOf(false, true)) {
            val left = SourceByte(-11)
            val right = CompactByteArray(-11)
            repeat(3) {
                repeat(280) {
                    val start = random.nextInt(65536)
                    val end = minOf(start + random.nextInt(192), 65535)
                    val value = random.nextInt().toByte()
                    left.setElementAt(start.toChar(), end.toChar(), value)
                    right.setElementAt(start.toChar(), end.toChar(), value)
                }
                left.compact(exhaustive)
                right.compact(exhaustive)
                assertContentEquals(left.indexArray, right.getIndexArray())
                assertContentEquals(left.valueArray, right.getValueArray())
                assertEquals(left.hashCode(), right.hashCode())
                val restored = CompactByteArray(SourceUtility.arrayToRLEString(left.indexArray),
                    SourceUtility.arrayToRLEString(left.valueArray))
                assertEquals(right, restored)
                for (i in 0..65535) {
                    val ch = i.toChar()
                    if (left.elementAt(ch) != right.elementAt(ch)) fail("Mismatch at $i")
                }
            }
        }
    }

    @Test fun characterBlocksPreserveOverlapAndExpansionHistory() {
        val random = Random(500)
        for (exhaustive in listOf(false, true)) {
            val left = SourceChar('x')
            val right = CompactCharArray('x')
            repeat(3) {
                repeat(120) {
                    val start = random.nextInt(65536)
                    val end = minOf(start + random.nextInt(76), 65535)
                    val value = random.nextInt(65536).toChar()
                    left.setElementAt(start.toChar(), end.toChar(), value)
                    right.setElementAt(start.toChar(), end.toChar(), value)
                }
                left.compact(exhaustive)
                right.compact(exhaustive)
                assertContentEquals(left.indexArray, right.getIndexArray())
                assertContentEquals(left.valueArray, right.getValueArray())
                assertEquals(left.hashCode(), right.hashCode())
                val index = SourceUtility.arrayToRLEString(left.indexArray)
                val values = SourceUtility.arrayToRLEString(left.valueArray)
                val expected = SourceChar(index, values)
                val actual = CompactCharArray(index, values)
                for (i in 0..65535) {
                    val ch = i.toChar()
                    if (left.elementAt(ch) != right.elementAt(ch)) fail("Mismatch at $i")
                    if (expected.elementAt(ch) != actual.elementAt(ch)) fail("RLE mismatch at $i")
                }
            }
        }
    }
}
