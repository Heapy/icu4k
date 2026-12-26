// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2008-2011, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.util.BinaryBuffer
import io.github.heapy.icu4k.util.ULocale

/** Lotus Multi-Byte Character Set. The optimization group omits its own prefix on output. */
internal class CharsetLmbcs(private val option: Int, locale: String? = ULocale.getDefault().getBaseName()) {
    private val localeGroup = groupForLocale(locale)
    private val tables = NAMES.map { name ->
        name?.let { MBCSConverterData.load(CharsetProviderICU.getICUCanonicalName(it).orEmpty().ifEmpty { it }) }
    }

    companion object {
        private const val CTRL = 0x0f
        private const val UNICODE = 0x14
        private const val ZERO = 0xf6
        private const val AMBIGUOUS_SBCS = 0x80
        private const val AMBIGUOUS_MBCS = 0x81
        private const val AMBIGUOUS_ALL = 0x82
        private val NAMES = arrayOf(
            "lmb-excp", "ibm-850", "ibm-851", "windows-1255", "windows-1256", "windows-1251", "ibm-852", null,
            "windows-1254", null, null, "windows-874", null, null, null, null,
            "windows-932", "windows-949", "windows-950", "windows-936",
        )

        // Inclusive end and preferred group from ICU's UniLMBCSGrpMap. Gaps use Unicode.
        private val GROUPS = intArrayOf(
            0x0000, UNICODE, 0x001f, CTRL, 0x007f, UNICODE, 0x009f, CTRL, 0x00a6, AMBIGUOUS_SBCS,
            0x00a8, AMBIGUOUS_ALL, 0x00af, AMBIGUOUS_SBCS, 0x00b1, AMBIGUOUS_ALL, 0x00b3, AMBIGUOUS_SBCS,
            0x00b4, AMBIGUOUS_ALL, 0x00b5, AMBIGUOUS_SBCS, 0x00b6, AMBIGUOUS_ALL, 0x00d6, AMBIGUOUS_SBCS,
            0x00d7, AMBIGUOUS_ALL, 0x00f6, AMBIGUOUS_SBCS, 0x00f7, AMBIGUOUS_ALL, 0x01cd, AMBIGUOUS_SBCS,
            0x01ce, 18, 0x02b9, AMBIGUOUS_SBCS, 0x02ba, 19, 0x02bb, UNICODE, 0x02c8, AMBIGUOUS_SBCS,
            0x02d0, AMBIGUOUS_MBCS, 0x02d7, UNICODE, 0x02dd, AMBIGUOUS_SBCS, 0x0383, UNICODE,
            0x0390, AMBIGUOUS_SBCS, 0x03a9, AMBIGUOUS_ALL, 0x03b0, AMBIGUOUS_SBCS, 0x03c9, AMBIGUOUS_ALL,
            0x03ce, AMBIGUOUS_SBCS, 0x03ff, UNICODE, 0x0400, 5, 0x0401, AMBIGUOUS_ALL, 0x040f, 5,
            0x0431, AMBIGUOUS_ALL, 0x044e, 5, 0x044f, AMBIGUOUS_ALL, 0x0491, 5, 0x05af, UNICODE, 0x05f2, 3,
            0x060b, UNICODE, 0x06af, 4, 0x0e00, UNICODE, 0x0e5b, 11, 0x200b, UNICODE, 0x200f, AMBIGUOUS_SBCS,
            0x2010, AMBIGUOUS_MBCS, 0x2012, UNICODE, 0x2014, AMBIGUOUS_SBCS, 0x2015, AMBIGUOUS_MBCS,
            0x2016, AMBIGUOUS_MBCS, 0x2017, AMBIGUOUS_SBCS, 0x2019, AMBIGUOUS_ALL, 0x201b, AMBIGUOUS_SBCS,
            0x201d, AMBIGUOUS_ALL, 0x201f, AMBIGUOUS_SBCS, 0x2021, AMBIGUOUS_ALL, 0x2024, AMBIGUOUS_SBCS,
            0x2025, AMBIGUOUS_MBCS, 0x2026, AMBIGUOUS_ALL, 0x2027, 18, 0x202f, UNICODE,
            0x2030, AMBIGUOUS_ALL, 0x2031, AMBIGUOUS_SBCS, 0x2033, AMBIGUOUS_MBCS, 0x2034, UNICODE,
            0x2035, AMBIGUOUS_MBCS, 0x2038, UNICODE, 0x203a, AMBIGUOUS_SBCS, 0x203b, AMBIGUOUS_MBCS,
            0x203c, 0, 0x2073, UNICODE, 0x2074, 17, 0x207e, UNICODE, 0x207f, 0, 0x2080, UNICODE, 0x2084, 17,
            0x20a3, UNICODE, 0x20ac, AMBIGUOUS_SBCS, 0x2102, UNICODE, 0x2109, AMBIGUOUS_MBCS,
            0x2110, UNICODE, 0x2120, AMBIGUOUS_SBCS, 0x2121, AMBIGUOUS_MBCS, 0x2126, AMBIGUOUS_SBCS,
            0x212a, UNICODE, 0x212b, AMBIGUOUS_MBCS, 0x2134, UNICODE, 0x2135, AMBIGUOUS_SBCS,
            0x2152, UNICODE, 0x2154, 17, 0x215a, UNICODE, 0x215e, 0, 0x215f, UNICODE, 0x2179, AMBIGUOUS_MBCS,
            0x218f, UNICODE, 0x2193, AMBIGUOUS_ALL, 0x2195, 0, 0x2199, AMBIGUOUS_MBCS, 0x21a7, UNICODE,
            0x21a8, 0, 0x21b7, UNICODE, 0x21b9, 19, 0x21cf, UNICODE, 0x21d1, 0, 0x21d2, AMBIGUOUS_MBCS,
            0x21d3, 0, 0x21d4, AMBIGUOUS_MBCS, 0x21d5, 0, 0x21e6, UNICODE, 0x21e7, 19, 0x21ff, UNICODE,
            0x2200, AMBIGUOUS_MBCS, 0x2201, 0, 0x2202, AMBIGUOUS_MBCS, 0x2203, AMBIGUOUS_MBCS, 0x2206, 0,
            0x2208, AMBIGUOUS_MBCS, 0x220a, 0, 0x220b, AMBIGUOUS_MBCS, 0x220e, UNICODE,
            0x2215, AMBIGUOUS_MBCS, 0x2218, UNICODE, 0x2219, 0, 0x221a, AMBIGUOUS_MBCS, 0x221c, 0,
            0x221e, AMBIGUOUS_MBCS, 0x221f, 0, 0x2220, AMBIGUOUS_MBCS, 0x2222, UNICODE,
            0x222a, AMBIGUOUS_MBCS, 0x223d, AMBIGUOUS_MBCS, 0x2244, UNICODE, 0x2248, 0, 0x224b, UNICODE,
            0x224c, 18, 0x2251, UNICODE, 0x2252, AMBIGUOUS_MBCS, 0x225f, UNICODE, 0x2261, AMBIGUOUS_MBCS,
            0x2265, 0, 0x226f, AMBIGUOUS_MBCS, 0x2281, UNICODE, 0x2283, AMBIGUOUS_MBCS, 0x2285, 0,
            0x2287, AMBIGUOUS_MBCS, 0x2297, 0, 0x2298, UNICODE, 0x22bf, AMBIGUOUS_MBCS, 0x22c0, 0,
            0x230f, UNICODE, 0x2310, 0, 0x2311, UNICODE, 0x2312, AMBIGUOUS_MBCS, 0x2317, UNICODE, 0x2321, 0,
            0x245f, UNICODE, 0x24e9, AMBIGUOUS_MBCS, 0x24ff, UNICODE, 0x2500, AMBIGUOUS_SBCS,
            0x2501, AMBIGUOUS_MBCS, 0x2502, AMBIGUOUS_ALL, 0x2503, AMBIGUOUS_MBCS, 0x2505, 18,
            0x2665, AMBIGUOUS_ALL, 0x2666, 0, 0x2669, AMBIGUOUS_SBCS, 0x266a, AMBIGUOUS_ALL,
            0x266c, AMBIGUOUS_SBCS, 0x266d, AMBIGUOUS_MBCS, 0x266e, AMBIGUOUS_SBCS, 0x266f, 16,
            0x2e7f, AMBIGUOUS_SBCS, 0xf861, AMBIGUOUS_MBCS, 0xf8ff, 0, 0xfa2d, AMBIGUOUS_MBCS,
            0xfaff, UNICODE, 0xfeff, AMBIGUOUS_SBCS, 0xff00, UNICODE, 0xffee, AMBIGUOUS_MBCS,
            0xfffe, UNICODE, 0xffff, UNICODE,
        )

        fun groupForUnit(c: Char): Int {
            var low = 0
            var high = GROUPS.size / 2 - 1
            while (low < high) {
                val mid = (low + high) ushr 1
                if (c.code > GROUPS[2 * mid]) low = mid + 1 else high = mid
            }
            return GROUPS[2 * low + 1]
        }

        fun groupForLocale(locale: String?): Int = when (locale) {
            null -> 0
            "ar" -> 4
            "be", "mk", "ru", "sr", "uk" -> 5
            "bg", "cs", "hu", "pl", "ro", "sh", "sk", "sl", "sq" -> 6
            "el" -> 2
            "he", "iw" -> 3
            "ja" -> 16
            "ko" -> 17
            "th" -> 11
            "tr" -> 8
            "zhTW" -> 18
            // The source's ordered scan stops at zhTW before reaching zh.
            else -> 1
        }

        private fun ambiguous(group: Int, candidate: Int) = when (group) {
            AMBIGUOUS_SBCS -> candidate < 16
            AMBIGUOUS_MBCS -> candidate >= 16
            else -> group == AMBIGUOUS_ALL
        }

        private fun direct(c: Int): Boolean = c in 0x20..0x7f || c == 0 || c == 9 || c == 10 || c == 13 || c == 0x19
    }

