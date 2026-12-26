// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2006-2014, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.util.BinaryBuffer

/** Stateful byte-to-Unicode conversion. Use a separate decoder per input stream. */
class CharsetDecoderICU internal constructor(
    private val owner: CharsetICU,
    internal val runtime: CharsetDecoderRuntime,
    private val maxChars: Float,
) {
    fun charset(): CharsetICU = owner
    fun maxBytesPerChar(): Float = runtime.maxBytesPerChar.toFloat()
    fun averageCharsPerByte(): Float = 1f / maxChars
    fun maxCharsPerByte(): Float = maxChars
    fun replacement(): String = runtime.replacement
    fun replaceWith(value: String) = apply { runtime.replaceWith(value) }
    fun malformedInputAction(): CharsetCodingErrorAction = runtime.malformedInputAction
    fun unmappableCharacterAction(): CharsetCodingErrorAction = runtime.unmappableCharacterAction
    fun onMalformedInput(action: CharsetCodingErrorAction) = apply { runtime.onMalformedInput(action) }
    fun onUnmappableCharacter(action: CharsetCodingErrorAction) = apply { runtime.onUnmappableCharacter(action) }

    fun setToUCallback(error: CharsetCoderResult, callback: CharsetCallback.Decoder, context: Any?) {
        runtime.setToUCallback(error, { _, ctx, source, target, offsets, buffer, length, result ->
            callback.call(this, ctx, source, target, offsets, buffer, length, result)
        }, context)
    }

    fun reset() = apply { runtime.reset() }
    fun flush(target: CharsetCharBuffer): CharsetCoderResult = runtime.flush(target)

    /** Supply only new input after underflow. Retry overflow with the unconsumed source and a fresh target. */
    fun decode(
        source: BinaryBuffer, target: CharsetCharBuffer, offsets: CharsetIntBuffer? = null, flush: Boolean = false,
    ): CharsetCoderResult = runtime.decode(source, target, offsets, flush)

    /** Convert a complete array, resetting any previous stream. Reports errors unless configured otherwise. */
    fun decode(bytes: ByteArray): String {
        reset()
        if (bytes.isEmpty()) return ""
        val source = BinaryBuffer(bytes)
        var target = CharsetCharBuffer(CharArray((bytes.size * averageCharsPerByte()).toInt()))
        var flushing = false
        while (true) {
            val result = if (flushing) flush(target) else runtime.decodeNioLoop(source, target)
            when {
                result.isOverflow() -> {
                    val buffer = target.array.copyOf(growCharsetBuffer(target.capacity))
                    target = CharsetCharBuffer(buffer).also { it.position = target.position }
                }
                result.isError() -> throw CharsetCodingException(result)
                flushing -> return target.array.concatToString(0, target.position)
                source.remaining > 0 -> {
                    // NIO reports unconsumed final input before the ICU flush callback handles pending bytes.
                    if (malformedInputAction() == CharsetCodingErrorAction.REPORT) {
                        throw CharsetCodingException(CharsetCoderResult.malformedForLength(source.remaining))
                    }
                    source.position = source.limit
                }
                else -> flushing = true
            }
        }
    }
}
