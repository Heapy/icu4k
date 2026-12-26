// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2006-2015, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.util.BinaryBuffer

internal class CharsetMBCSEncoder(val converter: MBCSConverterData) : CharsetEncoderRuntime(converter.maxBytesPerChar, converter.substitution, converter.subChar1) {
    override val subChar1: Byte get() = converter.subChar1
    private val table get() = converter.sharedData.mbcs
    private val chars get() = if (converter.options and 0x10 != 0) table.swapLFNLFromUnicodeChars!! else table.fromUnicodeChars!!
    init { reset() }
    override fun replacementChanged(value: ByteArray) { converter.replaceSubstitution(value) }
    private class Result(var value: CharsetCoderResult = CharsetCoderResult.UNDERFLOW)
    private data class Cursor(var c: Int, var pos: Int, var index: Int, var next: Int = 0, var previous: Int = -1, var width: Int = 0, var read: Boolean = true) {
        fun take(x: Cursor, width: Boolean = true) {
            c = x.c; pos = x.pos; index = x.index; next = x.next; previous = x.previous
            if (width) this.width = x.width
        }
    }
    private fun isLead(c: Int) = c in 0xd800..0xdbff
    private fun isSurrogate(c: Int) = c in 0xd800..0xdfff
    private fun pair(lead: Int, trail: Int): Int {
        require(isLead(lead) && trail in 0xdc00..0xdfff)
        return ((lead - 0xd800) shl 10) + trail - 0xdc00 + 0x10000
    }
    private fun count(c: Int) = if (c >= 0x10000) 2 else 1
    private fun single(c: Int): Int {
        val t = table.fromUnicodeTable
        return chars[t[t[c ushr 10].code + ((c ushr 4) and 63)].code + (c and 15)].code
    }
    private fun stage(c: Int): Int = table.fromUnicodeTableInts!![table.fromUnicodeTable[c ushr 10].code + ((c ushr 4) and 63)]
    private fun roundtrip(entry: Int, c: Int) = entry and (1 shl (16 + (c and 15))) != 0
    private fun value2(entry: Int, c: Int) = chars[16 * (entry and 65535) + (c and 15)].code
    private fun value3(entry: Int, c: Int): Int {
        val index = (16 * (entry and 65535) + (c and 15)) * 3
        val b = table.fromUnicodeBytes!!
        return ((b[index].toInt() and 255) shl 16) or ((b[index + 1].toInt() and 255) shl 8) or (b[index + 2].toInt() and 255)
    }
    private fun continuation(source: CharsetCharBuffer, target: BinaryBuffer, offsets: CharsetIntBuffer?, flush: Boolean): CharsetCoderResult {
        val value = IntArray(1)
        var match = MBCSFromUnicodeExtension.match(table.extIndexes, preFromUFirstCP, preFromUArray, preFromUBegin, preFromULength, source, value, useFallback, flush)
        if (match >= 2) {
            match -= 2
            if (match >= preFromULength) { source.position += match - preFromULength; preFromULength = 0 }
            else {
                val length = preFromULength - match
                preFromUArray.copyInto(preFromUArray, preFromUBegin, preFromUBegin + match, preFromUBegin + match + length)
                preFromULength = (-length).toByte().toInt()
            }
            preFromUFirstCP = -1
            // Source ignores writeFromU's result in continuation.
            MBCSFromUnicodeExtension.write(this, table.extIndexes, value[0], target, offsets, -1)
        } else if (match < 0) {
            var pos = source.position; match = -match - 2
            for (j in preFromULength until match) preFromUArray[j] = source.get(pos++)
            source.position = pos; preFromULength = match.toByte().toInt()
        } else {
            if (match == 1) useSubChar1 = true
            fromUChar32 = preFromUFirstCP; preFromUFirstCP = -1; preFromULength = (-preFromULength).toByte().toInt()
            return CharsetCoderResult.unmappableForLength(1)
        }
        return CharsetCoderResult.UNDERFLOW
    }
    private fun unassignedCP(cp: Int, source: CharsetCharBuffer, target: BinaryBuffer, offsets: CharsetIntBuffer?, index: Int, length: Int, flush: Boolean, result: Result): Int {
        useSubChar1 = false
        if (table.extIndexes != null) {
            val value = IntArray(1)
            var match = MBCSFromUnicodeExtension.match(table.extIndexes, cp, null, 0, 0, source, value, useFallback, flush)
            if (match >= 2 && !(((value[0] ushr 24) and 31) == 1 && table.outputType.toInt() == 0xdb)) {
                source.position += match - 2
                result.value = MBCSFromUnicodeExtension.write(this, table.extIndexes, value[0], target, offsets, index)
                return 0
            } else if (match < 0) {
                preFromUFirstCP = cp
                var pos = source.position; match = -match - 2
                for (j in 0 until match) preFromUArray[j] = source.get(pos++)
                source.position = pos; preFromULength = match.toByte().toInt()
                return 0
            } else if (match == 1) useSubChar1 = true
        }
        if (converter.options and 0x8000 != 0) for (r in gbRanges) if (cp in r[0]..r[1]) {
            var linear = linear(r[2]) - linear(0x81308130L) + cp - r[0]
            val bytes = ByteArray(4)
            bytes[3] = (0x30 + linear % 10).toByte(); linear /= 10
            bytes[2] = (0x81 + linear % 126).toByte(); linear /= 126
            bytes[1] = (0x30 + linear % 10).toByte(); linear /= 10
            bytes[0] = (0x81 + linear).toByte()
            result.value = fromUWriteBytes(this, bytes, 0, 4, target, offsets, index)
            return 0
        }
        result.value = CharsetCoderResult.unmappableForLength(length)
        return cp
    }
    private fun unassigned(source: CharsetCharBuffer, target: BinaryBuffer, offsets: CharsetIntBuffer?, x: Cursor, flush: Boolean, result: Result, generic: Boolean): Boolean {
        val start = x.pos; source.position = x.pos
        x.c = unassignedCP(x.c, source, target, null, x.index, x.next, flush, result)
        x.pos = source.position; x.next += x.pos - start
        if (generic) x.width = fromUnicodeStatus
        if (result.value.isError()) return false
        if (!generic || offsets != null) { if (generic) x.previous = x.index; x.index = x.next }
        return true
    }
    private fun trail(source: CharsetCharBuffer, target: BinaryBuffer, mask: Int, x: Cursor, flush: Boolean, result: Result, generic: Boolean): Boolean {
        if (x.pos < source.limit) {
            val low = source.get(x.pos).code
            if (low in 0xdc00..0xdfff) {
                ++x.pos; ++x.next; x.c = pair(x.c, low)
                if (mask and 1 == 0) {
                    if (generic) fromUnicodeStatus = x.width
                    x.read = true
                    return unassigned(source, target, null, x, flush, result, generic)
                }
                x.read = false; return true
            }
            result.value = CharsetCoderResult.malformedForLength(1)
        }
        return false
    }
    override fun encodeLoop(source: CharsetCharBuffer, target: BinaryBuffer, offsets: CharsetIntBuffer?, flush: Boolean): CharsetCoderResult {
        val result = Result()
        try {
            if (!flush && preFromUFirstCP >= 0) {
                result.value = continuation(source, target, offsets, flush)
                if (result.value.isError() || preFromULength < 0) return result.value
            }
            val output = table.outputType.toInt(); val mask = table.unicodeMask.toInt()
            if (output == 0 && mask and 2 == 0) return if (mask and 1 == 0) singleBMP(source, target, offsets, flush) else singleOrDouble(source, target, offsets, flush, true)
            if (output == 1) return singleOrDouble(source, target, offsets, flush, false)
            val x = Cursor(fromUChar32, source.position, if (fromUChar32 == 0) 0 else -1, width = if (output == 12) if (fromUnicodeStatus == 0) 1 else fromUnicodeStatus else 0)
            val si = siso(false); val so = siso(true)
            var loop = true
            if (x.c != 0 && target.remaining > 0) {
                if (isLead(x.c) && mask and 2 == 0) loop = trail(source, target, mask, x, flush, result, true) else x.read = false
            }
            if (loop) while (!x.read || x.pos < source.limit) {
                if (target.remaining == 0) { result.value = CharsetCoderResult.OVERFLOW; break }
                if (x.read) {
                    x.c = source.get(x.pos++).code; ++x.next
                    if (isSurrogate(x.c) && mask and 2 == 0) {
                        if (isLead(x.c)) {
                            val child = x.copy(read = true)
                            loop = trail(source, target, mask, child, flush, result, true)
                            x.take(child, width = false)
                            if (child.read) { if (loop) continue else break }
                        } else { result.value = CharsetCoderResult.malformedForLength(1); break }
                    }
                } else x.read = true
                var entry = stage(x.c)
                var value = 0; var length = 0
                when (output) {
                    12 -> {
                        fromUnicodeStatus = x.width; value = value2(entry, x.c)
                        if (value <= 255) {
                            if (value == 0 && !roundtrip(entry, x.c)) length = 0
                            else if (x.width <= 1) length = 1
                            else { for (i in si.indices) value = value or (si[i].toInt() shl (8 * (si.size - i))); length = 1 + si.size; x.width = 1 }
                        } else if (x.width == 2) length = 2
                        else { for (i in so.indices) value = value or (so[i].toInt() shl (8 * (so.size + 1 - i))); length = 2 + so.size; x.width = 2 }
                    }
                    0xdb -> { value = value2(entry, x.c); if (value <= 255) { value = 0; entry = 0 } else length = 2 }
                    2 -> { value = value3(entry, x.c); length = if (value <= 255) 1 else if (value <= 65535) 2 else 3 }
                    3 -> { value = table.fromUnicodeInts!![16 * (entry and 65535) + (x.c and 15)]; length = if (value < 0) 4 else if (value <= 255) 1 else if (value <= 65535) 2 else if (value <= 0xffffff) 3 else 4 }
                    8 -> {
                        value = value2(entry, x.c)
                        when { value <= 255 -> length = 1; value and 0x8000 == 0 -> { value = value or 0x8e8000; length = 3 }; value and 128 == 0 -> { value = value or 0x8f0080; length = 3 }; else -> length = 2 }
                    }
                    9 -> {
                        value = value3(entry, x.c)
                        when { value <= 255 -> length = 1; value <= 65535 -> length = 2; value and 0x800000 == 0 -> { value = value or 0x8e800000.toInt(); length = 4 }; value and 0x8000 == 0 -> { value = value or 0x8f008000.toInt(); length = 4 }; else -> length = 3 }
                    }
                    else -> entry = 0
                }
                if (!roundtrip(entry, x.c) && !(isFromUUseFallback(x.c) && value != 0)) {
                    if (unassigned(source, target, offsets, x, flush, result, true)) continue else break
                }
                if (length <= target.remaining) {
                    for (shift in length - 1 downTo 0) { target.putCharsetByte((value ushr (8 * shift)).toByte()); offsets?.put(x.index) }
                } else {
                    val pending = length - target.remaining
                    for (i in 0 until pending) errorBuffer[i] = (value ushr (8 * (pending - 1 - i))).toByte()
                    errorBufferLength = pending.toByte().toInt(); value = value ushr (8 * pending)
                    val available = target.remaining
                    for (shift in available - 1 downTo 0) { target.putCharsetByte((value ushr (8 * shift)).toByte()); offsets?.put(x.index) }
                    result.value = CharsetCoderResult.OVERFLOW; x.c = 0; break
                }
                x.c = 0
                if (offsets != null) { x.previous = x.index; x.index = x.next }
            }
            if (output == 12 && x.width == 2 && flush && x.pos >= source.limit && x.c == 0) {
                if (target.remaining > 0) {
                    target.putCharsetByte(si[0])
                    if (si.size == 2) {
                        if (target.remaining > 0) target.putCharsetByte(si[1]) else { errorBuffer[0] = si[1]; errorBufferLength = 1; result.value = CharsetCoderResult.OVERFLOW }
                    }
                    offsets?.put(x.previous)
                } else { si.copyInto(errorBuffer); errorBufferLength = si.size; result.value = CharsetCoderResult.OVERFLOW }
                x.width = 1
            }
            fromUChar32 = x.c; fromUnicodeStatus = x.width; source.position = x.pos
        } catch (_: CharsetBufferOverflowException) { result.value = CharsetCoderResult.OVERFLOW }
        return result.value
    }
    private fun singleBMP(source: CharsetCharBuffer, target: BinaryBuffer, offsets: CharsetIntBuffer?, flush: Boolean): CharsetCoderResult {
        val result = Result(); var pos = source.position; var capacity = minOf(target.remaining, source.remaining)
        var c = fromUChar32; var index = if (c == 0) 0 else -1; var last = pos
        val minimum = if (useFallback) 0x800 else 0xc00
        fun trailBMP(): Boolean {
            if (pos < source.limit) {
                val low = source.get(pos).code
                if (low in 0xdc00..0xdfff) { pos++; c = pair(c, low); result.value = CharsetCoderResult.unmappableForLength(2) }
                else result.value = CharsetCoderResult.malformedForLength(1)
            }
            return false
        }
        var loop = true
        if (c != 0 && capacity > 0) loop = trailBMP()
        if (loop) while (capacity > 0) {
            c = source.get(pos++).code
            val value = single(c)
            if (value >= minimum) { target.putCharsetByte(value.toByte()); --capacity; c = 0; continue }
            if (isSurrogate(c)) {
                if (isLead(c)) { if (!trailBMP()) break } else { result.value = CharsetCoderResult.malformedForLength(1); break }
            }
            val length = count(c)
            if (offsets != null) { var n = pos - last - length; while (n-- > 0) offsets.put(index++) }
            last = pos; source.position = pos
            c = unassignedCP(c, source, target, offsets, index, length, flush, result)
            pos = source.position; index += length + pos - last; last = pos
            if (result.value.isError()) break
            capacity = minOf(target.remaining, source.limit - pos)
        }
        if (pos < source.limit && target.remaining == 0) result.value = CharsetCoderResult.OVERFLOW
        if (offsets != null) { var n = pos - last; while (n-- > 0) offsets.put(index++) }
        fromUChar32 = c; source.position = pos
        return result.value
    }
    private fun singleOrDouble(source: CharsetCharBuffer, target: BinaryBuffer, offsets: CharsetIntBuffer?, flush: Boolean, single: Boolean): CharsetCoderResult {
        val result = Result(); val mask = table.unicodeMask.toInt()
        val minimum = if (useFallback) 0x800 else 0xc00
        val x = Cursor(fromUChar32, source.position, if (fromUChar32 == 0) 0 else -1)
        var loop = true
        if (x.c != 0 && target.remaining > 0) {
            if (isLead(x.c)) loop = trail(source, target, mask, x, flush, result, false) else x.read = false
        }
        if (loop) while (!x.read || x.pos < source.limit) {
            if (target.remaining == 0) { result.value = CharsetCoderResult.OVERFLOW; break }
            if (x.read) {
                x.c = source.get(x.pos++).code; ++x.next
                if (isSurrogate(x.c) && (single || mask and 2 == 0)) {
                    if (isLead(x.c)) {
                        val child = x.copy(read = true)
                        loop = trail(source, target, mask, child, flush, result, false); x.take(child)
                        if (child.read) { if (loop) continue else break }
                    } else { result.value = CharsetCoderResult.malformedForLength(1); break }
                }
            } else x.read = true
            val entry = if (single) 0 else stage(x.c)
            val value = if (single) single(x.c) else value2(entry, x.c)
            if (if (single) value < minimum else !roundtrip(entry, x.c) && !(isFromUUseFallback(x.c) && value != 0)) {
                if (unassigned(source, target, null, x, flush, result, false)) continue else break
            }
            if (single || value <= 255) { target.putCharsetByte(value.toByte()); offsets?.put(x.index) }
            else {
                target.putCharsetByte((value ushr 8).toByte())
                // Source checks for two remaining bytes after having emitted the first one.
                if (2 <= target.remaining) { target.putCharsetByte(value.toByte()); offsets?.put(x.index); offsets?.put(x.index) }
                else { offsets?.put(x.index); errorBuffer[0] = value.toByte(); errorBufferLength = 1; result.value = CharsetCoderResult.OVERFLOW; x.c = 0; break }
            }
            x.c = 0; x.index = x.next
        }
        fromUChar32 = x.c; source.position = x.pos
        return result.value
    }
    fun cnvMBCSFromUnicodeWithOffsets(source: CharsetCharBuffer, target: BinaryBuffer, offsets: CharsetIntBuffer?, flush: Boolean) = encodeLoop(source, target, offsets, flush)
    fun fromUChar32(cp: Int, valueOut: IntArray, fallback: Boolean): Int {
        if (cp <= 65535 || table.hasSupplementary()) {
            when (table.outputType.toInt()) {
                0 -> {
                    val t = table.fromUnicodeTable; val raw = table.fromUnicodeChars!!
                    val value = raw[t[t[cp ushr 10].code + ((cp ushr 4) and 63)].code + (cp and 15)].code
                    if (value >= if (fallback) 0x800 else 0xc00) { valueOut[0] = value and 255; return 1 }
                }
                1, 2 -> {
                    val entry = stage(cp)
                    val value = if (table.outputType.toInt() == 1) table.fromUnicodeChars!![16 * (entry and 65535) + (cp and 15)].code else value3(entry, cp)
                    if (roundtrip(entry, cp) || (isFromUUseFallback(fallback, cp) && value != 0)) {
                        valueOut[0] = value; return if (value <= 255) 1 else if (value <= 65535) 2 else 3
                    }
                }
                else -> return -1
            }
        }
        if (table.extIndexes != null) return kotlin.math.abs(MBCSFromUnicodeExtension.simpleMatch(table.extIndexes, cp, valueOut, fallback))
        return 0
    }
    override fun cbFromUWriteSub(source: CharsetCharBuffer, target: BinaryBuffer, offsets: CharsetIntBuffer?): CharsetCoderResult =
        writeSubstitution(source, target, offsets, converter.subChar1)

