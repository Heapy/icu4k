package io.github.heapy.icu4k.impl

import kotlin.test.*

class UtilityArrayTest {
    @Test fun embeddedEscapeAndPackedBytes() {
        val bytes = byteArrayOf(1, 1, 1, 1, 0xa5.toByte(), 2)
        val encoded = "\u0000\u0006\ua504\u01a5\ua502"
        assertEquals(encoded, Utility.arrayToRLEString(bytes))
        assertContentEquals(bytes, Utility.RLEStringToByteArray(encoded))
        val values = IntArray(65536) { 0xa5a5 }
        assertContentEquals(values, Utility.RLEStringToIntArray(Utility.arrayToRLEString(values)))
        val units = CharArray(0xa5a5) { '\ua5a5' }
        assertContentEquals(units, Utility.RLEStringToCharArray(Utility.arrayToRLEString(units)))
        assertFailsWith<IndexOutOfBoundsException> { Utility.arrayToRLEString(shortArrayOf()) }
        assertFailsWith<IllegalStateException> { Utility.RLEStringToIntArray("\u0000\u0001") }
        assertFailsWith<IllegalStateException> { Utility.RLEStringToByteArray(encoded + "0") }
        assertFailsWith<IndexOutOfBoundsException> { Utility.RLEStringToCharArray("\u0000\u0001\ua5a5") }
    }

    @Test fun nestedComparisonsUsePrimitiveFloatingPointEquality() {
        assertTrue(Utility.arrayEquals(arrayOf<Any>(intArrayOf(1), byteArrayOf(2)), arrayOf<Any>(intArrayOf(1), byteArrayOf(2))))
        assertTrue(Utility.arrayEquals(doubleArrayOf(-0.0), doubleArrayOf(0.0)))
        assertFalse(Utility.arrayEquals(doubleArrayOf(Double.NaN), doubleArrayOf(Double.NaN)))
        assertFalse(Utility.arrayEquals(charArrayOf('x'), charArrayOf('x')))
        assertTrue(Utility.arrayRegionMatches(charArrayOf('a', 'b'), 1, charArrayOf('b'), 0, 1))
        assertFalse(Utility.arrayRegionMatches(intArrayOf(0), 0, intArrayOf(1), 0, 2))
        assertFailsWith<IndexOutOfBoundsException> { Utility.arrayRegionMatches(byteArrayOf(), 0, byteArrayOf(), 0, 1) }
    }
}
