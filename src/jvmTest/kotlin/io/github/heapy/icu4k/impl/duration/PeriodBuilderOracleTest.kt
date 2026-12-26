// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.duration

import com.ibm.icu.impl.duration.BasicPeriodFormatterService as SourceService
import com.ibm.icu.impl.duration.PeriodBuilder as SourceBuilder
import com.ibm.icu.impl.duration.TimeUnit as SourceUnit
import io.github.heapy.icu4k.impl.duration.impl.ResourceBasedPeriodFormatterDataService
import kotlin.test.Test
import kotlin.test.assertEquals

class PeriodBuilderOracleTest {
    private val sourceUnits = listOf(
        SourceUnit.YEAR, SourceUnit.MONTH, SourceUnit.WEEK, SourceUnit.DAY,
        SourceUnit.HOUR, SourceUnit.MINUTE, SourceUnit.SECOND, SourceUnit.MILLISECOND,
    )

    @Test
    fun allBuildersAcrossLocalesAndUnitRanges() {
        val service = ResourceBasedPeriodFormatterDataService.getInstance()
        for (locale in service.getAvailableLocales()) for (range in 0..2) {
            val a = SourceService.getInstance().newPeriodBuilderFactory().setLocale(locale)
            val b = BasicPeriodBuilderFactory(service).setLocale(locale)
            if (range == 1) {
                a.setAvailableUnitRange(SourceUnit.SECOND, SourceUnit.WEEK).setUnitIsAvailable(SourceUnit.DAY, false)
                b.setAvailableUnitRange(TimeUnit.SECOND, TimeUnit.WEEK).setUnitIsAvailable(TimeUnit.DAY, false)
            } else if (range == 2) {
                a.setMinLimit(1.75f).setMaxLimit(2.5f).setAllowMilliseconds(false)
                b.setMinLimit(1.75f).setMaxLimit(2.5f).setAllowMilliseconds(false)
            }
            compare(a.singleUnitBuilder, b.getSingleUnitBuilder())
            compare(a.oneOrTwoUnitBuilder, b.getOneOrTwoUnitBuilder(), oneOrTwo = true)
            for (count in 0..9) compare(a.getMultiUnitBuilder(count), b.getMultiUnitBuilder(count))
            for (i in sourceUnits.indices) {
                compare(a.getFixedUnitBuilder(sourceUnits[i]), b.getFixedUnitBuilder(TimeUnit.units[i]))
            }
        }
    }

    private fun compare(a: SourceBuilder?, b: PeriodBuilder?, oneOrTwo: Boolean = false) {
        assertEquals(a == null, b == null)
        if (a == null || b == null) return
        val samples = listOf(0L, 1, 999, 1000, 1001, 1999, 2000, 72_500, 3_600_000, 5_549_501, 86_400_000,
            1_209_600_501, 4_192_389_632, 31_557_600_000, 97_822_155_237)
        for (ms in samples) for (value in listOf(ms, -ms)) {
            val left = a.createWithReferenceDate(value, 0)
            val right = b.createWithReferenceDate(value, 0)
            // ICU4J-015 loses direction in the one-or-two builder's large-count branch.
            assertEquals(if (oneOrTwo) value >= 0 else left.isInFuture, right.isInFuture())
            assertEquals(left.isLessThan, right.isLessThan())
            assertEquals(left.isMoreThan, right.isMoreThan())
            for (i in sourceUnits.indices) {
                assertEquals(left.isSet(sourceUnits[i]), right.isSet(TimeUnit.units[i]))
                assertEquals(left.getCount(sourceUnits[i]), right.getCount(TimeUnit.units[i]))
            }
        }
    }
}
