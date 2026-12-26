// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

import com.ibm.icu.util.VTimeZone as Source
import java.io.StringReader
import java.io.StringWriter
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class VTimeZoneOracleTest {
    private val reference = 1_704_067_200_000L

    @Test
    fun fullPartialAndSimpleComponentsForEveryZone() {
        for (id in TimeZone.getAvailableIDs() + arrayOf("GMT+05:45", "GMT-003015", "Invalid/Zone")) {
            val a = Source.create(id)
            val b = VTimeZone.create(id)
            assertEquals(a == null, b == null, id)
            if (a == null || b == null) continue
            assertEquals(a.id, b.getID(), id)
            val last = Date(1_701_234_567_890L)
            a.setTZURL("https://example.test/$id")
            b.setTZURL(a.getTZURL())
            a.lastModified = last
            b.setLastModified(last)
            for (mode in 0..2) {
                val expected = StringWriter()
                val actual = StringBuilder()
                when (mode) {
                    0 -> {
                        a.write(expected)
                        b.write(actual)
                    }
                    1 -> {
                        a.write(expected, reference)
                        b.write(actual, reference)
                    }
                    else -> {
                        a.writeSimple(expected, reference)
                        b.writeSimple(actual, reference)
                    }
                }
                val label = "$id mode=$mode"
                assertEquals(expected.toString(), actual.toString(), label)
                val parsed = Source.create(StringReader(expected.toString()))
                val local = VTimeZone.parse(actual)
                assertEquals(parsed == null, local == null, label)
                if (parsed != null && local != null) {
                    assertEquals(parsed.timeZoneRules.map { it.toString() }, local.getTimeZoneRules().map { it.toString() }, label)
                    for (t in listOf(-2208988800000L, 0L, reference, 1720000000000L, 4102444800000L)) {
                        val left = IntArray(2)
                        val right = IntArray(2)
                        parsed.getOffset(t, false, left)
                        local.getOffset(t, false, right)
                        assertContentEquals(left, right, "$label $t")
                        assertEquals(parsed.getNextTransition(t, false)?.time, local.getNextTransition(t, false)?.getTime(), "$label $t")
                    }
                }
            }
        }
    }

    @Test
    fun readerStopsAtComponentBoundary() {
        val text = buildString { VTimeZone.create("Europe/Warsaw")!!.writeSimple(this, reference) }
        val reader = StringReader(text + text + "next")
        assertNotNull(VTimeZone.create(reader))
        assertNotNull(VTimeZone.create(reader))
        assertEquals('n'.code, reader.read())
    }
}
