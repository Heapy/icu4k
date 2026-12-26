// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2008-2015, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.text.UnicodeSet
import io.github.heapy.icu4k.util.BinaryBuffer

/** The ten ISO-2022 converters share designation state across both conversion directions. */
internal class CharsetIso2022(private val locale: String, private val version: Int) {
    private companion object {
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
            return if (token <= 0) -1 else KEYS.binarySearch((key shl 5) + token)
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
}
