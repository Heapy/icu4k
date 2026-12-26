// SPDX-License-Identifier: Unicode-3.0
@file:Suppress("DEPRECATION")

package io.github.heapy.icu4k.text

import com.ibm.icu.text.ChineseDateFormat as J
import com.ibm.icu.text.ChineseDateFormatSymbols as JSymbols
import com.ibm.icu.util.ULocale as JLocale
import io.github.heapy.icu4k.util.TimeZone
import io.github.heapy.icu4k.util.ULocale
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.util.Date
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class ChineseDateFormatOracleTest {
    @Test
    fun compareCyclesMonthsParsingAndNumericOverrides() {
        for (locale in listOf("zh", "zh_Hant", "ja", "en", "fr", "vi")) {
            val a = JSymbols(JLocale(locale))
            val b = ChineseDateFormatSymbols(ULocale(locale))
            for (leap in 0..1) assertEquals(a.getLeapMonth(leap), b.getLeapMonth(leap), locale)
            for ((pattern, override) in listOf("G y MMMM d" to null, "U-M-d" to null, "r MMM d" to "d=hanidec")) {
                val j = J(pattern, override, JLocale(locale))
                val k = ChineseDateFormat(pattern, override, ULocale(locale))
                j.timeZone = com.ibm.icu.util.TimeZone.GMT_ZONE
                k.setTimeZone(TimeZone.GMT_ZONE)
                for (millis in listOf(-2208988800000L, 0L, 1679443200000L, 1707566400000L, 1753488000000L)) {
                    val date = Date(millis)
                    val text = j.format(date)
                    assertEquals(text, k.format(date), "$locale $pattern $date")
                    val p = java.text.ParsePosition(0)
                    val q = ParsePosition(0)
                    assertEquals(j.parse(text, p), k.parse(text, q), "$locale $pattern $text")
                    assertEquals(p.index, q.index)
                    assertEquals(p.errorIndex, q.errorIndex)
                }
            }
        }
    }

    @Test
    fun leapFieldRestoresCanonicalInstance() {
        val field = ChineseDateFormat.Field.IS_LEAP_MONTH
        val bytes = ByteArrayOutputStream().also { ObjectOutputStream(it).use { out -> out.writeObject(field) } }
        assertSame(field, ObjectInputStream(ByteArrayInputStream(bytes.toByteArray())).use { it.readObject() })
    }
}
