// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2008-2012, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.text.UnicodeSet
import io.github.heapy.icu4k.util.BinaryBuffer

/** ISCII script selection and contextual mappings. The first script is Devanagari. */
internal class CharsetIscii(private val version: Int) {
    private companion object {
        const val MISSING = 0xffff
        const val NONE = 0xfffe
        const val ATR = 0xef
        const val EXT = 0xf0
        const val INV = 0xd9
        const val NUKTA = 0xe9
        const val HALANT = 0xe8
        const val DANDA = 0x0964
        const val DOUBLE_DANDA = 0x0965
        const val ZWNJ = 0x200c
        const val ZWJ = 0x200d
        const val PUNJABI = 0x100
        const val BINDI = 0x0a02
        const val TIPPI = 0x0a70
        const val VIRAMA = 0x0a4d
        const val ADDAK = 0x0a71
        val LANG = intArrayOf(0x42, 0x43, 0x4b, 0x4a, 0x47, 0x44, 0x45, 0x48, 0x49)
        val MASK = intArrayOf(128, 8, 64, 32, 16, 1, 4, 4, 2)
        val SCRIPT = intArrayOf(0, 1, 5, 6, 1, 4, 7, 8, 3, 2)

        // ICU validity masks and packed byte mappings indexed by the offset within each Indic block.
        private val VALID = intArrayOf(
            0x0000, 0x00f8, 0x00ff, 0x00ff, 0x0080, 0x00ff, 0x00ff, 0x00ff, 0x00ff, 0x00ff, 0x00ff, 0x00be,
            0x009e, 0x00a0, 0x0087, 0x00ff, 0x00ff, 0x00a0, 0x0087, 0x00ff, 0x00ff, 0x00ff, 0x00fe, 0x00fe,
            0x00fe, 0x00ff, 0x00ff, 0x00fe, 0x00ff, 0x00fe, 0x00ff, 0x00ff, 0x00fe, 0x00fe, 0x00fe, 0x00ff,
            0x00ff, 0x00fe, 0x00fe, 0x00fe, 0x00ff, 0x0081, 0x00ff, 0x00fe, 0x00fe, 0x00fe, 0x00ff, 0x00ff,
            0x00ff, 0x0083, 0x00ff, 0x00f7, 0x0083, 0x00f7, 0x00fe, 0x00bf, 0x00ff, 0x00ff, 0x0000, 0x0000,
            0x00d8, 0x0080, 0x00ff, 0x00ff, 0x00ff, 0x00ff, 0x00ff, 0x00be, 0x00ac, 0x00a0, 0x0087, 0x00ff,
            0x00ff, 0x00a0, 0x0087, 0x00ff, 0x00ff, 0x00ff, 0x0000, 0x0000, 0x00a0, 0x0080, 0x0080, 0x0080,
            0x0080, 0x0004, 0x0014, 0x001a, 0x0080, 0x00c0, 0x00c0, 0x00c0, 0x00c8, 0x0098, 0x00c0, 0x0098,
            0x00be, 0x009e, 0x0088, 0x0088, 0x0080, 0x0080, 0x00ff, 0x00ff, 0x00ff, 0x00ff, 0x00ff, 0x00ff,
            0x00ff, 0x00ff, 0x00ff, 0x00ff, 0x00c0, 0x0000, 0x0000, 0x0000, 0x0000, 0x0000, 0x0000, 0x0000,
            0x0000, 0x0000, 0x0000, 0x0000, 0x0000, 0x0000, 0x0000, 0x0000,
        )
        private val FROM = intArrayOf(
            0x00a0, 0x00a1, 0x00a2, 0x00a3, 0xa4e0, 0x00a4, 0x00a5, 0x00a6, 0x00a7, 0x00a8, 0x00a9, 0x00aa,
            0xa6e9, 0x00ae, 0x00ab, 0x00ac, 0x00ad, 0x00b2, 0x00af, 0x00b0, 0x00b1, 0x00b3, 0x00b4, 0x00b5,
            0x00b6, 0x00b7, 0x00b8, 0x00b9, 0x00ba, 0x00bb, 0x00bc, 0x00bd, 0x00be, 0x00bf, 0x00c0, 0x00c1,
            0x00c2, 0x00c3, 0x00c4, 0x00c5, 0x00c6, 0x00c7, 0x00c8, 0x00c9, 0x00ca, 0x00cb, 0x00cc, 0x00cd,
            0x00cf, 0x00d0, 0x00d1, 0x00d2, 0x00d3, 0x00d4, 0x00d5, 0x00d6, 0x00d7, 0x00d8, 0xffff, 0xffff,
            0x00e9, 0xeae9, 0x00da, 0x00db, 0x00dc, 0x00dd, 0x00de, 0x00df, 0xdfe9, 0x00e3, 0x00e0, 0x00e1,
            0x00e2, 0x00e7, 0x00e4, 0x00e5, 0x00e6, 0x00e8, 0x00ec, 0x00ed, 0xa1e9, 0xffff, 0xf0b8, 0xffff,
            0xffff, 0xffff, 0xffff, 0xffff, 0xb3e9, 0xb4e9, 0xb5e9, 0xbae9, 0xbfe9, 0xc0e9, 0xc9e9, 0x00ce,
            0xaae9, 0xa7e9, 0xdbe9, 0xdce9, 0x00ea, 0xeaea, 0x00f1, 0x00f2, 0x00f3, 0x00f4, 0x00f5, 0x00f6,
            0x00f7, 0x00f8, 0x00f9, 0x00fa, 0xf0bf, 0xffff, 0xffff, 0xffff, 0xffff, 0xffff, 0xffff, 0xffff,
            0xffff, 0xffff, 0xffff, 0xffff, 0xffff, 0xffff, 0xffff, 0xffff,
        )
        private val TO = intArrayOf(
            0x0901, 0x0902, 0x0903, 0x0905, 0x0906, 0x0907, 0x0908, 0x0909, 0x090a, 0x090b, 0x090e, 0x090f,
            0x0910, 0x090d, 0x0912, 0x0913, 0x0914, 0x0911, 0x0915, 0x0916, 0x0917, 0x0918, 0x0919, 0x091a,
            0x091b, 0x091c, 0x091d, 0x091e, 0x091f, 0x0920, 0x0921, 0x0922, 0x0923, 0x0924, 0x0925, 0x0926,
            0x0927, 0x0928, 0x0929, 0x092a, 0x092b, 0x092c, 0x092d, 0x092e, 0x092f, 0x095f, 0x0930, 0x0931,
            0x0932, 0x0933, 0x0934, 0x0935, 0x0936, 0x0937, 0x0938, 0x0939, 0x200d, 0x093e, 0x093f, 0x0940,
            0x0941, 0x0942, 0x0943, 0x0946, 0x0947, 0x0948, 0x0945, 0x094a, 0x094b, 0x094c, 0x0949, 0x094d,
            0x093c, 0x0964, 0xffff, 0xffff, 0xffff, 0xffff, 0xffff, 0xffff, 0x0966, 0x0967, 0x0968, 0x0969,
            0x096a, 0x096b, 0x096c, 0x096d, 0x096e, 0x096f, 0xffff, 0xffff, 0xffff, 0xffff, 0xffff,
        )

        fun consonant(c: Int): Boolean = c in 0x0a15..0x0a28 || c in 0x0a2a..0x0a30 ||
            c in 0x0a35..0x0a36 || c in 0x0a38..0x0a39

        fun takesTippi(c: Int): Boolean =
            consonant(c) || c == 0x0a05 || c == 0x0a07 || c in 0x0a41..0x0a42 || c == 0x0a3f

        fun withNukta(b: Int): Int = when (b) {
            0xa6 -> 0x090c
            0xea -> 0x093d
            0xdf -> 0x0944
            0xa1 -> 0x0950
            0xb3 -> 0x0958
            0xb4 -> 0x0959
            0xb5 -> 0x095a
            0xba -> 0x095b
            0xbf -> 0x095c
            0xc0 -> 0x095d
            0xc9 -> 0x095e
            0xaa -> 0x0960
            0xa7 -> 0x0961
            0xdb -> 0x0962
            0xdc -> 0x0963
            else -> MISSING
        }
    }

