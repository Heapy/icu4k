// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.duration

import com.ibm.icu.impl.duration.BasicPeriodFormatterService as SourceService
import io.github.heapy.icu4k.util.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals

class DurationFormatterOracleTest {
    @Test
    fun defaultAndCustomComponentsAcrossAllResourceLocales() {
        val source = SourceService.getInstance()
        val service = BasicPeriodFormatterService.getInstance()
        assertEquals(source.availableLocaleNames.toList(), service.getAvailableLocaleNames().toList())
        for (locale in service.getAvailableLocaleNames()) for (n in 0..4) {
            val left = source.newDurationFormatterFactory().setLocale(locale)
            val right = service.newDurationFormatterFactory().setLocale(locale)
            if (n > 0) {
                left.setPeriodBuilder(source.newPeriodBuilderFactory().setLocale(locale).getMultiUnitBuilder(n))
                right.setPeriodBuilder(service.newPeriodBuilderFactory().setLocale(locale).getMultiUnitBuilder(n))
            }
            val a = left.formatter.withTimeZone(java.util.TimeZone.getTimeZone("Asia/Tokyo"))
            val b = right.getFormatter().withTimeZone(TimeZone.getTimeZone("Asia/Tokyo"))
            for (ms in listOf(0L, 1, 999, 1000, 1250, 150_000, 5_549_501, 86_400_000, 4_192_389_632, 97_822_155_237)) {
                for (value in listOf(ms, -ms)) {
                    assertEquals(a.formatDurationFrom(value, 0), b.formatDurationFrom(value, 0), "$locale $n $value")
                }
            }
        }
    }
}
