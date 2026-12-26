// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.duration

import com.ibm.icu.impl.duration.BasicPeriodFormatterFactory as SourceFactory
import com.ibm.icu.impl.duration.Period as SourcePeriod
import com.ibm.icu.impl.duration.TimeUnit as SourceUnit
import io.github.heapy.icu4k.impl.duration.impl.ResourceBasedPeriodFormatterDataService
import kotlin.test.Test
import kotlin.test.assertEquals

class PeriodFormatterOracleTest {
    @Test
    fun formatVariantsDirectionAndSuppressedUnits() {
        val locales = ResourceBasedPeriodFormatterDataService.getInstance().getAvailableLocales()
        val a = SourceFactory.getDefault()
        val b = BasicPeriodFormatterFactory.getDefault()
        for (locale in locales) for (sep in 0..2) for (unit in 0..2) for (count in 0..5) {
            val left = a.setLocale(locale).setSeparatorVariant(sep).setUnitVariant(unit).setCountVariant(count)
                .setDisplayLimit(sep != 1).setDisplayPastFuture(unit != 2).formatter
            val right = b.setLocale(locale).setSeparatorVariant(sep).setUnitVariant(unit).setCountVariant(count)
                .setDisplayLimit(sep != 1).setDisplayPastFuture(unit != 2).getFormatter()
            val cases = listOf(
                SourcePeriod.at(0f, SourceUnit.DAY) to Period.at(0f, TimeUnit.DAY),
                SourcePeriod.lessThan(0.5f, SourceUnit.HOUR).inFuture() to Period.lessThan(0.5f, TimeUnit.HOUR).inFuture(),
                SourcePeriod.moreThan(2f, SourceUnit.WEEK).and(1.5f, SourceUnit.DAY) to
                    Period.moreThan(2f, TimeUnit.WEEK).and(1.5f, TimeUnit.DAY),
                SourcePeriod.at(1f, SourceUnit.YEAR).and(0f, SourceUnit.MONTH).and(45f, SourceUnit.MINUTE) to
                    Period.at(1f, TimeUnit.YEAR).and(0f, TimeUnit.MONTH).and(45f, TimeUnit.MINUTE),
                SourcePeriod.at(3.21f, SourceUnit.SECOND).and(100f, SourceUnit.MILLISECOND) to
                    Period.at(3.21f, TimeUnit.SECOND).and(100f, TimeUnit.MILLISECOND),
                SourcePeriod.at(321f, SourceUnit.MILLISECOND) to Period.at(321f, TimeUnit.MILLISECOND),
            )
            for ((i, pair) in cases.withIndex()) {
                assertEquals(left.format(pair.first), right.format(pair.second), "$locale $sep $unit $count $i")
            }
        }
    }
}