    inner class Decoder : CharsetDecoderRuntime(3) {
        private val decoders = tables.map { it?.let(::CharsetMBCSDecoder) }
        private val joined = BinaryBuffer(ByteArray(6))
        private val exception = BinaryBuffer(ByteArray(2))
        private var result = CharsetCoderResult.UNDERFLOW

        private fun truncated(source: BinaryBuffer): Int {
            result = CharsetCoderResult.OVERFLOW
            source.position = source.limit
            return 0xffff
        }

        private fun readUnit(source: BinaryBuffer): Int {
            val b = source.readUnsignedByte()
            if (direct(b)) return b
            when (b) {
                CTRL -> {
                    if (source.remaining == 0) return truncated(source)
                    val value = source.readUnsignedByte()
                    return if (value < 0x80) (value - 0x20) and 0xffff else value
                }
                UNICODE -> {
                    if (source.remaining < 2) return truncated(source)
                    val high = source.readUnsignedByte()
                    val low = source.readUnsignedByte()
                    return if (high == ZERO) low shl 8 else (high shl 8) or low
                }
            }

            val explicit = b < 0x80
            val group = if (explicit) b else option
            val decoder = decoders.getOrNull(group)
            if (decoder == null) {
                result = CharsetCoderResult.unmappableForLength(1)
                return 0
            }
            val states = tables[group]!!.sharedData.mbcs.stateTable[0]
            if (group < 16) {
                if (explicit && source.remaining == 0) return truncated(source)
                val value = if (explicit) source.readUnsignedByte() else b
                if (value >= 0x80) return states[value] and 0xffff
                exception.bytes[0] = group.toByte()
                exception.bytes[1] = value.toByte()
                return decoders[0]!!.simpleGetNextUChar(exception, false) and 0xffff
            }

            val start: Int
            val size: Int
            if (explicit) {
                if (source.remaining < 2) return truncated(source)
                val doubled = source.getByte(source.position).toInt() == group
                if (doubled) source.position++
                start = source.position
                size = if (doubled) 1 else 2
            } else {
                start = source.position - 1
                // ICU4J uses one byte on a transition in the unprefixed double-byte group.
                size = if (states[b] >= 0) 1 else 2
                if (start + size > source.limit) return truncated(source)
            }
            val value = decoder.simpleGetNextUChar(source.slice(start, size), false)
            source.position = start + size
            return value and 0xffff
        }

        override fun decodeLoop(
            source: BinaryBuffer, target: CharsetCharBuffer, offsets: CharsetIntBuffer?, flush: Boolean,
        ): CharsetCoderResult {
            result = CharsetCoderResult.UNDERFLOW
            while (source.remaining > 0 && target.hasRemaining()) {
                val start = source.position
                val old = toULength
                val c: Int
                val saved: Int
                if (old > 0) {
                    saved = old + minOf(3 - old, source.remaining)
                    toUBytesArray.copyInto(joined.bytes, 0, 0, old)
                    for (i in old until saved) joined.bytes[i] = source.readByte()
                    joined.position = 0
                    joined.limit = saved
                    c = readUnit(joined)
                    source.position = start + joined.position - old
                    if (result.isOverflow()) {
                        toULength = saved
                        joined.bytes.copyInto(toUBytesArray, 0, 0, saved)
                        source.position = source.limit
                        return CharsetCoderResult.UNDERFLOW
                    }
                    toULength = 0
                } else {
                    c = readUnit(source)
                    saved = source.position - start
                }
                if (result.isUnderflow()) {
                    if (c < 0xfffe) {
                        target.put(c.toChar())
                        offsets?.put(start)
                        continue
                    }
                    val length = source.position - start
                    result = if (c == 0xfffe) CharsetCoderResult.unmappableForLength(length)
                    else CharsetCoderResult.malformedForLength(length)
                }
                toULength = saved
                repeat(saved) { toUBytesArray[it] = source.getByte(start - old + it) }
                return if (result.isOverflow()) CharsetCoderResult.UNDERFLOW else result
            }
            return if (source.remaining > 0) CharsetCoderResult.OVERFLOW else result
        }
    }

