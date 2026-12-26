// SPDX-License-Identifier: Unicode-3.0
@file:Suppress("DEPRECATION")

package io.github.heapy.icu4k.message2

import com.ibm.icu.message2.MessageFormatter as J
import io.github.heapy.icu4k.util.ULocale
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class MessageFormatterOracleTest {
    private fun compare(id: String, pattern: String, inputs: List<Map<String, Any?>>, strict: Boolean, isolate: Boolean) {
        val a = J.builder().setLocale(Locale.forLanguageTag(id)).setPattern(pattern)
            .setBidiIsolation(if (isolate) J.BidiIsolation.DEFAULT else J.BidiIsolation.NONE)
            .setErrorHandlingBehavior(if (strict) J.ErrorHandlingBehavior.STRICT else J.ErrorHandlingBehavior.BEST_EFFORT)
        val b = MessageFormatter.builder().setLocale(ULocale(id)).setPattern(pattern)
            .setBidiIsolation(if (isolate) MessageFormatter.BidiIsolation.DEFAULT else MessageFormatter.BidiIsolation.NONE)
            .setErrorHandlingBehavior(if (strict) MessageFormatter.ErrorHandlingBehavior.STRICT else MessageFormatter.ErrorHandlingBehavior.BEST_EFFORT)
        for (args in inputs) {
            val label = "$id $pattern $args strict=$strict isolation=$isolate"
            val expected = runCatching { a.build().formatToString(args) }
            val actual = runCatching { b.build().formatToString(args) }
            assertEquals(expected.exceptionOrNull()?.javaClass, actual.exceptionOrNull()?.javaClass, "$label $expected $actual")
            assertEquals(expected.getOrNull(), actual.getOrNull(), label)
            if (expected.exceptionOrNull() is IllegalArgumentException) {
                assertEquals(expected.exceptionOrNull()?.message, actual.exceptionOrNull()?.message, label)
            }
        }
    }

    @Test
    fun compareVariablesOptionsBidiMarkupAndErrors() {
        val arguments = mapOf("a" to "Alice", "n" to 1234.5, "e\u0301" to "שלום", "places" to 2, "c" to "EUR")
        for (id in listOf("en", "ar", "fr", "ja")) for (strict in listOf(false, true)) for (isolate in listOf(false, true)) {
            for (pattern in listOf(
                "Hi {\$a}, {\$n} and {\$é}.", "{#b}{\$a :string u:dir=rtl}{/b} {#br/}{\$é :string u:dir=ltr}",
                "{\$n :number maximumFractionDigits=\$places} {\$n :currency currency=\$c}",
                ".local \$m = {\$n :offset subtract=1} {{from {\$n} to {\$m}}}",
                ".input {\$n :number notation=compact} {{ {\$n} {\$n :integer} }}",
                "{\$missing}", "{\$missing :date}", "{\$n :notAvailable}", "{|hi| :bad}", "{:missing}", "oops }",
                "{\$a :number}", "{\$n :currency}", "{\$n :offset}", "{\$n :number select=xyz}",
                "{\$a :date}", "{|2001-02-03| :date fields=year-month-day length=long}",
            )) compare(id, pattern, listOf(arguments), strict, isolate)
        }
    }

    @Test
    fun comparePluralFallbackAndMultipleSelectorPriorities() {
        val args = listOf(0, 1, 2, 3, 5, 11, 21, 100, 1.15).flatMap { n ->
            listOf("a", "b", "c").map { mapOf("type" to it, "n" to n) }
        }
        for (id in listOf("en", "ar", "ru", "pl", "ja")) for (pattern in listOf(
            ".input {\$n :number} .match \$n 0 {{none}} 1 {{single}} one {{one}} few {{few}} many {{many}} * {{other}}",
            ".input {\$n :number select=ordinal} .match \$n one {{1st}} two {{2nd}} few {{3rd}} * {{nth}}",
            ".input {\$type :string} .input {\$n :number} .match \$type \$n " +
                "a 1 {{a1}} a * {{a*}} b one {{b-one}} * one {{*one}} * 1 {{*1}} * * {{{\$n}}}",
            ".local \$s = {\$type :icu:gender} .match \$s a {{first}} b {{second}} * {{third}}",
        )) compare(id, pattern, args, true, false)
    }

    @Test
    fun compareAutomaticJvmDateSelection() {
        val args = listOf(Date(0), LocalDate.of(2024, 9, 18), java.time.Month.MAY, DayOfWeek.MONDAY)
            .map { mapOf("when" to it) }
        compare("en", "{\$when}", args, false, false)
    }
}
