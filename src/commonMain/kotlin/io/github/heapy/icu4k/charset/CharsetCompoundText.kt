// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2010-2012, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.text.UnicodeSet
import io.github.heapy.icu4k.util.BinaryBuffer

/** X11 Compound Text designation sequences and table dispatch. */
internal class CharsetCompoundText {
    private companion object {
        const val ESC = 0x1b
        const val INVALID = -2
        const val SEARCH = -1
        const val SEARCH_LIMIT = 12

        val ESCAPES = arrayOf(
            "-A", "-M", "-F", "-G", "$)A", "$)B", "$)C", "$)D", "$)G", "$)H", "$)I", "%G",
            "-L", "-H", "-D", "-T", "-B", "-C", "-_", "-b",
        ).map { ("\u001b" + it).encodeToByteArray() }

        val TABLES = arrayOf(
            "", "icu-internal-compound-s1", "icu-internal-compound-s2", "icu-internal-compound-s3",
            "icu-internal-compound-d1", "icu-internal-compound-d2", "icu-internal-compound-d3",
            "icu-internal-compound-d4", "icu-internal-compound-d5", "icu-internal-compound-d6",
            "icu-internal-compound-d7", "icu-internal-compound-t", "ibm-915_P100-1995", "ibm-916_P100-1995",
            "ibm-914_P100-1995", "ibm-874_P100-1995", "ibm-912_P100-1995", "ibm-913_P100-2000",
            "iso-8859_14-1998", "ibm-923_P100-1998",
        )

        private fun preferred(cp: Int): Int = when (cp) {
            0x0000, 0x0009, 0x000a, in 0x0020..0x007f, in 0x00a0..0x00ff -> 0
            in 0x0102..0x0107, in 0x010c..0x0111, in 0x0118..0x011b, 0x0139, 0x013a, 0x013d, 0x013e,
            in 0x0141..0x0144, 0x0147, 0x0150, 0x0151, 0x0154, 0x0155, in 0x0158..0x015b, 0x015e, 0x015f,
            in 0x0160..0x0165, 0x016e, 0x016f, 0x0170, 0x0171, in 0x0179..0x017e, 0x02c7, 0x02d8, 0x02d9,
            0x02db, 0x02dd -> 16
            in 0x0108..0x010b, 0x011c, 0x011d, 0x0120, 0x0121, in 0x0124..0x0127, 0x0134, 0x0135, 0x015c,
            0x015d, 0x016c, 0x016d -> 17
            in 0x0174..0x0177, 0x1e0a, 0x1e0b, 0x1e1e, 0x1e1f, 0x1e40, 0x1e41, 0x1e56, 0x1e57, 0x1e60,
            0x1e61, 0x1e6a, 0x1e6b, 0x1ef2, 0x1ef3, in 0x1e80..0x1e85 -> 18
            0x0152, 0x0153, 0x0178, 0x20ac -> 19
            in 0x0e01..0x0e3a, in 0x0e3f..0x0e5b -> 15
            0x0100, 0x0101, 0x0112, 0x0113, 0x0116, 0x0117, 0x0122, 0x0123, in 0x0128..0x012b, 0x012e,
            0x012f, in 0x0136..0x0138, 0x013b, 0x013c, 0x0145, 0x0146, in 0x014a..0x014d, 0x0156, 0x0157,
            in 0x0166..0x016b, 0x0172, 0x0173 -> 14
            0x02bc, 0x02bd, in 0x0384..0x03ce, 0x2015 -> 2
            0x060c, 0x061b, 0x061f, in 0x0621..0x063a, in 0x0640..0x0652, in 0x0660..0x066d, 0x200b,
            in 0xfe70..0xfe72, 0xfe74, in 0xfe76..0xfebe -> 3
            in 0x05d0..0x05ea, 0x2017, 0x203e -> 13
            in 0x0401..0x045f, 0x2116 -> 12
            0x011e, 0x011f, 0x0130, 0x0131, in 0x0218..0x021b -> 1
            else -> SEARCH
        }
    }

    private val converters = TABLES.map { if (it.isEmpty()) null else MBCSConverterData.load(it) }
    // The source retains this designation across resets and both conversion directions.
    private var state = 0

    fun addUnicodeSet(target: UnicodeSet) {
        for (converter in converters) converter?.sharedData?.mbcs?.addFilteredUnicodeSet(target, false, MBCSFilter.NONE)
        target.add(0).add(9).add(10).add(0x20, 0x7f).add(0xa0, 0xff)
    }

