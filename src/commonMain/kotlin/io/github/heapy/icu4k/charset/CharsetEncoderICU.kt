// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2006-2013, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.util.BinaryBuffer

/** Stateful Unicode-to-byte conversion. Use a separate encoder per input stream. */
class CharsetEncoderICU internal constructor(
    private val owner: CharsetICU,
    internal val runtime: CharsetEncoderRuntime,
    private val minBytes: Int,
) {
    fun charset(): CharsetICU = owner
    fun maxBytesPerChar(): Float = runtime.maxBytesPerChar.toFloat()
    fun averageBytesPerChar(): Float = ((minBytes + runtime.maxBytesPerChar) / 2).toFloat()
    fun maxCharsPerByte(): Float = runtime.maxCharsPerByte
    fun replacement(): ByteArray = runtime.replacement
    fun replaceWith(value: ByteArray) = apply { runtime.replaceWith(value) }
    fun isLegalReplacement(value: ByteArray?): Boolean = runtime.isLegalReplacement(value)
    fun isFallbackUsed(): Boolean = runtime.isFallbackUsed()
    fun setFallbackUsed(value: Boolean) = apply { runtime.setFallbackUsed(value) }
    fun malformedInputAction(): CharsetCodingErrorAction = runtime.malformedInputAction
    fun unmappableCharacterAction(): CharsetCodingErrorAction = runtime.unmappableCharacterAction
    fun onMalformedInput(action: CharsetCodingErrorAction) = apply { runtime.onMalformedInput(action) }
    fun onUnmappableCharacter(action: CharsetCodingErrorAction) = apply { runtime.onUnmappableCharacter(action) }
    fun setFromUContext(context: Any?) { runtime.fromUContext = context }

    fun setFromUCallback(error: CharsetCoderResult, callback: CharsetCallback.Encoder, context: Any?) {
        runtime.setFromUCallback(error, { _, ctx, source, target, offsets, buffer, length, cp, result ->
            callback.call(this, ctx, source, target, offsets, buffer, length, cp, result)
        }, context)
    }

    fun reset() = apply { runtime.reset() }
    fun flush(target: BinaryBuffer): CharsetCoderResult = runtime.flush(target)

    /** Supply only new input after underflow. Retry overflow with the unconsumed source and a fresh target. */
    fun encode(
        source: CharsetCharBuffer, target: BinaryBuffer, offsets: CharsetIntBuffer? = null, flush: Boolean = false,
    ): CharsetCoderResult = runtime.encode(source, target, offsets, flush)

    /** Convert a complete string, resetting any previous stream. Reports errors unless configured otherwise. */
    fun encode(text: String): ByteArray {
        reset()
        if (text.isEmpty()) return byteArrayOf()
        val source = CharsetCharBuffer(text.toCharArray(), isReadOnly = true)
        var target = BinaryBuffer(ByteArray((text.length * averageBytesPerChar()).toInt()))
        var flushing = false
        while (true) {
            var result = if (flushing) flush(target) else runtime.encodeNioLoop(source, target)
            if (!flushing && result.isUnderflow() && source.hasRemaining()) {
                result = CharsetCoderResult.malformedForLength(source.remaining)
                if (malformedInputAction() == CharsetCodingErrorAction.REPLACE) {
                    val bytes = replacement()
                    if (target.remaining < bytes.size) result = CharsetCoderResult.OVERFLOW
                    else for (b in bytes) target.putCharsetByte(b)
                }
                if (!result.isOverflow() && malformedInputAction() != CharsetCodingErrorAction.REPORT) {
                    source.position = source.limit
                    continue
                }
            }
            when {
                result.isOverflow() -> {
                    val buffer = target.bytes.copyOf(growCharsetBuffer(target.capacity))
                    target = BinaryBuffer(buffer).also { it.position = target.position }
                }
                result.isError() -> throw CharsetCodingException(result)
                flushing -> return target.bytes.copyOf(target.position)
                else -> flushing = true
            }
        }
    }

    fun canEncode(text: CharSequence): Boolean {
        val encoder = owner.newEncoder().setFallbackUsed(isFallbackUsed())
        return try {
            encoder.encode(text.toString())
            true
        } catch (_: CharsetCodingException) {
            false
        }
    }

    fun canEncode(c: Char): Boolean = canEncode(c.toString())

    companion object {
        fun getMaxBytesForString(length: Int, maxCharSize: Int): Int =
            CharsetEncoderRuntime.getMaxBytesForString(length, maxCharSize)
    }
}
