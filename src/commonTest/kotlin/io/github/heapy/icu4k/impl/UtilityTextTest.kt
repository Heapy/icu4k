// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class UtilityTextTest {
    @Test
    fun codePointsAndCodeUnits() {
        val text = "a😀\uD800a"
        assertEquals("0061,1F600,D800,0061", Utility.hex(text))
        val out = StringBuilder("prefix:")
        assertSame(out, Utility.hex(text, 2, "/", false, out))
        assertEquals("prefix:61/D83D/DE00/D800/61", out.toString())
        assertEquals(text, Utility.fromHex(Utility.hex(text), 4, ","))
        assertEquals("a😀", Utility.fromHex("0061  1F600\t", 4, null))
        assertFailsWith<IllegalArgumentException> { Utility.fromHex("61", 4, null) }
        assertEquals(text, Utility.valueOf(intArrayOf(97, 0x1f600, 0xd800, 97)))
        assertEquals("\"\\000\\042\\134\\n\\t\\r\\u00E9\"", Utility.format1ForSource("\u0000\"\\\n\t\ré"))
    }

    @Test
    fun splitAndJoinKeepInteriorEmptyFields() {
        val out = arrayOfNulls<String>(5)
        Utility.split("a..b.", '.', out)
        assertContentEquals(arrayOf<String?>("a", "", "b", "", ""), out)
        assertContentEquals(arrayOf("a", "", "b", ""), Utility.split("a..b.", '.'))
        assertContentEquals(arrayOf("a", "", "b"), Utility.splitString("a..b.", "."))
        assertContentEquals(arrayOf("", "a", "b\u00a0c"), Utility.splitWhitespace("\t a\rb\u00a0c "))
        assertEquals("a||b", Utility.joinStrings("|", listOf(null, "a", "", null, "b")))
        assertEquals(2, Utility.lookup("b", out))
        assertEquals(-1, Utility.lookup("x", out))
    }

    @Test
    fun integerHelpers() {
        assertEquals(1, Utility.compareUnsigned(-1, Int.MAX_VALUE))
        assertEquals((-1).toByte(), Utility.highBit(Int.MIN_VALUE))
        assertEquals(30.toByte(), Utility.highBit(Int.MAX_VALUE))
        assertEquals(-1, Utility.addExact(Int.MIN_VALUE, Int.MAX_VALUE))
        assertFailsWith<ArithmeticException> { Utility.addExact(Int.MAX_VALUE, 1) }
        assertFailsWith<ArithmeticException> { Utility.addExact(Int.MIN_VALUE, -1) }
    }
}