    inner class Encoder : CharsetEncoderRuntime(3, byteArrayOf(63)) {
        private val encoders = tables.map { it?.let(::CharsetMBCSEncoder) }
        private val attempted = BooleanArray(tables.size)
        private val result = IntArray(1)
        private val bytes = ByteArray(3)
        private var previous = 0

        init { reset() }

        private fun tryGroup(group: Int, c: Int): Int {
            val size = encoders[group]!!.fromUChar32(c, result, false)
            if (size <= 0) {
                attempted[group] = true
                return 0
            }
            previous = group
            var length = 0
            if (group != 0 && group != option) {
                bytes[length++] = group.toByte()
                if (size == 1 && group >= 16) bytes[length++] = group.toByte()
            }
            if (size == 1 && (result[0] and 255) < 0x20) return 0
            for (i in size - 1 downTo 0) bytes[length++] = (result[0] ushr (8 * i)).toByte()
            return length
        }

        private fun unicode(c: Int): Int {
            bytes[0] = UNICODE.toByte()
            if (c and 255 == 0) {
                bytes[1] = ZERO.toByte()
                bytes[2] = (c ushr 8).toByte()
            } else {
                bytes[1] = (c ushr 8).toByte()
                bytes[2] = c.toByte()
            }
            return 3
        }

        private fun convert(c: Int): Int {
            if (direct(c)) {
                bytes[0] = c.toByte()
                return 1
            }
            val group = groupForUnit(c.toChar())
            if (group == UNICODE) return unicode(c)
            if (group == CTRL) {
                bytes[0] = CTRL.toByte()
                bytes[1] = (if (c < 0x20) 0x20 + c else c).toByte()
                return 2
            }
            if (group < UNICODE) {
                val count = tryGroup(group, c)
                if (count != 0) return count
            }

            val preferred = when (c) {
                0xa7, 0xa8, 0xb0, 0xb1, 0xb4, 0xb6, 0xd7, 0xf7 -> localeGroup
                in 0x80..0xff -> 1
                else -> localeGroup
            }
            attempted.fill(false)
            if (option != 1 && ambiguous(group, option)) {
                if (preferred < 16) {
                    var n = tryGroup(1, c)
                    if (n == 0) n = tryGroup(0, c)
                    if (n != 0) return n
                }
                val n = tryGroup(preferred, c)
                if (n != 0) return n
            }
            if (preferred > 0 && ambiguous(group, preferred)) {
                val n = tryGroup(preferred, c)
                if (n != 0) return n
            }
            if (previous > 0 && ambiguous(group, previous)) {
                val n = tryGroup(previous, c)
                if (n != 0) return n
            }
            val start = if (group == AMBIGUOUS_MBCS) 16 else 1
            val end = if (group == AMBIGUOUS_MBCS || group == AMBIGUOUS_ALL) 19 else 11
            for (g in start..end) {
                if (encoders[g] != null && !attempted[g]) {
                    val n = tryGroup(g, c)
                    if (n != 0) return n
                }
            }
            if (start == 1) {
                val n = tryGroup(0, c)
                if (n != 0) return n
            }
            return unicode(c)
        }

        override fun encodeLoop(
            source: CharsetCharBuffer, target: BinaryBuffer, offsets: CharsetIntBuffer?, flush: Boolean,
        ): CharsetCoderResult {
            previous = 0
            var index = 0
            while (source.hasRemaining()) {
                if (target.remaining == 0) return CharsetCoderResult.OVERFLOW
                val count = convert(source.get(source.position).code)
                source.position++
                val written = minOf(count, target.remaining)
                repeat(written) {
                    target.putCharsetByte(bytes[it])
                    offsets?.put(index)
                }
                index++
                if (written < count) {
                    errorBufferLength = count - written
                    bytes.copyInto(errorBuffer, 0, written, count)
                    return CharsetCoderResult.OVERFLOW
                }
            }
            return CharsetCoderResult.UNDERFLOW
        }
    }
}
