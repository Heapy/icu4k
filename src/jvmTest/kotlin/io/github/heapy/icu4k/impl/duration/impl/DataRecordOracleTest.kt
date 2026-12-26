// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.duration.impl

import com.ibm.icu.impl.duration.impl.DataRecord as Source
import com.ibm.icu.impl.duration.impl.XMLRecordReader as SourceReader
import com.ibm.icu.impl.duration.impl.XMLRecordWriter as SourceWriter
import io.github.heapy.icu4k.impl.data.DurationResourceData
import java.io.StringReader
import java.io.StringWriter
import kotlin.test.Test
import kotlin.test.assertEquals

class DataRecordOracleTest {
    @Test
    fun resourcesAndCanonicalSerialization() {
        fun source(name: String) = Source::class.java.getResourceAsStream("data/$name")!!.bufferedReader().use { it.readText() }
        // ICU exposes public methods whose parameter interfaces are package-private.
        val read = Source::class.java.methods.single { it.name == "read" }
        val write = Source::class.java.methods.single { it.name == "write" }
        val index = source("index.txt")
        assertEquals(index, DurationResourceData.read("index.txt"))
        for (locale in index.lineSequence().filter { it.isNotBlank() && !it.startsWith('#') }) {
            val name = "pfd_$locale.xml"
            val xml = source(name)
            assertEquals(xml, DurationResourceData.read(name), locale)
            val a = read.invoke(null, locale, SourceReader(StringReader(xml)))
            val b = DataRecord.read(locale, XMLRecordReader(xml))
            val dest = StringWriter()
            write.invoke(a, SourceWriter(dest))
            assertEquals(dest.toString(), buildString { b.write(XMLRecordWriter(this)) }, locale)
        }
    }
}
