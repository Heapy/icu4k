// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2008-2015, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.text.UnicodeSet
import io.github.heapy.icu4k.util.BinaryBuffer

/** The ten ISO-2022 converters share designation state across both conversion directions. */
internal class CharsetIso2022(private val locale: String, private val version: Int) {
    private companion object {
        val KANA_FALLBACK = intArrayOf(
            0x2123, 0x2156, 0x2157, 0x2122, 0x2126, 0x2572, 0x2521, 0x2523, 0x2525,
            0x2527, 0x2529, 0x2563, 0x2565, 0x2567, 0x2543, 0x213c, 0x2522, 0x2524,
            0x2526, 0x2528, 0x252a, 0x252b, 0x252d, 0x252f, 0x2531, 0x2533, 0x2535,
            0x2537, 0x2539, 0x253b, 0x253d, 0x253f, 0x2541, 0x2544, 0x2546, 0x2548,
            0x254a, 0x254b, 0x254c, 0x254d, 0x254e, 0x254f, 0x2552, 0x2555, 0x2558,
            0x255b, 0x255e, 0x255f, 0x2560, 0x2561, 0x2562, 0x2564, 0x2566, 0x2568,
            0x2569, 0x256a, 0x256b, 0x256c, 0x256d, 0x256f, 0x2573, 0x212b, 0x212c,
        )
        const val JP = "ja"
        const val CN = "zh"
        const val KR = "ko"
        const val ESC = 0x1b
        const val SI = 0x0f
        const val SO = 0x0e
        const val ASCII = 0
        const val LATIN1 = 1
        const val GREEK = 2
        const val ROMAN = 3
        const val JIS208 = 4
        const val JIS212 = 5
        const val GB = 6
        const val KSC = 7
        const val KANA = 8
        const val GB1 = 1
        const val IR165 = 2
        const val CNS = 3
        const val PLANE = 0x20
        const val MISSING = 0xffff
        const val UNASSIGNED = 0xfffe

        val PREFERENCE = intArrayOf(ASCII, ROMAN, LATIN1, JIS208, GREEK, JIS212, GB, KSC)
        val ESC_JP = arrayOf("(B", ".A", ".F", "(J", "\$B", "$(D", "\$A", "$(C", "(I")
            .map { ("\u001b" + it).encodeToByteArray() }
        val ESC_CN = arrayOf("", "$)A", "$)E", "$)G", "$*H", "$+I", "$+J", "$+K", "$+L", "$+M")
            .map { ("\u001b" + it).encodeToByteArray() }
        val ESC_KR = "\u001b$)C".encodeToByteArray()

        fun control(b: Int) = b == ESC || b == SI || b == SO

        // Each token uses five bits. The index of the key selects the locale-specific transition.
        private const val TOKENS = "\u0000\u001b(-$@/%ABCDEFGHIJKLMRZ.)N*+O&"
        private val KEYS = intArrayOf(
            1, 34, 36, 39, 55, 57, 60, 61, 1093, 1096,
            1097, 1098, 1099, 1100, 1101, 1102, 1103, 1104, 1105, 1106,
            1109, 1154, 1157, 1160, 1161, 1176, 1178, 1179, 1254, 1257,
            1768, 1773, 1957, 35105, 36933, 36936, 36937, 36938, 36939, 36940,
            36942, 36943, 36944, 36945, 36946, 36947, 36948, 37640, 37642, 37644,
            37646, 37711, 37744, 37745, 37746, 37747, 37748, 40133, 40136, 40138,
            40139, 40140, 40141, 1123363, 35947624, 35947625, 35947626, 35947627,
            35947629, 35947630, 35947631, 35947635, 35947636, 35947638,
        )
        fun transition(key: Int, b: Int): Int {
            val token = TOKENS.indexOf(b.toChar())
            if (token <= 0) return -1
            val wanted = (key shl 5) + token
            var low = 0
            var high = KEYS.lastIndex
            while (low <= high) {
                val mid = (low + high) ushr 1
                val value = KEYS[mid]
                when {
                    wanted < value -> high = mid - 1
                    wanted > value -> low = mid + 1
                    else -> return mid
                }
            }
            return -2
        }
        fun partialKey(index: Int): Int = KEYS[index]
    }

