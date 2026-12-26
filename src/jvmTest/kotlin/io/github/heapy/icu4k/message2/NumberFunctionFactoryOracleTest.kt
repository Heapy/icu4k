// SPDX-License-Identifier: Unicode-3.0
@file:Suppress("DEPRECATION")

package io.github.heapy.icu4k.message2

import com.ibm.icu.message2.FunctionFactory as JFactory
import io.github.heapy.icu4k.util.ULocale
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class NumberFunctionFactoryOracleTest {
    private val ctor = Class.forName("com.ibm.icu.message2.NumberFunctionFactory")
        .getDeclaredConstructor(String::class.java).apply { isAccessible = true }

    @Test
    fun compareFormattedOperandsAndSelectorRanking() {
        val cases = listOf(
            "number" to emptyMap(), "number" to mapOf("select" to "ordinal"),
            "number" to mapOf("select" to "exact", "signDisplay" to "always"),
            "number" to mapOf("notation" to "compact", "compactDisplay" to "long"),
            "number" to mapOf("notation" to "engineering", "maximumFractionDigits" to "1"),
            "number" to mapOf("icu:skeleton" to "precision-integer"),
            "number" to mapOf("numberingSystem" to "arab", "useGrouping" to "never"),
            "number" to mapOf("minimumFractionDigits" to "2", "icu:offset" to "1"),
            "offset" to mapOf("add" to "2"), "offset" to mapOf("subtract" to 2),
            "currency" to mapOf("currency" to "CHF", "currencyDisplay" to "code"),
            "percent" to emptyMap(), "integer" to mapOf("signDisplay" to "exceptZero"),
        )
        val keys = listOf("1", "2", "0", "one", "two", "other", "few", "many", MFDataModel.CatchallKey.AS_KEY_STRING)
        for (locale in listOf("en", "ar", "ru", "fr", "ja")) for ((kind, options) in cases) {
            val ref = (ctor.newInstance(kind) as JFactory).create(Locale.forLanguageTag(locale), options)
            val actual = NumberFunctionFactory(kind).create(ULocale(locale), options)
            for (n in listOf(0, 1, 2, 0.125, -2.91, 12345L, 3.02, "2", "0.5", 21, 1000000.0)) {
                val label = "$locale $kind $options $n"
                assertEquals(ref.formatToString(n, emptyMap()), actual.formatToString(n, emptyMap()), label)
                assertEquals(ref.matches(n, keys, options), actual.matches(n, keys, options), label)
            }
        }
    }
}
