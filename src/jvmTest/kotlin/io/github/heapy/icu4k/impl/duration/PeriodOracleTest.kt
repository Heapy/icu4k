// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.duration

import com.ibm.icu.impl.duration.Period as Source
import com.ibm.icu.impl.duration.TimeUnit as JUnit
import kotlin.test.Test
import kotlin.test.assertEquals

class PeriodOracleTest {
    @Test
    fun countQuantizationAndLimitHashAcrossUnits() {
        for (unit in TimeUnit.units) {
            val source = generateSequence(JUnit.YEAR) { it.smaller() }.elementAt(unit.ordinal())
            assertEquals(source.toString(), unit.toString())
            assertEquals(source.ordinal(), unit.ordinal())
            for (count in listOf(0f, 0.0001f, 0.33333f, 1.2349f, 2.50f, 4294.12f, Float.MAX_VALUE, Float.NaN)) {
                val a = Source.at(count, source)
                val b = Period.at(count, unit)
                assertEquals(a.getCount(source), b.getCount(unit))
                assertEquals(a.isSet(source), b.isSet(unit))
                assertEquals(a.isSet, b.isSet())
                assertEquals(a.hashCode(), b.hashCode())
                assertEquals(a.inFuture().moreThan().hashCode(), b.inFuture().moreThan().hashCode())
                assertEquals(a.lessThan().inPast(false).hashCode(), b.lessThan().inPast(false).hashCode())
            }
        }
    }
}