    private var toContext = NONE
    private var fromContext = 0
    private var toScript = version
    private var fromScript = version
    private var firstBuffer = true
    private var restore = false
    private var previous = 0

    private fun initialize() {
        toContext = NONE
        toScript = version
        fromScript = version
        firstBuffer = true
        restore = false
        previous = 0
    }

    private fun valid(script: Int, index: Int): Boolean =
        VALID[index] and MASK[script] != 0 || (script == 6 && index == 0x31)

    fun addUnicodeSet(target: UnicodeSet) {
        target.add(0, 0xa0)
        for (script in MASK.indices) for (index in 0..127) {
            if (valid(script, index)) target.add(0x0900 + script * 128 + index)
        }
        target.add(DANDA).add(DOUBLE_DANDA).add(ZWNJ).add(ZWJ)
    }

    inner class Decoder : CharsetDecoderRuntime(4) {
        init { reset() }

        override fun reset() {
            super.reset()
            toUnicodeStatus = MISSING
            initialize()
        }

        private fun map(b: Int): Int {
            if (b <= 0xa0) return b
            val c = TO[b - 0xa1]
            return if (valid(toScript, c and 127)) c else MISSING
        }

        override fun decodeLoop(
            source: BinaryBuffer, target: CharsetCharBuffer, offsets: CharsetIntBuffer?, flush: Boolean,
        ): CharsetCoderResult {
            var result = CharsetCoderResult.UNDERFLOW
            fun write(c: Int, offset: Int, delta: Int = 0) {
                val value = when {
                    c <= 0xa0 || c == ZWJ || c == ZWNJ || c == DANDA || c == DOUBLE_DANDA -> c
                    else -> c + delta
                }.toChar()
                if (target.hasRemaining()) {
                    target.put(value)
                    offsets?.put(offset)
                    result = CharsetCoderResult.UNDERFLOW
                } else {
                    charErrorBufferArray[charErrorBufferLength++] = value
                    result = CharsetCoderResult.OVERFLOW
                }
            }
            fun writePrevious() {
                if (previous != 0) {
                    write(previous, source.position - 1)
                    previous = 0
                }
            }
            fun error(b: Int, malformed: Boolean): CharsetCoderResult {
                toUBytesArray[0] = b.toByte()
                toULength = 1
                return if (malformed) CharsetCoderResult.malformedForLength(1)
                else CharsetCoderResult.unmappableForLength(1)
            }

            while (source.remaining > 0) {
                if (!target.hasRemaining()) return CharsetCoderResult.OVERFLOW
                val b = source.readUnsignedByte()
                val delta = toScript * 128
                val offset = source.position - 2
                when (toContext) {
                    ATR -> {
                        toContext = NONE
                        when (b) {
                            in 0x42..0x4b -> toScript = SCRIPT[b - 0x42]
                            0x40 -> toScript = version
                            in 0x21..0x3f -> Unit
                            else -> return error(b, true)
                        }
                        continue
                    }
                    EXT -> {
                        if (b !in 0xa1..0xee) {
                            toContext = NONE
                            return error(b, true)
                        }
                        val cp = when (b) {
                            0xbf -> 0x0970
                            0xb8 -> 0x0952
                            else -> MISSING
                        }
                        if (cp == MISSING || VALID[cp and 255] and MASK[toScript] == 0) return error(b, false)
                        toContext = NONE
                        writePrevious()
                        write(cp, offset, delta)
                        continue
                    }
                    INV -> {
                        writePrevious()
                        write(if (b == HALANT) 0x20 else ZWJ, offset, delta)
                        toContext = NONE
                    }
                }
                var cp: Int
                when {
                    b == INV || b == EXT || b == ATR -> {
                        toContext = b
                        if (toUnicodeStatus != MISSING) {
                            writePrevious()
                            write(toUnicodeStatus, offset, delta)
                            toUnicodeStatus = MISSING
                        }
                        continue
                    }
                    b == 0xea && toContext == 0xea -> {
                        cp = DOUBLE_DANDA
                        toContext = NONE
                        toUnicodeStatus = MISSING
                    }
                    b == HALANT && toContext == HALANT -> {
                        cp = ZWNJ
                        toContext = NONE
                    }
                    b == 0xe0 && toContext == 0xa4 && VALID[4] and MASK[fromScript] != 0 -> {
                        cp = 0x0904
                        toContext = NONE
                        toUnicodeStatus = MISSING
                    }
                    b == NUKTA && toContext == HALANT -> {
                        cp = ZWJ
                        toContext = NONE
                    }
                    b == NUKTA && delta == PUNJABI && toContext == 0xc0 -> {
                        write(0x0a5c, offset)
                        write(VIRAMA, offset)
                        write(0x0a39, offset)
                        toUnicodeStatus = MISSING
                        toContext = NONE
                        continue
                    }
                    b == NUKTA && withNukta(toContext) != MISSING &&
                        VALID[withNukta(toContext) and 255] and MASK[toScript] != 0 -> {
                        cp = withNukta(toContext)
                        toContext = NONE
                        toUnicodeStatus = MISSING
                        if (delta == PUNJABI) {
                            writePrevious()
                            write(cp, offset, delta)
                            continue
                        }
                    }
                    else -> {
                        if (b == 10 || b == 13) restore = true
                        cp = map(b)
                        toContext = b
                    }
                }
                if (toUnicodeStatus != MISSING) {
                    val pending = toUnicodeStatus + delta
                    if (delta == PUNJABI && consonant(previous) && pending == VIRAMA && cp + delta == previous) {
                        write(ADDAK, source.position - 3)
                        write(previous, source.position - 3)
                        previous = 0
                        toUnicodeStatus = MISSING
                        continue
                    }
                    writePrevious()
                    when {
                        delta == PUNJABI && cp + delta == BINDI && takesTippi(pending) -> {
                            cp = TIPPI - delta
                            write(toUnicodeStatus, offset, delta)
                        }
                        delta == PUNJABI && cp + delta == VIRAMA && consonant(pending) -> previous = pending
                        else -> write(toUnicodeStatus, offset, delta)
                    }
                    toUnicodeStatus = MISSING
                }
                if (cp == MISSING) return error(b, false)
                toUnicodeStatus = cp
                if (restore) {
                    toScript = version
                    restore = false
                }
            }
            if (result.isUnderflow() && flush) {
                if (toContext == ATR || toContext == EXT || toContext == INV) {
                    toUBytesArray[0] = toContext.toByte()
                    toULength = 1
                    toContext = NONE
                } else toULength = 0
                if (toUnicodeStatus != MISSING) {
                    write(toUnicodeStatus, source.position - 2, toScript * 128)
                    toUnicodeStatus = MISSING
                    return CharsetCoderResult.UNDERFLOW
                }
            }
            return result
        }
    }