    inner class Encoder : CharsetEncoderRuntime(6, byteArrayOf(63)) {
        private val encoders = converters.map { it?.let(::CharsetMBCSEncoder) }

        override fun reset() {
            super.reset()
            for (encoder in encoders) encoder?.reset()
        }

        override fun encodeLoop(
            source: CharsetCharBuffer, target: BinaryBuffer, offsets: CharsetIntBuffer?, flush: Boolean,
        ): CharsetCoderResult {
            if (!source.hasRemaining()) return CharsetCoderResult.UNDERFLOW
            if (target.remaining == 0) return CharsetCoderResult.OVERFLOW
            val unit = CharsetCharBuffer(CharArray(1))
            val encoded = BinaryBuffer(ByteArray(3))
            val bytes = ByteArray(10)
            var current = state
            var result = CharsetCoderResult.UNDERFLOW
            var pending = fromUChar32 != 0
            while (source.hasRemaining()) {
                if (target.remaining == 0) {
                    result = CharsetCoderResult.OVERFLOW
                    break
                }
                var cp = if (pending) fromUChar32 else source.get().code
                if (pending || cp in 0xd800..0xdfff) {
                    val error = handleSurrogates(source, cp.toChar())
                    if (error != null) {
                        result = error
                        break
                    }
                    cp = fromUChar32
                    fromUChar32 = 0
                    pending = false
                }
                var selected = preferred(cp)
                unit.array[0] = cp.toChar()
                encoded.position = 0
                if (selected == 0) {
                    encoded.putCharsetByte(cp.toByte())
                } else {
                    val search = selected == SEARCH
                    val first = if (search) 1 else selected
                    val limit = if (search) SEARCH_LIMIT else selected + 1
                    for (i in first until limit) {
                        unit.position = 0
                        result = encoders[i]!!.cnvMBCSFromUnicodeWithOffsets(unit, encoded, offsets, true)
                        if (!result.isError()) {
                            selected = i
                            if (search) reset()
                            break
                        }
                    }
                    if (result.isError()) break
                }

                var length = 0
                if (current != selected) {
                    current = selected
                    val escape = ESCAPES[current]
                    escape.copyInto(bytes)
                    length = escape.size
                }
                encoded.bytes.copyInto(bytes, length, 0, encoded.position)
                length += encoded.position
                val written = minOf(length, target.remaining)
                repeat(written) { target.putCharsetByte(bytes[it]) }
                if (written < length) {
                    bytes.copyInto(errorBuffer, 0, written, length)
                    errorBufferLength = length - written
                    result = CharsetCoderResult.OVERFLOW
                    break
                }
            }
            state = current
            return result
        }
    }

    inner class Decoder : CharsetDecoderRuntime(6) {
        private val decoders = converters.map { it?.let(::CharsetMBCSDecoder) }

        override fun reset() {
            super.reset()
            for (decoder in decoders) decoder?.reset()
        }

        private fun designation(source: BinaryBuffer): Int {
            candidate@ for ((i, escape) in ESCAPES.withIndex()) {
                for (n in escape.indices) {
                    val b = when {
                        n < toULength -> toUBytesArray[n]
                        n - toULength >= source.remaining -> return SEARCH
                        else -> source.getByte(source.position + n - toULength)
                    }
                    if (b != escape[n]) continue@candidate
                }
                source.position += escape.size - toULength
                return i
            }
            return INVALID
        }

        override fun decodeLoop(
            source: BinaryBuffer, target: CharsetCharBuffer, offsets: CharsetIntBuffer?, flush: Boolean,
        ): CharsetCoderResult {
            var result = CharsetCoderResult.UNDERFLOW
            var current = state
            val limit = source.limit
            while (source.remaining > 0) {
                if (!target.hasRemaining()) {
                    result = CharsetCoderResult.OVERFLOW
                    break
                }
                val b = if (toULength > 0) toUBytesArray[0] else source.getByte(source.position)
                if (b.toInt() == ESC) {
                    val selected = designation(source)
                    if (selected == SEARCH) {
                        while (source.remaining > 0) toUBytesArray[toULength++] = source.readByte()
                        break
                    }
                    if (selected == INVALID) {
                        result = CharsetCoderResult.malformedForLength(1)
                        if (toULength == 0) source.position++
                        break
                    }
                    toULength = 0
                    current = selected
                }
                if (current == 0) {
                    while (source.remaining > 0 && target.hasRemaining() && source.getByte(source.position).toInt() != ESC) {
                        target.put(source.readUnsignedByte().toChar())
                    }
                } else if (source.remaining > 0) {
                    var end = source.position + 1
                    while (end < limit && source.getByte(end).toInt() != ESC) end++
                    source.limit = end
                    val decoder = decoders[current]!!
                    toUBytesArray.copyInto(decoder.toUBytesArray)
                    decoder.toULength = toULength
                    result = decoder.decodeLoop(source, target, offsets, true)
                    decoder.toUBytesArray.copyInto(toUBytesArray)
                    toULength = decoder.toULength
                    decoder.toULength = 0
                    source.limit = limit
                    if (result.isError()) break
                }
            }
            state = current
            return result
        }
    }
}
