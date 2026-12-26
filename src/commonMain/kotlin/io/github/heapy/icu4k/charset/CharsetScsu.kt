// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2008-2011, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.util.BinaryBuffer

/** Standard Compression Scheme for Unicode. ICU4J shares the windows between codecs of one charset. */
internal class CharsetScsu {
    private companion object {
        val STATIC = intArrayOf(0, 0x80, 0x100, 0x300, 0x2000, 0x2080, 0x2100, 0x3000)
        val INITIAL = intArrayOf(0x80, 0xc0, 0x400, 0x600, 0x900, 0x3040, 0x30a0, 0xff00)
        val FIXED = intArrayOf(0xc0, 0x250, 0x370, 0x530, 0x3040, 0x30a0, 0xff60)
        val ORDER = intArrayOf(7, 0, 3, 2, 4, 5, 6, 1)
        const val SQ0 = 1
        const val SDX = 0x0b
        const val SQU = 0x0e
        const val SCU = 0x0f
        const val SC0 = 0x10
        const val SD0 = 0x18
        const val UC0 = 0xe0
        const val UD0 = 0xe8
        const val UQU = 0xf0
        const val UDX = 0xf1
        const val RESERVED = 0xf2
        const val GAP = 0xac00

        fun direct(c: Int): Boolean = c in 0x20..0x7f || c == 0 || c == 9 || c == 10 || c == 13
    }

    private enum class State { COMMAND, QUOTE_HIGH, QUOTE_LOW, QUOTE, DEFINE_HIGH, DEFINE_LOW, DEFINE }
    private var state = State.COMMAND
    private var toSingle = true
    private var fromSingle = true
    private var toWindow = 0
    private var fromWindow = 0
    private var quotedWindow = 0
    private var high = 0
    private val toOffsets = INITIAL.copyOf()
    private val fromOffsets = INITIAL.copyOf()
    private val windowUse = ORDER.copyOf()
    private var next = 0

    private fun initialize() {
        state = State.COMMAND
        toSingle = true
        fromSingle = true
        toWindow = 0
        fromWindow = 0
        quotedWindow = 0
        high = 0
        INITIAL.copyInto(toOffsets)
        INITIAL.copyInto(fromOffsets)
        ORDER.copyInto(windowUse)
        next = 0
    }

    inner class Decoder : CharsetDecoderRuntime(3) {
        init { reset() }
        override fun reset() {
            super.reset()
            initialize()
        }

        override fun decodeLoop(
            source: BinaryBuffer, target: CharsetCharBuffer, offsets: CharsetIntBuffer?, flush: Boolean,
        ): CharsetCoderResult {
            var single = toSingle
            var window = toWindow
            var current = state
            var quote = quotedWindow
            var first = high
            val base = source.position
            var index = if (current == State.COMMAND) 0 else -1
            var result = CharsetCoderResult.UNDERFLOW

            while (source.remaining > 0) {
                if (!target.hasRemaining()) {
                    result = CharsetCoderResult.OVERFLOW
                    break
                }
                val b = source.readUnsignedByte()
                val codePoint: Int
                when (current) {
                    State.COMMAND -> if (single) {
                        when {
                            direct(b) -> codePoint = b
                            b >= 0x80 -> codePoint = toOffsets[window] + (b and 127)
                            b in SC0 until SD0 -> {
                                window = b - SC0
                                index = source.position - base
                                continue
                            }
                            b == SCU -> {
                                single = false
                                index = source.position - base
                                continue
                            }
                            else -> {
                                toUBytesArray[0] = b.toByte()
                                toULength = 1
                                current = when (b) {
                                    in SD0..0x1f -> {
                                        window = b - SD0
                                        State.DEFINE
                                    }
                                    in SQ0..8 -> {
                                        quote = b - SQ0
                                        State.QUOTE
                                    }
                                    SDX -> State.DEFINE_HIGH
                                    SQU -> State.QUOTE_HIGH
                                    else -> {
                                        result = CharsetCoderResult.malformedForLength(1)
                                        break
                                    }
                                }
                                continue
                            }
                        }
                    } else {
                        if (b !in UC0..RESERVED && source.remaining > 0) {
                            target.put(((b shl 8) or source.readUnsignedByte()).toChar())
                            offsets?.put(index)
                            // ICU's UTF-16 fast path advances the offset one pair behind the cursor.
                            index = source.position - base - 2
                            continue
                        }
                        if (b in UC0 until UD0) {
                            single = true
                            window = b - UC0
                            index = source.position - base
                            continue
                        }
                        toUBytesArray[0] = b.toByte()
                        toULength = 1
                        current = when (b) {
                            in UD0 until UQU -> {
                                single = true
                                window = b - UD0
                                State.DEFINE
                            }
                            UDX -> {
                                single = true
                                State.DEFINE_HIGH
                            }
                            UQU -> State.QUOTE_HIGH
                            RESERVED -> {
                                result = CharsetCoderResult.malformedForLength(1)
                                break
                            }
                            else -> {
                                first = b
                                State.QUOTE_LOW
                            }
                        }
                        continue
                    }
                    State.QUOTE_HIGH, State.DEFINE_HIGH -> {
                        if (current == State.QUOTE_HIGH) {
                            first = b
                            current = State.QUOTE_LOW
                        } else {
                            window = b ushr 5
                            first = b and 31
                            current = State.DEFINE_LOW
                        }
                        toUBytesArray[1] = b.toByte()
                        toULength = 2
                        continue
                    }
                    State.QUOTE_LOW -> codePoint = (first shl 8) or b
                    State.QUOTE -> codePoint =
                        if (b < 128) STATIC[quote] + b else toOffsets[quote] + (b and 127)
                    State.DEFINE, State.DEFINE_LOW -> {
                        toOffsets[window] = when {
                            current == State.DEFINE_LOW -> 0x10000 + (first shl 15) + (b shl 7)
                            b in 1..0x67 -> b shl 7
                            b in 0x68..0xa7 -> (b shl 7) + GAP
                            b >= 0xf9 -> FIXED[b - 0xf9]
                            else -> {
                                toUBytesArray[1] = b.toByte()
                                toULength = 2
                                break
                            }
                        }
                        index = source.position - base
                        current = State.COMMAND
                        continue
                    }
                }
                if (codePoint <= 0xffff) {
                    target.put(codePoint.toChar())
                    offsets?.put(index)
                } else {
                    target.put((0xd7c0 + (codePoint ushr 10)).toChar())
                    val trail = (0xdc00 or (codePoint and 1023)).toChar()
                    if (target.hasRemaining()) {
                        target.put(trail)
                        offsets?.put(index)
                        offsets?.put(index)
                    } else {
                        offsets?.put(index)
                        charErrorBufferArray[0] = trail
                        charErrorBufferLength = 1
                        result = CharsetCoderResult.OVERFLOW
                        if (current == State.QUOTE) return result
                        break
                    }
                }
                index = source.position - base
                current = State.COMMAND
            }
            if (result.isOverflow()) current = State.COMMAND
            else if (current == State.COMMAND) toULength = 0
            toSingle = single
            state = current
            quotedWindow = quote
            toWindow = window
            high = first
            return result
        }
    }

