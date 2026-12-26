// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import com.ibm.icu.impl.Utility as Source
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class UtilityTextOracleTest {
    @Test
    fun sourceLiteralsAndArbitraryUtf16() {
        val random = Random(783)
        for (size in 0..255) {
            val text = CharArray(size) { random.nextInt(if (it % 2 == 0) 128 else 65536).toChar() }.concatToString()
            assertEquals(Source.formatForSource(text), Utility.formatForSource(text))
            assertEquals(Source.format1ForSource(text), Utility.format1ForSource(text))
            assertEquals(Source.hex(text), Utility.hex(text))
            assertEquals(Source.hex(text, 5, "  "), Utility.hex(text, 5, "  "))
            assertEquals(Source.charSequenceHashCode(text), Utility.charSequenceHashCode(StringBuilder(text)))
            val bytes = random.nextBytes(size)
            assertEquals(Source.hex(bytes, size / 3, size, "-"), Utility.hex(bytes, size / 3, size, "-"))
            val a = random.nextInt()
            val b = random.nextInt()
            assertEquals(Source.compareUnsigned(a, b), Utility.compareUnsigned(a, b))
            assertEquals(Source.highBit(a), Utility.highBit(a))
        }
    }

    @Test
    fun literalAndWhitespaceSplits() {
        for (s in listOf("", " ", " a  b c\t", "  ", "\u000b\u000c", ",,,", ".a.b..", "回aa😀", "😀a😀")) {
            for (separator in listOf("", " ", ",", ".", "aa", "😀")) {
                assertContentEquals(Source.splitString(s, separator), Utility.splitString(s, separator))
            }
            assertContentEquals(Source.splitWhitespace(s), Utility.splitWhitespace(s))
        }
    }
}
