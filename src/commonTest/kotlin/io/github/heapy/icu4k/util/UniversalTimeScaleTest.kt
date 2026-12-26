package io.github.heapy.icu4k.util

import io.github.heapy.icu4k.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class UniversalTimeScaleTest {
    @Test fun unixEpochAcrossAllTenScales() = with(UniversalTimeScale) {
        val epoch = 621_355_968_000_000_000L
        val values = longArrayOf(
            0, 0, 0, 116_444_736_000_000_000, epoch, 2_082_844_800, -978_307_200, 25_568, 25_568, 0,
        )
        for (scale in values.indices) {
            assertEquals(epoch, from(values[scale], scale))
            assertEquals(values[scale], toLong(epoch, scale))
        }
    }

    @Test fun exactHalfTicksRoundOutwardsAndBoundsAreChecked() = with(UniversalTimeScale) {
        val offset = getTimeScaleValue(JAVA_TIME, EPOCH_OFFSET_VALUE)
        assertEquals(-offset, toLong(-4999, JAVA_TIME))
        assertEquals(-offset - 1, toLong(-5000, JAVA_TIME))
        assertEquals(-offset + 1, toLong(5000, JAVA_TIME))
        assertEquals(Long.MIN_VALUE, toLong(Long.MIN_VALUE, DOTNET_DATE_TIME))
        assertEquals(860_201_606_885L, toLong(Long.MAX_VALUE, UNIX_TIME))
        assertEquals("621355968015000000.0", bigDecimalFrom(BigDecimal("1.5"), UNIX_TIME).toString())
        assertFailsWith<IllegalArgumentException> { from(Long.MAX_VALUE, JAVA_TIME) }
        assertFailsWith<IllegalArgumentException> { toLong(Long.MIN_VALUE, JAVA_TIME) }
        assertFailsWith<IllegalArgumentException> { getTimeScaleValue(10, UNITS_VALUE) }
        assertFailsWith<IllegalArgumentException> { getTimeScaleValue(0, -1) }
        Unit
    }
}
