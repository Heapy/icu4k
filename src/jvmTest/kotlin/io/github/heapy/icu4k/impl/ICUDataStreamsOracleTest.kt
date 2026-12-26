// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import com.ibm.icu.impl.ICUBinary as JavaBinary
import com.ibm.icu.impl.ICUData as JavaData
import io.github.heapy.icu4k.util.MissingResourceException
import java.io.ByteArrayInputStream
import java.io.IOException
import kotlin.test.*

class ICUDataStreamsOracleTest {
    @Test fun lookupThroughClassAndLoader() {
        val path = "${ICUData.ICU_BASE_NAME}/icuver.res"
        val expected = JavaData.getRequiredStream("/$path").use { it.readBytes() }
        val type = JavaBinary::class.java
        for (stream in listOf(ICUData.getRequiredStream("/$path"), ICUData.getRequiredStream("data/icudata/icuver.res"),
            ICUData.getRequiredStream(type, "/$path"), ICUData.getRequiredStream(type.classLoader, path))) {
            assertContentEquals(expected, stream.use { it.readBytes() })
        }
        assertNull(ICUData.getStream("missing.zzzz"))
        assertFailsWith<MissingResourceException> { ICUData.getRequiredStream(type, "missing.zzzz") }
        assertFailsWith<MissingResourceException> { ICUData.getRequiredStream(type.classLoader, "missing.zzzz") }
        assertFailsWith<MissingResourceException> { ICUData.getRequiredStream("missing.zzzz") }
    }

    private class Source(bytes: ByteArray, val estimate: Int) : ByteArrayInputStream(bytes) {
        var closed = false
        override fun available() = estimate
        override fun close() { closed = true }
    }

    @Test fun estimatesAndCloseOnReadFailure() {
        for (length in listOf(0, 1, 128, 129, 10_000, 32_769)) for (estimate in listOf(0, 1, 33, 100, length)) {
            val bytes = ByteArray(length) { it.toByte() }
            val expected = JavaBinary.getByteBufferFromInputStreamAndCloseStream(Source(bytes, estimate))
            val input = Source(bytes, estimate)
            val actual = ICUBinary.getByteBufferFromInputStreamAndCloseStream(input)
            assertTrue(input.closed)
            assertEquals(expected.capacity(), actual.capacity())
            assertEquals(expected, actual)
        }
        var closed = false
        val failing = object : java.io.InputStream() {
            override fun read(): Int = throw IOException()
            override fun close() { closed = true }
        }
        assertFailsWith<IOException> { ICUBinary.getByteBufferFromInputStreamAndCloseStream(failing) }
        assertTrue(closed)
    }
}