    fun writeSubstitution(
        source: CharsetCharBuffer, target: BinaryBuffer, offsets: CharsetIntBuffer?, singleByte: Byte,
    ): CharsetCoderResult {
        val sub: ByteArray
        var length: Int
        val useSingle = if (table.extIndexes != null) useSubChar1 else invalidUCharBuffer[0].code <= 255
        if (singleByte != 0.toByte() && useSingle) {
            sub = byteArrayOf(singleByte)
            length = 1
        } else {
            sub = converter.subChar
            length = converter.subCharLength
        }
        useSubChar1 = false
        if (table.outputType.toInt() == 12) {
            val buffer = ByteArray(4); var i = 0
            when (length) {
                1 -> { if (fromUnicodeStatus == 2) { fromUnicodeStatus = 1; buffer[i++] = 0xf }; buffer[i++] = sub[0] }
                2 -> { if (fromUnicodeStatus <= 1) { fromUnicodeStatus = 2; buffer[i++] = 0xe }; buffer[i++] = sub[0]; buffer[i++] = sub[1] }
                else -> throw IllegalArgumentException()
            }
            return fromUWriteBytes(this, buffer, 0, i, target, offsets, source.position)
        }
        return fromUWriteBytes(this, sub, 0, length, target, offsets, source.position)
    }
    private fun siso(out: Boolean): ByteArray = when {
        converter.options and 0x1000 != 0 -> byteArrayOf(0xa, if (out) 0x42 else 0x41)
        converter.options and 0x2000 != 0 -> byteArrayOf(if (out) 0x28 else 0x29)
        converter.options and 0x4000 != 0 -> byteArrayOf(0x1a, if (out) 0x70 else 0x71)
        else -> byteArrayOf(if (out) 0xe else 0xf)
    }
    companion object {
        private fun linear(packed: Long): Int {
            val a = (packed ushr 24).toInt() and 255; val b = (packed ushr 16).toInt() and 255; val c = (packed ushr 8).toInt() and 255; val d = packed.toInt() and 255
            return ((a * 10 + b) * 126 + c) * 10 + d
        }
        private val gbRanges = arrayOf(
            longArrayOf(0x10000,0x10ffff,0x90308130), longArrayOf(0x9fa6,0xd7ff,0x82358f33), longArrayOf(0x452,0x1e3e,0x8130d330), longArrayOf(0x1e40,0x200f,0x8135f438),
            longArrayOf(0xe865,0xf92b,0x8336d030), longArrayOf(0x2643,0x2e80,0x8137a839), longArrayOf(0xfa2a,0xfe2f,0x84309c38), longArrayOf(0x3ce1,0x4055,0x8231d438),
            longArrayOf(0x361b,0x3917,0x8230a633), longArrayOf(0x49b8,0x4c76,0x8234a131), longArrayOf(0x4160,0x4336,0x8232c937), longArrayOf(0x478e,0x4946,0x8233e838),
            longArrayOf(0x44d7,0x464b,0x8233a339), longArrayOf(0xffe6,0xffff,0x8431a234),
        )
    }
}
