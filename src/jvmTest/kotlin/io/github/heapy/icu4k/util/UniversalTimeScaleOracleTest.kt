@file:Suppress("DEPRECATION")
package io.github.heapy.icu4k.util

import com.ibm.icu.math.BigDecimal as SourceDecimal
import com.ibm.icu.util.UniversalTimeScale as Source
import io.github.heapy.icu4k.math.BigDecimal
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class UniversalTimeScaleOracleTest {
    private fun outcome(block: () -> Long): Any = try {
        block()
    } catch (e: IllegalArgumentException) {
        e.message.orEmpty()
    }

    @Test fun everyScaleParameterAndBothSidesOfAllLimits() {
        val port = UniversalTimeScale
        for (scale in -1..10) for (value in -1..11) {
            assertEquals(outcome { Source.getTimeScaleValue(scale, value) },
                outcome { port.getTimeScaleValue(scale, value) }, "$scale $value")
        }
        val random = Random(458)
        for (scale in 0..9) {
            fun compare(t: Long) {
                assertEquals(outcome { Source.from(t, scale) }, outcome { port.from(t, scale) }, "from $t $scale")
                assertEquals(outcome { Source.toLong(t, scale) }, outcome { port.toLong(t, scale) }, "to $t $scale")
            }
            for (value in 0..10) {
                val n = Source.getTimeScaleValue(scale, value)
                for (delta in -2L..2L) {
                    compare(n + delta)
                    compare(-n + delta)
                }
            }
            repeat(1000) { compare(random.nextLong()) }
        }
    }

    @Test fun exactDecimalScalingAndRounding() {
        for (scale in 0..9) {
            for (t in listOf(Long.MIN_VALUE, -1L, 0L, 1L, Long.MAX_VALUE)) {
                assertEquals(Source.bigDecimalFrom(t, scale).toString(), UniversalTimeScale.bigDecimalFrom(t, scale).toString())
                assertEquals(Source.toBigDecimal(t, scale).toString(), UniversalTimeScale.toBigDecimal(t, scale).toString())
            }
            for (d in listOf(-1.1, -0.0, 0.00001, 1.0, 12345.625, 1e30, Double.MIN_VALUE)) {
                assertEquals(Source.bigDecimalFrom(d, scale).toString(),
                    UniversalTimeScale.bigDecimalFrom(d, scale).toString(), "$d $scale")
            }
            for (decimal in listOf("0.00", "42", "-5000.0001", "1.5E+50", "863991234567890123456789.34567")) {
                val left = SourceDecimal(decimal)
                val right = BigDecimal(decimal)
                assertEquals(Source.bigDecimalFrom(left, scale).toString(), UniversalTimeScale.bigDecimalFrom(right, scale).toString())
                assertEquals(Source.toBigDecimal(left, scale).toString(), UniversalTimeScale.toBigDecimal(right, scale).toString())
                assertEquals(Source.toBigDecimalTrunc(left, scale).toString(),
                    UniversalTimeScale.toBigDecimalTrunc(right, scale).toString())
            }
        }
    }
}
