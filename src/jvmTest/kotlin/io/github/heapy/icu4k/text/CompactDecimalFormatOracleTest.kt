// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import com.ibm.icu.text.CompactDecimalFormat as Icu
import com.ibm.icu.util.ULocale as IcuLocale
import io.github.heapy.icu4k.util.ULocale
import kotlin.test.Test
import kotlin.test.assertEquals

class CompactDecimalFormatOracleTest {
    @Test
    fun compareLocalMagnitudesPluralsAndExplicitPrecision() {
        val numbers = listOf(
            0.0, -0.5, 1.0, 999.4, 999.9, 1000.0, 1234.56, 9999.0, 10000.0, 100000.0, -1234567.0,
            1.2e8, 2e9, 3.4e10, 5e12, 1e17, Double.NaN, Double.POSITIVE_INFINITY,
        )
        for (locale in listOf("en", "ru", "pl", "hi", "ja", "zh", "ar", "de", "fr_CA", "sw")) {
            for (style in CompactStyle.entries) {
                val ref = Icu.getInstance(IcuLocale(locale), Icu.CompactStyle.valueOf(style.name))
                val f = CompactDecimalFormat.getInstance(ULocale(locale), style)
                assertEquals(ref.toPattern(), f.toPattern())
                assertEquals(ref.groupingSize, f.getGroupingSize())
                assertEquals(ref.minimumGroupingDigits, f.getMinimumGroupingDigits())
                for (precision in listOf(null, 3)) {
                    if (precision != null) {
                        ref.maximumSignificantDigits = precision
                        f.setMaximumSignificantDigits(precision)
                    }
                    for (n in numbers) assertEquals(ref.format(n), f.format(n), "$locale $style $precision $n")
                }
            }
        }
    }
}
