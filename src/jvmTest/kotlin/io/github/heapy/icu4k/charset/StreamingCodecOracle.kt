package io.github.heapy.icu4k.charset

import com.ibm.icu.charset.CharsetDecoderICU as IcuDecoder
import com.ibm.icu.charset.CharsetEncoderICU as IcuEncoder
import com.ibm.icu.charset.CharsetICU as IcuCharset
import io.github.heapy.icu4k.util.BinaryBuffer
import java.lang.reflect.InvocationTargetException
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.IntBuffer
import java.nio.charset.CodingErrorAction
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

/** Compare each call to the ICU streaming API, including input consumption and delayed output. */
internal class StreamingCodecOracle(
    val name: String,
    val decoder: () -> CharsetDecoderRuntime,
    val encoder: () -> CharsetEncoderRuntime,
) {
    val reference = IcuCharset.forNameICU(name) as IcuCharset
    private val decode = IcuDecoder::class.java.getDeclaredMethod(
        "decode", ByteBuffer::class.java, CharBuffer::class.java, IntBuffer::class.java, Boolean::class.javaPrimitiveType,
    ).apply { isAccessible = true }
    private val encode = IcuEncoder::class.java.getDeclaredMethod(
        "encode", CharBuffer::class.java, ByteBuffer::class.java, IntBuffer::class.java, Boolean::class.javaPrimitiveType,
    ).apply { isAccessible = true }

    private val decoderFields = listOf(
        "toUnicodeStatus", "toUBytesBegin", "toULength", "charErrorBufferLength", "charErrorBufferBegin",
        "invalidCharLength", "preToUBegin", "preToULength", "preToUFirstLength", "mode",
        "toUBytesArray", "charErrorBufferArray", "invalidCharBuffer", "preToUArray",
    ).map { IcuDecoder::class.java.getDeclaredField(it).apply { isAccessible = true } }
    private val encoderFields = listOf(
        "errorBufferLength", "fromUnicodeStatus", "fromUChar32", "preFromUFirstCP",
        "preFromUBegin", "preFromULength", "invalidUCharLength", "useSubChar1", "useFallback",
        "errorBuffer", "preFromUArray", "invalidUCharBuffer",
    ).map { IcuEncoder::class.java.getDeclaredField(it).apply { isAccessible = true } }

    private fun state(reference: Any, port: Any, label: String) {
        val fields = if (port is CharsetDecoderRuntime) decoderFields else encoderFields
        val values = when (port) {
            is CharsetDecoderRuntime -> with(port) {
                arrayOf(toUnicodeStatus, toUBytesBegin, toULength, charErrorBufferLength, charErrorBufferBegin,
                    invalidCharLength, preToUBegin, preToULength, preToUFirstLength, mode,
                    toUBytesArray, charErrorBufferArray, invalidCharBuffer, preToUArray)
            }
            is CharsetEncoderRuntime -> with(port) {
                arrayOf(errorBufferLength, fromUnicodeStatus, fromUChar32, preFromUFirstCP,
                    preFromUBegin, preFromULength, invalidUCharLength, useSubChar1, useFallback,
                    errorBuffer, preFromUArray, invalidUCharBuffer)
            }
            else -> error("unknown codec")
        }
        for ((i, field) in fields.withIndex()) {
            val value = field.get(reference)
            val actual = values[i]
            val equal = when (value) {
                is ByteArray -> value.contentEquals(actual as ByteArray)
                is CharArray -> value.contentEquals(actual as CharArray)
                is Number -> value.toInt() == actual
                else -> value == actual
            }
            if (!equal) {
                val message = "$label ${field.name}"
                when (value) {
                    is ByteArray -> assertContentEquals(value, actual as ByteArray, message)
                    is CharArray -> assertContentEquals(value, actual as CharArray, message)
                    else -> assertEquals(value, actual, message)
                }
            }
        }
    }

    private fun outcome(action: () -> Any?): String = try {
        action().toString()
    } catch (failure: Exception) {
        when (val e = if (failure is InvocationTargetException) failure.targetException else failure) {
            is java.nio.BufferOverflowException, is CharsetBufferOverflowException -> "throw:overflow"
            is java.nio.BufferUnderflowException, is CharsetBufferUnderflowException -> "throw:underflow"
            is java.nio.ReadOnlyBufferException, is CharsetReadOnlyBufferException -> "throw:readonly"
            is IllegalArgumentException -> "throw:argument"
            is IndexOutOfBoundsException -> "throw:bounds"
            is IllegalStateException -> "throw:state"
            is NullPointerException -> "throw:null"
            else -> throw e
        }
    }

    private fun javaAction(action: CharsetCodingErrorAction) = when (action) {
        CharsetCodingErrorAction.REPORT -> CodingErrorAction.REPORT
        CharsetCodingErrorAction.REPLACE -> CodingErrorAction.REPLACE
        CharsetCodingErrorAction.IGNORE -> CodingErrorAction.IGNORE
    }

    fun decode(
        input: ByteArray, split: Int, capacity: Int, action: CharsetCodingErrorAction,
        withOffsets: Boolean = true, readOnly: Boolean = false, emptyFirst: Boolean = true,
    ) {
        val oracle = reference.newDecoder() as IcuDecoder
        val port = decoder()
        oracle.reset()
        port.reset()
        val policy = javaAction(action)
        oracle.onMalformedInput(policy).onUnmappableCharacter(policy)
        port.onMalformedInput(action).onUnmappableCharacter(action)
        val label = "$name decode ${input.take(20).map { it.toInt() and 255 }} $split/$capacity $action $withOffsets"
        var next = 0
        do {
            val end = minOf(next + split, input.size)
            val chunk = input.copyOfRange(next, end)
            val src = ByteBuffer.wrap(chunk).let { if (readOnly) it.asReadOnlyBuffer() else it }
            val source = BinaryBuffer(chunk.copyOf(), isReadOnly = readOnly)
            val flush = end == input.size
            for (call in 0 until 96) {
                val cap = if (emptyFirst && call == 0) 0 else capacity
                val out = CharBuffer.allocate(cap)
                val target = CharsetCharBuffer(CharArray(cap))
                val off = if (withOffsets) IntBuffer.allocate(cap) else null
                val offsets = if (withOffsets) CharsetIntBuffer(IntArray(cap)) else null
                val expected = outcome { decode.invoke(oracle, src, out, off, flush) }
                val result = outcome { port.decode(source, target, offsets, flush) }
                val step = "$label at $next call $call"
                assertEquals(expected, result, step)
                assertEquals(src.position(), source.position, step)
                assertEquals(out.position(), target.position, step)
                assertContentEquals(out.array(), target.array, step)
                assertEquals(off?.position(), offsets?.position, step)
                if (off != null) assertContentEquals(off.array(), offsets!!.array, step)
                state(oracle, port, step)
                if (expected == "UNDERFLOW") break
                if (expected != "OVERFLOW") return
                check(call < 95) { step }
            }
            next = end
        } while (next < input.size)
    }

    fun encode(
        input: String, split: Int, capacity: Int, action: CharsetCodingErrorAction,
        withOffsets: Boolean = true, fallback: Boolean = false, readOnly: Boolean = false, emptyFirst: Boolean = true,
    ) {
        val oracle = reference.newEncoder() as IcuEncoder
        val port = encoder()
        oracle.reset()
        port.reset()
        val policy = javaAction(action)
        oracle.onMalformedInput(policy).onUnmappableCharacter(policy)
        oracle.setFallbackUsed(fallback)
        port.onMalformedInput(action).onUnmappableCharacter(action)
        port.setFallbackUsed(fallback)
        val label = "$name encode ${input.take(20).map { it.code }} $split/$capacity $action $withOffsets $fallback"
        var next = 0
        do {
            val end = minOf(next + split, input.length)
            val chunk = input.substring(next, end).toCharArray()
            val src = CharBuffer.wrap(chunk).let { if (readOnly) it.asReadOnlyBuffer() else it }
            val source = CharsetCharBuffer(chunk.copyOf(), isReadOnly = readOnly)
            val flush = end == input.length
            for (call in 0 until 96) {
                val cap = if (emptyFirst && call == 0) 0 else capacity
                val out = ByteBuffer.allocate(cap)
                val target = BinaryBuffer(ByteArray(cap))
                val off = if (withOffsets) IntBuffer.allocate(cap) else null
                val offsets = if (withOffsets) CharsetIntBuffer(IntArray(cap)) else null
                val expected = outcome { encode.invoke(oracle, src, out, off, flush) }
                val result = outcome { port.encode(source, target, offsets, flush) }
                val step = "$label at $next call $call"
                assertEquals(expected, result, step)
                assertEquals(src.position(), source.position, step)
                assertEquals(out.position(), target.position, step)
                assertContentEquals(out.array(), target.bytes, step)
                assertEquals(off?.position(), offsets?.position, step)
                if (off != null) assertContentEquals(off.array(), offsets!!.array, step)
                state(oracle, port, step)
                if (expected == "UNDERFLOW") break
                if (expected != "OVERFLOW") return
                check(call < 95) { step }
            }
            next = end
        } while (next < input.length)
    }

    fun compareStreams(texts: List<String>, bytes: List<ByteArray>, testFallback: Boolean = false) {
        for (split in listOf(1, 2, 5, 64)) for (capacity in listOf(1, 2, 3, 5, 64)) {
            for (action in CharsetCodingErrorAction.entries) for (offsets in listOf(false, true)) {
                for (text in texts) {
                    encode(text, split, capacity, action, offsets, readOnly = split == 2)
                    if (testFallback) encode(text, split, capacity, action, offsets, fallback = true, readOnly = split == 2)
                }
                for (input in bytes) decode(input, split, capacity, action, offsets, readOnly = split == 2)
            }
        }
    }
}
