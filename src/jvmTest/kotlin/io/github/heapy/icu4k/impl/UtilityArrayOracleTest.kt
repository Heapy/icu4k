package io.github.heapy.icu4k.impl

import com.ibm.icu.impl.Utility as Source
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class UtilityArrayOracleTest {
    @Test fun compactedTableEncodingsMatchAtMarkersAndRunLimits() {
        val random = Random(276)
        for (size in listOf(1, 2, 3, 4, 5, 0xa5, 255, 256, 0xa5a5, 65535, 65536, 131072)) {
            for (pattern in 0..3) {
                val ints = IntArray(size) { i ->
                    when (pattern) {
                        0 -> 0xa5a5
                        1 -> -1
                        2 -> i / 7
                        else -> random.nextInt()
                    }
                }
                val bytes = ByteArray(size) { ints[it].toByte() }
                val chars = CharArray(size) { ints[it].toChar() }
                val shorts = ShortArray(size) { ints[it].toShort() }
                val b = Source.arrayToRLEString(bytes)
                val c = Source.arrayToRLEString(chars)
                val s = Source.arrayToRLEString(shorts)
                val i = Source.arrayToRLEString(ints)
                assertEquals(b, Utility.arrayToRLEString(bytes))
                assertEquals(c, Utility.arrayToRLEString(chars))
                assertEquals(s, Utility.arrayToRLEString(shorts))
                assertEquals(i, Utility.arrayToRLEString(ints))
                assertContentEquals(Source.RLEStringToByteArray(b), Utility.RLEStringToByteArray(b))
                assertContentEquals(Source.RLEStringToCharArray(c), Utility.RLEStringToCharArray(c))
                assertContentEquals(Source.RLEStringToShortArray(s), Utility.RLEStringToShortArray(s))
                assertContentEquals(Source.RLEStringToIntArray(i), Utility.RLEStringToIntArray(i))
            }
        }
    }
}
