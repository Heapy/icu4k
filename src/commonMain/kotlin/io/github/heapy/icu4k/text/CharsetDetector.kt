// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2005-2012, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.util.BinaryBuffer
import io.github.heapy.icu4k.util.ICUUncheckedIOException

/** Rank possible encodings for a byte array or a rewindable stream using ICU's language models. */
class CharsetDetector {
    private val engine = CharsetDetectionEngine()
    private var bytes: ByteArray? = null
    private var stream: CharsetInput? = null

    fun setDeclaredEncoding(encoding: String?): CharsetDetector = apply { engine.declaredEncoding = encoding }

    /** Keep the array by reference. Do not modify it while using its matches. */
    fun setText(input: ByteArray): CharsetDetector = apply {
        engine.setText(input)
        bytes = input
        stream = null
    }

    fun setText(input: BinaryBuffer): CharsetDetector = setText(CharsetInput.from(input))

    /** Sample up to 8000 bytes and rewind. Decoding uses the whole original stream. */
    fun setText(input: CharsetInput): CharsetDetector = apply {
        val sample = ByteArray(CharsetDetectionEngine.BUFFER_SIZE)
        input.mark(sample.size)
        var used = 0
        try {
            while (used < sample.size) {
                val count = input.read(sample, used, sample.size - used)
                if (count <= 0) break
                if (count > sample.size - used) throw ICUUncheckedIOException("Invalid byte count: $count")
                used += count
            }
        } finally {
            input.reset()
        }
        engine.setText(sample, used)
        bytes = null
        stream = input
    }

    private fun match(candidate: CharsetCandidate) = CharsetMatch(candidate, bytes, stream)

    fun detect(): CharsetMatch? = engine.detect()?.let(::match)

    fun detectAll(): Array<CharsetMatch> = engine.detectAll().map(::match).toTypedArray()

    fun getReader(input: CharsetInput, declaredEncoding: String? = null): CharsetReader? = try {
        setDeclaredEncoding(declaredEncoding).setText(input).detect()?.getReader()
    } catch (_: ICUUncheckedIOException) {
        null
    }

    fun getReader(input: BinaryBuffer, declaredEncoding: String? = null): CharsetReader? =
        getReader(CharsetInput.from(input), declaredEncoding)

    fun getString(input: ByteArray, declaredEncoding: String? = null): String? =
        setDeclaredEncoding(declaredEncoding).setText(input).detect()?.getString()

    fun inputFilterEnabled(): Boolean = engine.inputFilterEnabled()
    fun enableInputFilter(filter: Boolean): Boolean = engine.enableInputFilter(filter)
    fun getDetectableCharsets(): Array<String> = engine.getDetectableCharsets()
    fun setDetectableCharset(encoding: String?, enabled: Boolean): CharsetDetector =
        apply { engine.setDetectableCharset(encoding, enabled) }

    companion object {
        fun getAllDetectableCharsets(): Array<String> = CharsetDetectionEngine.getAllDetectableCharsets()
    }
}