    private class State {
        val cs = IntArray(4)
        var g = 0
        var prevG = 0
        fun reset() {
            cs.fill(0)
            g = 0
            prevG = 0
        }
    }

    private val to = State()
    private val from = State()
    private var emptySegment = false
    private var key = 0
    private val maxBytes = if (locale == JP) 6 else 8
    private val ibm = locale == KR && version == 1
    private val converters = arrayOfNulls<MBCSConverterData>(9)

    init {
        when (locale) {
            JP -> {
                converters[JIS208] = MBCSConverterData.load("ibm-943_P15A-2003")
                if (version >= 1) converters[JIS212] = MBCSConverterData.load("jisx-212")
                if (version >= 2) {
                    converters[GREEK] = MBCSConverterData.load("ibm-9005_X110-2007")
                    converters[GB] = MBCSConverterData.load("ibm-5478_P100-1995")
                    converters[KSC] = MBCSConverterData.load("windows-949-2000")
                }
            }
            CN -> {
                converters[GB1] = MBCSConverterData.load("ibm-5478_P100-1995")
                if (version == 1) converters[IR165] = MBCSConverterData.load("iso-ir-165")
                converters[CNS] = MBCSConverterData.load("cns-11643-1992")
            }
            KR -> converters[0] = MBCSConverterData.load(if (ibm) "icu-internal-25546" else "ibm-949_P110-1999")
            else -> throw IllegalArgumentException(locale)
        }
    }

    private val decoders = converters.map { it?.let(::CharsetMBCSDecoder) }
    private val encoders = converters.map { it?.let(::CharsetMBCSEncoder) }

    fun addUnicodeSet(target: UnicodeSet, fallback: Boolean = false) {
        when (locale) {
            JP -> {
                target.add(0xa5).add(0x203e).add(0, if (version >= 2) 0xff else 0x7f)
                if (version >= 3 || fallback) target.add(0xff61, 0xff9f)
            }
            CN -> target.add(0, 0x7f)
        }
        for ((i, converter) in converters.withIndex()) {
            if (converter == null) continue
            val filter = when {
                locale == CN && version == 0 && i == CNS -> MBCSFilter.CNS_PLANES_1_2
                locale == JP && i == JIS208 -> MBCSFilter.SJIS
                i == KSC -> MBCSFilter.GR94
                else -> MBCSFilter.NONE
            }
            converter.sharedData.mbcs.addFilteredUnicodeSet(target, fallback, filter)
        }
        target.remove(SO).remove(SI).remove(ESC).remove(0x80, 0x9f)
    }

    private fun resetState() {
        to.reset()
        from.reset()
        emptySegment = false
    }

    private fun supportsJP(cs: Int): Boolean = when (cs) {
        ASCII, ROMAN, JIS208, KANA -> true
        JIS212 -> version >= 1
        else -> version >= 2
    }

