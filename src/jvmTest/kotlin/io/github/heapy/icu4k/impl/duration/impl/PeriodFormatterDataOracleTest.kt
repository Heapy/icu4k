// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.duration.impl

import com.ibm.icu.impl.duration.TimeUnit as SourceUnit
import com.ibm.icu.impl.duration.impl.ResourceBasedPeriodFormatterDataService as Source
import com.ibm.icu.impl.duration.impl.Utils as SourceUtils
import io.github.heapy.icu4k.impl.duration.TimeUnit
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class PeriodFormatterDataOracleTest {
    @Test
    fun grammarCountsAndSeparators() {
        val source = Source.getInstance()
        val local = ResourceBasedPeriodFormatterDataService.getInstance()
        assertEquals(source.availableLocales.toList(), local.getAvailableLocales().toList())
        val units = generateSequence(SourceUnit.YEAR) { it.smaller() }.toList()
        for (locale in source.availableLocales + listOf("fr_CA", "en_US@calendar=gregorian", "zh_Hant_TW")) {
            val a = source.get(locale)
            val b = local.get(locale)
            assertEquals(a.pluralization(), b.pluralization())
            assertEquals(a.allowZero(), b.allowZero())
            assertEquals(a.weeksAloneOnly(), b.weeksAloneOnly())
            assertEquals(a.useMilliseconds(), b.useMilliseconds())
            val left = StringBuffer()
            val right = StringBuilder()
            for (limit in 0..2) for (direction in 0..2) {
                assertEquals(a.appendPrefix(limit, direction, left), b.appendPrefix(limit, direction, right))
                a.appendSuffix(limit, direction, left)
                b.appendSuffix(limit, direction, right)
            }
            assertEquals(left.toString(), right.toString(), locale)
            for (index in units.indices) {
                val u = units[index]
                val unit = TimeUnit.units[index]
                for (n in listOf(0, 100, 500, 1000, 1500, 2000, 3300, 4000, 5000, 11000, 11500, 15000, 21000, 45000, 123456)) {
                    for (cv in 0..5) for (uv in 0..2) {
                        left.setLength(0)
                        right.clear()
                        val last = (n + cv) % 3 != 1
                        val label = "$locale $unit $n cv=$cv uv=$uv"
                        val sourceResult = a.appendUnit(u, n, cv, uv, true, true, true, last, false, left)
                        val result = b.appendUnit(unit, n, cv, uv, true, true, true, last, false, right)
                        assertEquals(sourceResult, result, label)
                        assertEquals(left.toString(), right.toString(), label)
                    }
                }
                for (flags in 0..7) {
                    val long = flags and 1 != 0
                    val first = flags and 2 != 0
                    val last = flags and 4 != 0
                    assertEquals(a.appendUnitSeparator(u, long, first, last, left),
                        b.appendUnitSeparator(unit, long, first, last, right))
                }
                a.appendSkippedUnit(left)
                b.appendSkippedUnit(right)
                assertEquals(left.toString(), right.toString(), "$locale $unit")
            }
        }
    }

    @Test
    fun groupedEastAsianNumerals() {
        val sets = listOf(
            SourceUtils.ChineseDigits.DEBUG to Utils.ChineseDigits.DEBUG,
            SourceUtils.ChineseDigits.TRADITIONAL to Utils.ChineseDigits.TRADITIONAL,
            SourceUtils.ChineseDigits.SIMPLIFIED to Utils.ChineseDigits.SIMPLIFIED,
            SourceUtils.ChineseDigits.KOREAN to Utils.ChineseDigits.KOREAN,
        )
        val random = Random(783)
        val numbers = (-100L..300L).toList() + listOf(1000001L, 200000000L, 2200220022L, 1000000000000L) +
            List(2000) { random.nextLong(1_000_000_000_000_000L) }
        for ((a, b) in sets) for (n in numbers) {
            assertEquals(SourceUtils.chineseNumber(n, a), Utils.chineseNumber(n, b), n.toString())
        }
    }
}
