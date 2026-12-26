// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.duration.impl

import io.github.heapy.icu4k.impl.data.DurationResourceData
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DataRecordTest {
    private fun serialize(record: DataRecord): String = buildString { record.write(XMLRecordWriter(this)) }

    @Test
    fun roundTripAllDurationRecords() {
        val locales = DurationResourceData.read("index.txt").lineSequence().filter { it.isNotBlank() && !it.startsWith('#') }.toList()
        assertEquals(15, locales.size)
        for (locale in locales) {
            val text = DurationResourceData.read("pfd_$locale.xml")
            val record = DataRecord.read(locale, XMLRecordReader(text))
            assertEquals(8, record.pluralNames!!.size, locale)
            val xml = serialize(record)
            assertEquals(xml, serialize(DataRecord.read(locale, XMLRecordReader(xml))), locale)
        }
    }

    @Test
    fun characterEntitiesAndOptionalFields() {
        val input = XMLRecordReader("<D><x> &lt;&amp;&gt;&#x41;&#66;&quot;&apos;\t  </x><flag>true</flag></D>")
        assertTrue(input.open("D"))
        assertNull(input.string("missing"))
        assertEquals(" <&>AB\"' ", input.string("x"))
        assertTrue(input.bool("flag"))
        assertTrue(input.close())
        assertFalse(input.close())
        assertEquals(" &lt; &amp; ", XMLRecordWriter.normalize("\t<   &\n"))
        val text = buildString {
            val output = XMLRecordWriter(this)
            output.boolArray("b", booleanArrayOf(false, true))
            output.stringArray("s", arrayOf("one", null, "two", ""))
            output.namedIndexArray("p", arrayOf("PAST", "FUTURE"), intArrayOf(1, -1, 0))
            assertFalse(output.close())
        }
        val reader = XMLRecordReader(text)
        assertContentEquals(booleanArrayOf(false, true), reader.boolArray("b"))
        assertContentEquals(arrayOf("one", null, "two", ""), reader.stringArray("s"))
        assertContentEquals(intArrayOf(1, -1, 0), reader.namedIndexArray("p", arrayOf("PAST", "FUTURE")))
        assertFailsWith<IllegalStateException> { DataRecord.read("bad", XMLRecordReader("<incomplete>")) }
    }
}