    inner class Decoder : CharsetDecoderRuntime(maxBytes) {
        private val bytes = BinaryBuffer(ByteArray(3))

        init {
            initializeKR()
        }

        private fun initializeKR() {
            if (ibm) with(decoders[0]!!) {
                toUnicodeStatus = 0
                mode = 0
                toULength = 0
            }
        }

        override fun reset() {
            super.reset()
            initializeKR()
            resetState()
        }

        private fun singleShift(group: Int, length: Int): CharsetCoderResult {
            if (to.cs[group] == 0) return CharsetCoderResult.malformedForLength(length)
            if (to.g < 2) to.prevG = to.g
            to.g = group
            return CharsetCoderResult.UNDERFLOW
        }

        private fun designate(index: Int, length: Int, position: Int): CharsetCoderResult {
            when (locale) {
                JP -> {
                    val cs = when (index) {
                        5 -> return singleShift(2, length)
                        10 -> ASCII
                        16, 18 -> ROMAN
                        17 -> KANA
                        22, 24, 32 -> JIS208
                        23 -> GB
                        30 -> LATIN1
                        31 -> GREEK
                        37 -> KSC
                        38 -> JIS212
                        else -> return CharsetCoderResult.malformedForLength(length)
                    }
                    val group = if (cs == LATIN1 || cs == GREEK) 2 else 0
                    if (!supportsJP(cs)) {
                        return CharsetCoderResult.unmappableForLength(if (group == 2) length else position - 1)
                    }
                    to.cs[group] = cs
                }
                CN -> when (index) {
                    5, 6 -> return singleShift(index - 3, length)
                    47 -> to.cs[1] = GB1
                    49 -> if (version != 0) to.cs[1] = IR165 else return CharsetCoderResult.unmappableForLength(length)
                    50, 51 -> to.cs[index - 49] = PLANE + index - 49
                    in 52..56 -> if (version != 0) to.cs[3] = PLANE + index - 49
                        else return CharsetCoderResult.unmappableForLength(position - 1)
                    else -> return CharsetCoderResult.unmappableForLength(length)
                }
                KR -> if (index != 48) return CharsetCoderResult.unmappableForLength(length)
            }
            return CharsetCoderResult.UNDERFLOW
        }

        private fun changeState(source: BinaryBuffer): CharsetCoderResult {
            val before = toULength
            val start = source.position
            while (source.remaining > 0) {
                val b = source.readUnsignedByte()
                toUBytesArray[toULength++] = b.toByte()
                val index = transition(key, b)
                when (index) {
                    in 0..4, 7, 21, in 25..28, 33, 63 -> {
                        key = partialKey(index)
                        continue
                    }
                    // ICU clears the prefix on a non-token, but retains it on a failed key lookup.
                    -1 -> key = 0
                    in 0..Int.MAX_VALUE -> key = 0
                }
                val length = source.position - start
                val result = if (index < 0) CharsetCoderResult.malformedForLength(length)
                    else designate(index, length, source.position)
                if (!result.isError()) {
                    toULength = 0
                } else if (result.isMalformed() && toULength > 1) {
                    // Report ESC and replay the suffix, even if part of it came from an earlier buffer.
                    val back = toULength - 1
                    if (back > length) {
                        preToULength = length - back
                        toUBytesArray.copyInto(preToUArray, 0, 1, 1 - preToULength)
                    }
                    source.position -= minOf(back, length)
                    toULength = 1
                }
                return result
            }
            return CharsetCoderResult.UNDERFLOW
        }

        private fun escape(source: BinaryBuffer): CharsetCoderResult {
            val start = source.position
            val oldLength = toULength
            if (locale == KR) emptySegment = false
            var result = changeState(source)
            if (key == 0 && !result.isError() && emptySegment && (locale == CN || version == 0)) {
                val length = source.position - start
                result = CharsetCoderResult.malformedForLength(length)
                toULength = oldLength + length
            }
            if (result.isError()) emptySegment = false
            else if (locale == JP && key == 0) emptySegment = true
            return result
        }

        private fun badCharacter(raw: Int, cp: Int = MISSING): CharsetCoderResult {
            toULength = 0
            if (raw > 0xff) toUBytesArray[toULength++] = (raw ushr 8).toByte()
            toUBytesArray[toULength++] = raw.toByte()
            return if (cp == UNASSIGNED) CharsetCoderResult.unmappableForLength(1)
                else CharsetCoderResult.malformedForLength(1)
        }

        private fun singleJP(cs: Int, b: Int): Int {
            val result = when {
                version == 4 && b in 0xa1..0xdf && cs !in JIS208..KSC -> b + 0xff61 - 0xa1
                cs == KANA -> if (b in 0x21..0x5f) b + 0xff61 - 0x21 else return -1
                cs in JIS208..KSC -> return -1
                b > 0x7f -> MISSING
                cs == LATIN1 -> b + 0x80
                cs == GREEK -> converters[cs]!!.sharedData.mbcs.stateTable[0][b + 0x80] and 0xffff
                cs == ROMAN && b == 0x5c -> 0xa5
                cs == ROMAN && b == 0x7e -> 0x203e
                else -> b
            }
            if (to.g >= 2) to.g = to.prevG
            return result
        }

        private fun pair(cs: Int, first: Int, second: Int): Int {
            var table = cs
            val buf = bytes.bytes
            bytes.limit = 2
            when {
                locale == KR || locale == JP && cs == KSC -> {
                    buf[0] = (first + 0x80).toByte()
                    buf[1] = (second + 0x80).toByte()
                }
                locale == JP && cs == JIS208 -> {
                    val lead = (first + 1) ushr 1
                    buf[0] = (lead + if (lead <= 0x2f) 0x70 else 0xb0).toByte()
                    buf[1] = (second + when {
                        first and 1 == 0 -> 0x7e
                        second <= 0x5f -> 0x1f
                        else -> 0x20
                    }).toByte()
                }
                locale == CN && cs > PLANE -> {
                    table = CNS
                    bytes.limit = 3
                    buf[0] = (0x80 + cs - PLANE).toByte()
                    buf[1] = first.toByte()
                    buf[2] = second.toByte()
                }
                else -> {
                    buf[0] = first.toByte()
                    buf[1] = second.toByte()
                }
            }
            return decoders[table]!!.simpleGetNextUChar(bytes, locale == KR && isFallbackUsed())
        }

        private fun write(
            cp: Int, length: Int, source: BinaryBuffer, target: CharsetCharBuffer, offsets: CharsetIntBuffer?,
        ) {
            // The three ICU variants address the offsets buffer differently.
            if (locale == KR) {
                target.put(cp.toChar())
                if (offsets != null) {
                    if (target.position >= offsets.capacity) throw IndexOutOfBoundsException()
                    offsets.array[target.position] = source.position - length
                }
                return
            }
            fun put(value: Char) {
                if (offsets != null) {
                    val i = if (locale == JP) target.remaining else target.position
                    if (i >= offsets.limit) throw IndexOutOfBoundsException()
                    val at = if (locale == CN && cp > MISSING) source.position else source.remaining
                    offsets.array[i] = at - length
                }
                target.put(value)
            }
            if (cp <= 0xffff) put(cp.toChar())
            else {
                put(((cp ushr 10) + 0xd7c0).toChar())
                val trail = ((cp and 1023) + 0xdc00).toChar()
                if (target.hasRemaining()) put(trail) else charErrorBufferArray[charErrorBufferLength++] = trail
            }
        }

        override fun decodeLoop(
            source: BinaryBuffer, target: CharsetCharBuffer, offsets: CharsetIntBuffer?, flush: Boolean,
        ): CharsetCoderResult {
            if (ibm) return decodeIBM(source, target, offsets, flush)
            var resumeEscape = key != 0
            var resumePair = !resumeEscape && toULength == 1 && source.remaining > 0 && target.hasRemaining()
            if (resumePair) toULength = 0
            while (source.remaining > 0 || resumeEscape) {
                if (!resumeEscape && !target.hasRemaining()) return CharsetCoderResult.OVERFLOW
                val lead = when {
                    resumeEscape -> ESC
                    resumePair -> toUBytesArray[0].toInt() and 255
                    else -> source.readUnsignedByte()
                }
                if (!resumePair) when (lead) {
                    ESC -> {
                        if (!resumeEscape) source.position--
                        resumeEscape = false
                        val result = escape(source)
                        if (result.isError()) return result
                        continue
                    }
                    SI, SO -> {
                        if (locale == JP && version != 3 || locale == CN && lead == SO && to.cs[1] == 0) {
                            emptySegment = false
                            return badCharacter(lead)
                        }
                        to.g = if (lead == SI) 0 else 1
                        if (locale == JP) {
                            if (lead == SO) to.cs[1] = KANA
                        } else if (lead == SI && emptySegment) {
                            emptySegment = false
                            return badCharacter(lead)
                        } else emptySegment = lead == SO
                        continue
                    }
                    10, 13 -> when (locale) {
                        JP -> {
                            if (to.cs[0] != ROMAN) to.cs[0] = ASCII
                            to.cs[2] = 0
                            to.g = 0
                        }
                        CN -> to.reset()
                    }
                }
                emptySegment = false
                val cs = to.cs[to.g]
                var raw = lead
                var cp = when {
                    resumePair -> -1
                    locale == JP -> singleJP(cs, lead)
                    to.g != 0 -> -1
                    lead > 0x7f -> MISSING
                    locale == KR -> {
                        bytes.limit = 1
                        bytes.bytes[0] = lead.toByte()
                        decoders[0]!!.simpleGetNextUChar(bytes, isFallbackUsed())
                    }
                    else -> lead
                }
                if (cp == -1) {
                    if (source.remaining == 0) {
                        toUBytesArray[0] = lead.toByte()
                        toULength = 1
                        return CharsetCoderResult.UNDERFLOW
                    }
                    resumePair = false
                    val trail = source.getByte(source.position).toInt() and 255
                    cp = MISSING
                    if (lead in 0x21..0x7e && trail in 0x21..0x7e) {
                        source.position++
                        raw = (lead shl 8) or trail
                        cp = pair(cs, lead, trail)
                    } else if (trail !in 0x21..0x7e && !control(trail)) {
                        source.position++
                        raw = (lead shl 8) or trail
                        if (locale != KR) raw = raw or 0x10000
                    }
                    if (locale == CN && to.g >= 2) to.g = to.prevG
                }
                if (cp == MISSING || cp == UNASSIGNED || locale == KR && cp > MISSING) return badCharacter(raw, cp)
                write(cp, if (raw > 255) 2 else 1, source, target, offsets)
            }
            return CharsetCoderResult.UNDERFLOW
        }

        private fun decodeIBM(
            source: BinaryBuffer, target: CharsetCharBuffer, offsets: CharsetIntBuffer?, flush: Boolean,
        ): CharsetCoderResult {
            val decoder = decoders[0]!!
            val start = source.position
            var previous = start
            var resumeEscape = key != 0
            var result = CharsetCoderResult.UNDERFLOW
            while (resumeEscape || source.remaining > 0) {
                if (!resumeEscape) {
                    var end = source.position
                    while (end < source.limit && source.getByte(end).toInt() != ESC) end++
                    if (end > source.position) {
                        if (toULength > 0) toUBytesArray.copyInto(decoder.toUBytesArray)
                        decoder.toULength = toULength
                        val written = target.position
                        val oldLimit = source.limit
                        source.limit = end
                        result = decoder.decodeLoop(source, target, offsets, flush)
                        source.limit = oldLimit
                        if (offsets != null && previous != start) {
                            // ICU walks the output cursors during offset adjustment.
                            while (written < target.position) {
                                if (!offsets.hasRemaining()) throw CharsetBufferUnderflowException()
                                if (offsets.array[offsets.position] >= 0) offsets.array[offsets.position] += previous - start
                                offsets.position++
                                target.get()
                            }
                        }
                        previous = source.position
                        if (decoder.toULength > 0) decoder.toUBytesArray.copyInto(toUBytesArray)
                        toULength = decoder.toULength
                        if (result.isOverflow()) {
                            if (decoder.charErrorBufferLength > 0) decoder.charErrorBufferArray.copyInto(charErrorBufferArray)
                            charErrorBufferLength = decoder.charErrorBufferLength
                            decoder.charErrorBufferLength = 0
                        }
                    }
                    if (!result.isUnderflow() || source.remaining == 0) return result
                }
                resumeEscape = false
                result = changeState(source)
                if (result.isError()) return result
            }
            return result
        }
    }

