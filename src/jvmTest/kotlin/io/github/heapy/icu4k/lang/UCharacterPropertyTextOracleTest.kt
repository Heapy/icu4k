// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.lang

import com.ibm.icu.lang.UCharacter as Source
import kotlin.test.Test
import kotlin.test.assertEquals

@Suppress("DEPRECATION")
class UCharacterPropertyTextOracleTest {
    @Test
    fun historicalHanList() {
        for (c in 0..0x10ffff) assertEquals(Source.getHanNumericValue(c), UCharacter.getHanNumericValue(c))
    }

    @Test
    fun everySupportedPropertyInBothNameForms() {
        val properties = (UProperty.BINARY_START until UProperty.BINARY_LIMIT) +
            (UProperty.INT_START until UProperty.INT_LIMIT) + UProperty.NUMERIC_VALUE +
            (UProperty.AGE..UProperty.UPPERCASE_MAPPING) + listOf(-1, UProperty.SCRIPT_EXTENSIONS)
        for (p in properties) for (choice in 0..1) {
            for (c in intArrayOf(0, 0x28, 0x41, 0xdf, 0xbc, 0x301, 0x3c2, 0x627, 0x2153, 0x4e00, 0xd800,
                0xffff, 0x10000, 0x10400, 0x1f600, 0x10ffff)) {
                val expected = result { Source.getStringPropertyValue(p, c, choice) }
                assertEquals(expected, result { UCharacter.getStringPropertyValue(p, c, choice) }, "$p/$c/$choice")
            }
        }
    }

    private fun result(block: () -> String?): String? = try { block() } catch (_: IllegalArgumentException) { "invalid" }
}
