// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import com.ibm.icu.text.DecimalFormat as IcuDecimal
import com.ibm.icu.text.DecimalFormatSymbols as IcuSymbols
import com.ibm.icu.text.ScientificNumberFormatter as Icu
import com.ibm.icu.util.ULocale as IcuLocale
import io.github.heapy.icu4k.util.ULocale
import kotlin.test.Test
import kotlin.test.assertEquals

class ScientificNumberFormatterOracleTest {
    @Test
    fun compareExponentFieldsAcrossLocalesAndPatterns() {
        for (id in listOf("en_US", "fr", "de", "ja", "fa", "ar_EG", "bn", "sv", "en@numbers=mathbold")) {
            val locale = ULocale(id)
            val upstream = IcuLocale(id)
            checkPair(id, Icu.getSuperscriptInstance(upstream), ScientificNumberFormatter.getSuperscriptInstance(locale))
            checkPair(id, Icu.getMarkupInstance(upstream, "<", ">"), ScientificNumberFormatter.getMarkupInstance(locale, "<", ">"))
            for (pattern in listOf("##0.###E0", "0.00E+000 'kg'", "'E' 0.0 'E'")) {
                val df = DecimalFormat(pattern, DecimalFormatSymbols(locale))
                val ref = IcuDecimal(pattern, IcuSymbols(upstream))
                checkPair("$id $pattern", Icu.getSuperscriptInstance(ref), ScientificNumberFormatter.getSuperscriptInstance(df))
                checkPair("$id $pattern", Icu.getMarkupInstance(ref, "", "*"), ScientificNumberFormatter.getMarkupInstance(df, "", "*"))
            }
        }
    }

    private fun checkPair(name: String, ref: Icu, local: ScientificNumberFormatter) {
        for (n in listOf<Number>(-0.0, 0, 123, -0.00345, 1.23e100, 1.0e-308, Long.MAX_VALUE, Double.NaN, Double.POSITIVE_INFINITY)) {
            val expected = runCatching { ref.format(n) }
            val actual = runCatching { local.format(n) }
            assertEquals(expected.exceptionOrNull()?.javaClass, actual.exceptionOrNull()?.javaClass, "$name $n")
            assertEquals(expected.getOrNull(), actual.getOrNull(), "$name $n")
        }
    }
}