    inner class Encoder : CharsetEncoderRuntime(3, byteArrayOf(0x0e, -1, -3)) {
        init { reset() }
        override fun reset() {
            super.reset()
            initialize()
        }

        private fun windowFor(cp: Int, offsets: IntArray): Int = offsets.indexOfFirst { cp - it in 0..127 }

        private fun use(window: Int) {
            var i = (next + 7) and 7
            while (windowUse[i] != window) i = (i + 7) and 7
            var j = (i + 1) and 7
            while (j != next) {
                windowUse[i] = windowUse[j]
                i = j
                j = (j + 1) and 7
            }
            windowUse[i] = window
        }

        private fun define(code: Int): Int {
            val window = windowUse[next]
            next = (next + 1) and 7
            fromOffsets[window] = when (code) {
                in 0xf9..0xff -> FIXED[code - 0xf9]
                in 0x68..0xa7 -> (code shl 7) + GAP
                else -> code shl 7
            }
            use(window)
            return window
        }

        private fun dynamicCode(cp: Int): Int {
            val fixed = windowFor(cp, FIXED)
            return when {
                fixed >= 0 -> 0xf9 + fixed
                cp in 0x80..0x33ff || cp in 0x10000..0x13fff || cp in 0x1d000..0x1ffff -> cp ushr 7
                cp in 0xe000..0xffef && cp != 0xfeff -> (cp - GAP) ushr 7
                else -> -1
            }
        }

        override fun encodeLoop(
            source: CharsetCharBuffer, target: BinaryBuffer, offsets: CharsetIntBuffer?, flush: Boolean,
        ): CharsetCoderResult {
            var single = fromSingle
            var window = fromWindow
            val base = source.position
            var c = fromUChar32
            var result = CharsetCoderResult.UNDERFLOW

            while ((c != 0 && target.remaining > 0) || source.hasRemaining()) {
                if (target.remaining == 0) {
                    result = CharsetCoderResult.OVERFLOW
                    // In Unicode mode the source exits here without saving local mode or window.
                    if (!single) return result
                    break
                }
                val index = if (c == 0) source.position - base else -1
                if (c == 0) c = source.get().code
                val lead = c
                var trail = 0
                val supplementary = c in 0xd800..0xdfff
                if (supplementary) {
                    if (c >= 0xdc00) {
                        result = CharsetCoderResult.malformedForLength(1)
                        break
                    }
                    if (!source.hasRemaining()) break
                    trail = source.get(source.position).code
                    if (trail !in 0xdc00..0xdfff) {
                        result = CharsetCoderResult.malformedForLength(1)
                        break
                    }
                    source.position++
                    c = ((c - 0xd800) shl 10) + trail - 0xdc00 + 0x10000
                }
                val following = if (source.hasRemaining()) source.get(source.position).code else -1
                val nextIdeograph = following in 0x3400..0xd7ff
                val bytes: Int
                val size: Int
                when {
                    single && direct(c) -> {
                        bytes = c
                        size = 1
                    }
                    single && c < 0x20 -> {
                        bytes = (SQ0 shl 8) or c
                        size = 2
                    }
                    single && c - fromOffsets[window] in 0..127 -> {
                        bytes = (c - fromOffsets[window]) or 128
                        size = 1
                    }
                    supplementary -> {
                        val dynamic = windowFor(c, fromOffsets)
                        val code = dynamicCode(c)
                        if (dynamic >= 0 && (single || !nextIdeograph)) {
                            window = dynamic
                            use(window)
                            val command = if (single) SC0 else UC0
                            single = true
                            size = 2
                            bytes = ((command + window) shl 8) or (c - fromOffsets[window]) or 128
                        } else if (code >= 0 && (single || following == lead)) {
                            window = define(code)
                            val prefix = if (single) SDX else UDX
                            val encoded = if (single) code - 0x200 else code
                            single = true
                            size = 4
                            bytes = (prefix shl 24) or (window shl 21) or (encoded shl 8) or
                                (c - fromOffsets[window]) or 128
                        } else {
                            if (single) {
                                single = false
                                target.putCharsetByte(SCU.toByte())
                                offsets?.put(index)
                            }
                            bytes = (lead shl 16) or trail
                            size = 4
                        }
                    }
                    single && c < 0xa0 -> {
                        bytes = ((SQ0 + 1) shl 8) or (c and 127)
                        size = 2
                    }
                    single && (c == 0xfeff || c >= 0xfff0) -> {
                        bytes = (SQU shl 16) or c
                        size = 3
                    }
                    single -> {
                        val dynamic = windowFor(c, fromOffsets)
                        val fixed = windowFor(c, STATIC)
                        val code = dynamicCode(c)
                        when {
                            dynamic >= 0 -> {
                                val offset = fromOffsets[dynamic]
                                val select = following < 0 || direct(following) || following - offset in 0..127
                                if (select) {
                                    window = dynamic
                                    use(window)
                                }
                                val command = if (select) SC0 else SQ0
                                bytes = ((command + dynamic) shl 8) or (c - offset) or 128
                                size = 2
                            }
                            fixed >= 0 -> {
                                bytes = ((SQ0 + fixed) shl 8) or (c - STATIC[fixed])
                                size = 2
                            }
                            code >= 0 -> {
                                window = define(code)
                                bytes = ((SD0 + window) shl 16) or (code shl 8) or (c - fromOffsets[window]) or 128
                                size = 3
                            }
                            else -> {
                                // ICU casts the look-ahead difference to signed Int in this branch.
                                single = !(c < 0xd800 && following < 0xd800)
                                bytes = ((if (single) SQU else SCU) shl 16) or c
                                size = 3
                            }
                        }
                    }
                    c in 0xe000..0xf2ff -> {
                        bytes = (UQU shl 16) or c
                        size = 3
                    }
                    c in 0x3400..0xd7ff || nextIdeograph -> {
                        bytes = c
                        size = 2
                    }
                    else -> {
                        val dynamic = windowFor(c, fromOffsets)
                        val code = dynamicCode(c)
                        when {
                            c in 0x30..0x39 || c in 0x41..0x5a || c in 0x61..0x7a -> {
                                single = true
                                bytes = ((UC0 + window) shl 8) or c
                                size = 2
                            }
                            dynamic >= 0 -> {
                                single = true
                                window = dynamic
                                use(window)
                                bytes = ((UC0 + window) shl 8) or (c - fromOffsets[window]) or 128
                                size = 2
                            }
                            code >= 0 -> {
                                single = true
                                window = define(code)
                                bytes = ((UD0 + window) shl 16) or (code shl 8) or (c - fromOffsets[window]) or 128
                                size = 3
                            }
                            else -> {
                                bytes = c
                                size = 2
                            }
                        }
                    }
                }
                val written = minOf(size, target.remaining)
                if (written < size) {
                    errorBufferLength = size - written
                    repeat(errorBufferLength) { i ->
                        errorBuffer[i] = (bytes ushr (8 * (errorBufferLength - 1 - i))).toByte()
                    }
                    result = CharsetCoderResult.OVERFLOW
                }
                repeat(written) { i ->
                    target.putCharsetByte((bytes ushr (8 * (size - 1 - i))).toByte())
                    offsets?.put(index)
                }
                c = 0
                if (written < size) break
            }
            fromSingle = single
            fromWindow = window
            fromUChar32 = c
            return result
        }
    }
}