    inner class Encoder : CharsetEncoderRuntime(4, byteArrayOf(26)) {
        init { reset() }
        override fun reset() {
            super.reset()
            initialize()
        }

        private fun write(
            source: CharsetCharBuffer, target: BinaryBuffer, offsets: CharsetIntBuffer?, value: Int,
        ): CharsetCoderResult {
            val wide = value > 0xffff
            if (target.remaining == 0) {
                if (wide) errorBuffer[errorBufferLength++] = (value ushr 16).toByte()
                else if (value and 0xff00 != 0) errorBuffer[errorBufferLength++] = (value ushr 8).toByte()
                errorBuffer[errorBufferLength++] = value.toByte()
                return CharsetCoderResult.OVERFLOW
            }
            val index = source.position - if (wide) 2 else 1
            val start = if (wide) 16 else if (value > 255) 8 else 0
            for (shift in start downTo 0 step 8) {
                val b = (value ushr shift).toByte()
                if (target.remaining > 0) {
                    target.putCharsetByte(b)
                    offsets?.put(index)
                } else errorBuffer[errorBufferLength++] = b
            }
            return if (errorBufferLength > 0) CharsetCoderResult.OVERFLOW else CharsetCoderResult.UNDERFLOW
        }

        override fun encodeLoop(
            source: CharsetCharBuffer, target: BinaryBuffer, offsets: CharsetIntBuffer?, flush: Boolean,
        ): CharsetCoderResult {
            if (fromUChar32 != 0) return surrogate(source, fromUChar32.toChar())
            while (source.hasRemaining()) {
                if (target.remaining == 0) return CharsetCoderResult.OVERFLOW
                if (fromUnicodeStatus == 10) {
                    fromUnicodeStatus = 0
                    val shift = write(source, target, offsets, (ATR shl 8) or LANG[fromScript])
                    if (shift.isOverflow()) return shift
                }
                var c = source.get().code
                val context = fromContext
                if (c <= 0xa0) {
                    fromUnicodeStatus = c
                    val plain = write(source, target, offsets, c)
                    if (plain.isOverflow()) return plain
                    continue
                }
                var value = MISSING
                when (c) {
                    ZWNJ -> {
                        fromContext = 0
                        if (context == 0) continue
                        value = HALANT
                    }
                    ZWJ -> {
                        value = if (context != 0) NUKTA else INV
                        fromContext = 0
                    }
                    else -> {
                        if (c in 0x0900..0x0d7f) {
                            var changed = false
                            if (c != DANDA && c != DOUBLE_DANDA) {
                                val script = (c - 0x0900) ushr 7
                                if (script != fromScript || firstBuffer) {
                                    fromScript = script
                                    firstBuffer = false
                                    changed = true
                                }
                                if (script * 128 == PUNJABI) {
                                    if (c == TIPPI) c = BINDI
                                    else if (c == ADDAK) fromContext = ADDAK
                                }
                                c -= script * 128
                            }
                            val index = c and 255
                            if (valid(fromScript, index)) value = FROM[index]
                            if (changed) {
                                write(source, target, offsets, (ATR shl 8) or LANG[fromScript])
                            }
                            // The designation and its character are queued in the same call on overflow.
                            if (errorBufferLength == 0) {
                                if (fromScript * 128 == PUNJABI && c + PUNJABI == ADDAK) continue
                                fromContext = 0
                            }
                        } else fromContext = 0
                    }
                }
                if (fromScript * 128 == PUNJABI && context == ADDAK && consonant(c + PUNJABI)) {
                    fromContext = 0
                    value = (value shl 16) or (HALANT shl 8) or value
                } else if (value != MISSING) {
                    if (value == HALANT) fromContext = HALANT
                } else if (c in 0xd800..0xdfff) return surrogate(source, c.toChar())
                else return CharsetCoderResult.unmappableForLength(1)
                val result = write(source, target, offsets, value)
                if (result.isOverflow()) return result
            }
            return CharsetCoderResult.UNDERFLOW
        }

        private fun surrogate(source: CharsetCharBuffer, lead: Char) =
            handleSurrogates(source, lead) ?: CharsetCoderResult.unmappableForLength(2)
    }
}
