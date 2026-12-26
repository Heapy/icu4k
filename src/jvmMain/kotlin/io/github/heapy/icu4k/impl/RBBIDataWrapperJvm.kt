// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import io.github.heapy.icu4k.util.BinaryBuffer
import java.io.DataOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

fun RBBIDataWrapper.RBBIStateTable.put(output: DataOutputStream): Int {
    val bytes = toBinary()
    output.write(bytes)
    return bytes.size
}

internal fun <T> ByteBuffer.readBreakData(read: (BinaryBuffer) -> T): T {
    val buffer = BinaryBuffer(JvmByteBufferStorage(asReadOnlyBuffer()))
    buffer.limit = limit()
    buffer.position = position()
    buffer.order = if (order() == ByteOrder.LITTLE_ENDIAN) BinaryBuffer.ByteOrder.LITTLE_ENDIAN else BinaryBuffer.ByteOrder.BIG_ENDIAN
    return try {
        read(buffer)
    } finally {
        position(buffer.position)
        order(if (buffer.order == BinaryBuffer.ByteOrder.LITTLE_ENDIAN) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN)
    }
}

fun RBBIDataWrapper.Companion.get(bytes: ByteBuffer): RBBIDataWrapper = bytes.readBreakData { get(it) }
