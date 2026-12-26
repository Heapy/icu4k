// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import com.ibm.icu.text.DurationFormat as SourceFormat
import com.ibm.icu.util.ULocale as SourceLocale
import io.github.heapy.icu4k.impl.duration.BasicPeriodFormatterService
import io.github.heapy.icu4k.util.ULocale
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import javax.xml.datatype.DatatypeFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class DurationFormatOracleTest {
    @Suppress("DEPRECATION")
    @Test
    fun javaXmlAndLongInputsAcrossResourceLocales() {
        val factory = DatatypeFactory.newInstance()
        val inputs = listOf("PT0S", "PT1.5S", "-P2DT0H5M1.5S", "P1Y2M", "P1DT0S", "P1DT0.25S", "PT1.001S",
            "P12Y0M0DT0H0M0S", "-PT0H0M34.700S", "PT45M", "P4D").map { factory.newDuration(it) }
        for (locale in BasicPeriodFormatterService.getInstance().getAvailableLocaleNames()) {
            val a = SourceFormat.getInstance(SourceLocale(locale))
            val b = DurationFormat.getInstance(ULocale(locale))
            for (input in inputs + listOf(-12345L, 0L, 3_600_000L, 7_200_000L)) {
                assertEquals(a.format(input), b.format(input), "$locale $input")
            }
        }
        val en = DurationFormat.getInstance(ULocale.ENGLISH)
        val buffer = StringBuffer("Prefix ")
        assertSame(buffer, en.format(factory.newDuration("PT0.5S"), buffer, java.text.FieldPosition(0)))
        assertEquals("Prefix 500 milliseconds", buffer.toString())
    }

    @Test
    fun rebuildTransientFormattersAfterSerialization() {
        val fr = DurationFormat.getInstance(ULocale.FRENCH)
        val bytes = ByteArrayOutputStream()
        ObjectOutputStream(bytes).use { it.writeObject(fr) }
        val copy = ObjectInputStream(ByteArrayInputStream(bytes.toByteArray())).use { it.readObject() as DurationFormat }
        assertEquals(fr.getLocale(ULocale.ACTUAL_LOCALE), copy.getLocale(ULocale.ACTUAL_LOCALE))
        assertEquals(fr.format(600_000L), copy.format(600_000L))
        assertEquals(fr.format(XmlDuration(days = 2)), copy.format(XmlDuration(days = 2)))
    }
}
