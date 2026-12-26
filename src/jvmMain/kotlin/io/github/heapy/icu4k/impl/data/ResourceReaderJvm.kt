// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.data

import io.github.heapy.icu4k.text.CharsetInput
import io.github.heapy.icu4k.util.ICUUncheckedIOException
import java.io.IOException
import java.io.InputStream

private class StreamInput(private val stream: InputStream) : CharsetInput {
    override fun mark(readLimit: Int) = stream.mark(readLimit)
    override fun reset() = io { stream.reset() }
    override fun read(destination: ByteArray, offset: Int, length: Int): Int =
        io { stream.read(destination, offset, length) }
    override fun close() = io { stream.close() }

    private inline fun <T> io(action: () -> T): T = try {
        action()
    } catch (failure: IOException) {
        throw ICUUncheckedIOException(failure)
    }
}

@Suppress("FunctionName")
fun ResourceReader(input: InputStream, resourceName: String, encoding: String? = null): ResourceReader =
    ResourceReader(StreamInput(input), resourceName, encoding)

@Suppress("FunctionName")
fun ResourceReader(rootClass: Class<*>, resourceName: String, encoding: String? = null): ResourceReader =
    ResourceReader(resourceName, encoding) {
        StreamInput(rootClass.getResourceAsStream(resourceName) ?: throw IllegalArgumentException("Can't open $resourceName"))
    }