    inner class Encoder : CharsetEncoderRuntime(maxBytes, if (ibm) byteArrayOf(0x2f, 0x7e) else byteArrayOf(0x1a)) {
        private val buffer = ByteArray(8)
        private val choices = IntArray(9)
        private val value = IntArray(1)
        private var size = 0

        init {
            initializeKR()
        }

        private fun initializeKR() {
            if (locale != KR) return
            if (errorBufferLength == 0) {
                ESC_KR.copyInto(errorBuffer)
                errorBufferLength = ESC_KR.size
            }
            if (ibm) with(encoders[0]!!) {
                fromUChar32 = 0
                fromUnicodeStatus = 1
            }
        }

        override fun reset() {
            super.reset()
            resetState()
            initializeKR()
        }

        private fun emit(byte: Int) {
            buffer[size++] = byte.toByte()
        }

        private fun emit(bytes: ByteArray) {
            bytes.copyInto(buffer, size)
            size += bytes.size
        }

        private fun shift(group: Int) {
            if (group == from.g) return
            if (group < 2) {
                emit(if (group == 0) SI else SO)
                from.g = group
            } else {
                emit(ESC)
                emit(if (group == 2) 0x4e else 0x4f)
            }
        }

        private fun finishIBM(result: CharsetCoderResult): CharsetCoderResult {
            val encoder = encoders[0]!!
            fromUChar32 = encoder.fromUChar32
            if (result.isOverflow()) {
                if (encoder.errorBufferLength > 0) encoder.errorBuffer.copyInto(errorBuffer)
                errorBufferLength = encoder.errorBufferLength
                encoder.errorBufferLength = 0
            }
            return result
        }

        override fun cbFromUWriteSub(
            source: CharsetCharBuffer, target: BinaryBuffer, offsets: CharsetIntBuffer?,
        ): CharsetCoderResult {
            val sub = replacement
            size = 0
            if (ibm) {
                val encoder = encoders[0]!!
                val previous = encoder.replacement
                encoder.replaceWith(sub)
                encoder.fromUChar32 = fromUChar32
                val result = encoder.writeSubstitution(source, target, offsets, 0x1a)
                encoder.replaceWith(previous)
                return finishIBM(result)
            }
            if (locale == KR) {
                val status = if (sub.size == 1) 0 else 1
                if (status != fromUnicodeStatus) emit(if (status == 0) SI else SO)
                fromUnicodeStatus = status
                emit(sub[0].toInt())
                if (status == 1) emit(sub[1].toInt())
            } else {
                shift(0)
                if (locale == JP && from.cs[0] != ASCII && from.cs[0] != ROMAN) {
                    from.cs[0] = ASCII
                    emit(ESC_JP[ASCII])
                }
                emit(sub[0].toInt())
            }
            return fromUWriteBytes(this, buffer, 0, size, target, offsets, source.position - 1)
        }

        private fun fromSJIS(encoded: Int): Int {
            if (encoded > 0xeffc) return 0
            val trail = encoded and 255
            val high = encoded and 0xff00
            val row = (high - if (high <= 0x9f00) 0x7000 else 0xb000) shl 1
            return if (trail <= 0x9e) {
                (row - 256) or ((trail - if (trail <= 0x7e) 0x1f else 0x20) and 255)
            } else row or ((trail - 0x7e) and 255)
        }

        private fun fromGR94(encoded: Int): Int =
            if (encoded in 0xa1a1..0xfefe && encoded and 255 in 0xa1..0xfe) encoded - 0x8080 else 0

        private fun greek(cp: Int, fallback: Boolean): Int {
            val table = converters[GREEK]!!.sharedData.mbcs
            if (cp >= 0x10000 && !table.hasSupplementary()) return 0
            val t = table.fromUnicodeTable
            val index = t[cp ushr 10].code + ((cp ushr 4) and 63)
            val word = table.fromUnicodeChars!![t[index].code + (cp and 15)].code
            value[0] = word and 255
            return when {
                word >= 0xf00 -> 1
                word >= (if (fallback) 0x800 else 0xc00) -> -1
                else -> 0
            }
        }

        private fun choicesJP(): Int {
            var count = 0
            if (version >= 3) choices[count++] = KANA
            choices[count++] = from.cs[0]
            if (from.cs[2] != 0) choices[count++] = from.cs[2]
            for (cs in PREFERENCE) {
                if (cs != from.cs[0] && (cs == ASCII || cs != from.cs[2]) && supportsJP(cs)) choices[count++] = cs
            }
            return count
        }

        private fun encodeJP(cp: Int): Boolean {
            var cs = ASCII
            var group = 0
            var length = 0
            var encoded = 0
            var fallback = useFallback
            for (i in 0 until choicesJP()) {
                val candidate = choices[i]
                var selected = candidate
                var g = 0
                var n = 1
                val code = when (candidate) {
                    ASCII -> if (cp <= 0x7f) cp else continue
                    LATIN1 -> {
                        if (cp !in 0xa0..0xff) continue
                        g = 2
                        cp - 0x80
                    }
                    KANA -> {
                        if (cp !in 0xff61..0xff9f) continue
                        if (version == 3) {
                            from.cs[1] = KANA
                            g = 1
                            cp - 0xff61 + 0x21
                        } else {
                            selected = if (from.cs[0] in JIS208..KSC) ROMAN else from.cs[0]
                            cp - 0xff61 + 0xa1
                        }
                    }
                    ROMAN -> when {
                        cp <= 0x7f && cp != 0x5c && cp != 0x7e -> cp
                        cp == 0xa5 -> 0x5c
                        cp == 0x203e -> 0x7e
                        else -> continue
                    }
                    GREEK -> {
                        n = greek(cp, fallback)
                        if (n == 0 || n < 0 && length != 0 || value[0] !in 0xa0..0xff) continue
                        g = 2
                        value[0] - 0x80
                    }
                    else -> {
                        n = encoders[candidate]!!.fromUChar32(cp, value, fallback)
                        if (n == 2 || n == -2 && length == 0) {
                            when (candidate) {
                                JIS208 -> fromSJIS(value[0]).takeUnless { it == 0 } ?: continue
                                KSC -> fromGR94(value[0]).takeUnless { it == 0 } ?: continue
                                else -> value[0]
                            }
                        } else if (candidate == JIS208 && length == 0 && fallback && cp in 0xff61..0xff9f) {
                            n = -2
                            KANA_FALLBACK[cp - 0xff61]
                        } else continue
                    }
                }
                cs = selected
                group = g
                encoded = code
                length = n
                if (length > 0) break
                fallback = false
            }
            if (length == 0) return false
            if (group == 0) shift(0)
            if (from.cs[group] != cs) {
                emit(ESC_JP[cs])
                from.cs[group] = cs
            }
            shift(group)
            if (length == 2 || length == -2) emit(encoded ushr 8)
            emit(encoded)
            if (cp == 10 || cp == 13) from.cs[2] = 0
            return true
        }

        private fun choicesCN(): Int {
            val current = from.cs[1]
            val first = when {
                version == 2 -> PLANE + 1
                current == 0 -> GB1
                else -> current
            }
            choices[0] = first
            choices[1] = if (first == GB1) PLANE + 1 else GB1
            if (version != 1) return 2
            choices[2] = if (first == IR165) PLANE + 1 else IR165
            return 3
        }

        private fun encodeCN(cp: Int): Boolean {
            if (cp <= 0x7f) {
                shift(0)
                emit(cp)
                if (cp == 10 || cp == 13) from.reset()
                return true
            }
            for (i in 0 until choicesCN()) {
                var cs = choices[i]
                var group = 1
                if (cs > PLANE) {
                    if (encoders[CNS]!!.fromUChar32(cp, value, useFallback) != 3) continue
                    cs = PLANE + (value[0] ushr 16) - 0x80
                    group = when (cs) {
                        PLANE + 1 -> 1
                        PLANE + 2 -> 2
                        else -> if (version == 1) 3 else continue
                    }
                } else if (encoders[cs]!!.fromUChar32(cp, value, useFallback) != 2) continue
                if (from.cs[group] != cs) {
                    val index = if (cs < CNS) cs else CNS + cs - PLANE - 1
                    if (index !in ESC_CN.indices) throw IndexOutOfBoundsException()
                    emit(ESC_CN[index])
                    from.cs[group] = cs
                }
                shift(group)
                emit(value[0] ushr 8)
                emit(value[0])
                return true
            }
            return false
        }

        private fun encodeKR(cp: Int): Boolean {
            val length = encoders[0]!!.fromUChar32(cp, value, useFallback)
            val code = when (length) {
                1 -> if (value[0] <= 0x7f) value[0] else return false
                2 -> fromGR94(value[0]).takeUnless { it == 0 } ?: return false
                else -> return false
            }
            val status = length - 1
            if (status != fromUnicodeStatus) emit(if (status == 0) SI else SO)
            fromUnicodeStatus = status
            if (status == 1) emit(code ushr 8)
            emit(code)
            return true
        }

        private fun write(
            source: CharsetCharBuffer, target: BinaryBuffer, offsets: CharsetIntBuffer?,
        ): CharsetCoderResult {
            val index = source.position - 1
            if (locale == KR) {
                for (i in 0 until size) {
                    if (target.remaining > 0) {
                        target.putCharsetByte(buffer[i])
                        offsets?.put(index)
                    } else errorBuffer[errorBufferLength++] = buffer[i]
                }
                return if (errorBufferLength == 0) CharsetCoderResult.UNDERFLOW else CharsetCoderResult.OVERFLOW
            }
            if (size == 1) {
                target.putCharsetByte(buffer[0])
                offsets?.put(if (locale == JP) source.remaining - 1 else index)
            } else if (size == 2 && target.remaining >= 2) {
                target.putCharsetByte(buffer[0])
                target.putCharsetByte(buffer[1])
                val at = if (locale == CN) source.position else index
                offsets?.put(at)
                offsets?.put(at)
            } else return fromUWriteBytes(this, buffer, 0, size, target, offsets, index)
            return CharsetCoderResult.UNDERFLOW
        }

        override fun encodeLoop(
            source: CharsetCharBuffer, target: BinaryBuffer, offsets: CharsetIntBuffer?, flush: Boolean,
        ): CharsetCoderResult {
            if (ibm) {
                val encoder = encoders[0]!!
                encoder.fromUChar32 = fromUChar32
                return finishIBM(encoder.cnvMBCSFromUnicodeWithOffsets(source, target, offsets, flush))
            }
            var result = CharsetCoderResult.UNDERFLOW
            var lead = fromUChar32 != 0 && target.remaining > 0
            while (source.hasRemaining() || lead) {
                if (target.remaining == 0) return CharsetCoderResult.OVERFLOW
                val start = source.position
                var cp = if (lead) fromUChar32 else source.get().code
                if (lead || cp in 0xd800..0xdfff) {
                    lead = false
                    handleSurrogates(source, cp.toChar())?.let { return it }
                    if (locale == KR) return CharsetCoderResult.unmappableForLength(2)
                    cp = fromUChar32
                    fromUChar32 = 0
                }
                if (control(cp)) {
                    fromUChar32 = cp
                    return CharsetCoderResult.malformedForLength(1)
                }
                size = 0
                val found = when (locale) {
                    JP -> encodeJP(cp)
                    CN -> encodeCN(cp)
                    else -> encodeKR(cp)
                }
                if (!found) {
                    fromUChar32 = cp
                    return CharsetCoderResult.unmappableForLength(source.position - start)
                }
                result = write(source, target, offsets)
            }
            if (flush && fromUChar32 == 0) {
                size = 0
                if (locale == KR && fromUnicodeStatus != 0) {
                    emit(SI)
                    fromUnicodeStatus = 0
                } else {
                    shift(0)
                    if (locale == JP && from.cs[0] != ASCII) {
                        emit(ESC_JP[ASCII])
                        from.cs[0] = ASCII
                    }
                }
                if (size > 0) {
                    var index = source.position - 1
                    if (index >= 0 && source.get(index).code in 0xdc00..0xdfff &&
                        (index == 0 || source.get(index - 1).code in 0xd800..0xdbff)) index--
                    val end = fromUWriteBytes(this, buffer, 0, size, target, offsets, index)
                    if (locale != KR) result = end
                }
            }
            return result
        }
    }
}
