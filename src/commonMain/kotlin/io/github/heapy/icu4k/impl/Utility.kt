// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2015, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import io.github.heapy.icu4k.text.UTF16
import io.github.heapy.icu4k.text.UnicodeMatcher

/** Shared ICU string, escaping and append utilities. */
internal object Utility {
    fun arrayEquals(source: Any?, target: Any?): Boolean = when (source) {
        is Array<*> -> target is Array<*> && source.size == target.size &&
            arrayRegionMatches(source, 0, target, 0, source.size)
        is IntArray -> target is IntArray && source.contentEquals(target)
        is ByteArray -> target is ByteArray && source.contentEquals(target)
        is DoubleArray -> target is DoubleArray && source.size == target.size &&
            arrayRegionMatches(source, 0, target, 0, source.size)
        else -> source == target
    }

    private inline fun region(
        size: Int, start: Int, otherSize: Int, other: Int, length: Int, same: (Int, Int) -> Boolean,
    ): Boolean {
        var j = other
        for (i in start until start + length) {
            if (i !in 0 until size || j !in 0 until otherSize) throw IndexOutOfBoundsException()
            if (!same(i, j++)) return false
        }
        return true
    }

    fun arrayRegionMatches(a: Array<*>, start: Int, b: Array<*>, other: Int, length: Int): Boolean =
        region(a.size, start, b.size, other, length) { i, j -> arrayEquals(a[i], b[j]) }

    fun arrayRegionMatches(a: IntArray, start: Int, b: IntArray, other: Int, length: Int): Boolean =
        region(a.size, start, b.size, other, length) { i, j -> a[i] == b[j] }

    fun arrayRegionMatches(a: CharArray, start: Int, b: CharArray, other: Int, length: Int): Boolean =
        region(a.size, start, b.size, other, length) { i, j -> a[i] == b[j] }

    fun arrayRegionMatches(a: DoubleArray, start: Int, b: DoubleArray, other: Int, length: Int): Boolean =
        region(a.size, start, b.size, other, length) { i, j -> a[i] == b[j] }

    fun arrayRegionMatches(a: ByteArray, start: Int, b: ByteArray, other: Int, length: Int): Boolean =
        region(a.size, start, b.size, other, length) { i, j -> a[i] == b[j] }

    fun sameObjects(a: Any?, b: Any?): Boolean = a === b
    fun <T : Comparable<T>> checkCompare(a: T?, b: T?): Int = compareValues(a, b)
    fun checkHash(a: Any?): Int = a?.hashCode() ?: 0

    fun arrayToRLEString(a: IntArray): String = ICUDataRLE.encode(a)
    fun arrayToRLEString(a: ShortArray): String = ICUDataRLE.encode(a)
    fun arrayToRLEString(a: CharArray): String = ICUDataRLE.encode(a)
    fun arrayToRLEString(a: ByteArray): String = ICUDataRLE.encode(a)
    fun RLEStringToIntArray(s: String): IntArray = ICUDataRLE.ints(s)
    fun RLEStringToShortArray(s: String): ShortArray = ICUDataRLE.shorts(s)
    fun RLEStringToCharArray(s: String): CharArray = ICUDataRLE.chars(s)
    fun RLEStringToByteArray(s: String): ByteArray = ICUDataRLE.bytes(s)

    fun <T : Appendable> appendNumber(result: T, number: Int, radix: Int, minDigits: Int): T {
        if(radix<2 || radix>36)throw IllegalArgumentException("Illegal radix $radix")
        var absolute=number
        if(number<0){absolute=-number;appendUtilityNumberPart(result,"-",false)}
        fun append(n: Int, minimum: Int) {
            val digit=n%radix
            if(n>=radix || minimum>1)append(n/radix,minimum-1)
            if(digit<0)throw IndexOutOfBoundsException()
            appendUtilityNumberPart(result,"0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ"[digit].toString(),true)
        }
        append(absolute,minDigits)
        return result
    }
    fun parsePattern(pattern: String, text: io.github.heapy.icu4k.text.Replaceable, initialIndex: Int, limit: Int): Int {
        var patternIndex=0
        var index=initialIndex
        if(pattern.isEmpty())return index
        var wanted=UTF16.charAt(pattern,0)
        while(index<limit) {
            val c=text.char32At(index)
            if(wanted=='~'.code) {
                if(PatternProps.isWhiteSpace(c)){index+=UTF16.getCharCount(c);continue}
                if(++patternIndex==pattern.length)return index
            }else if(c==wanted) {
                val n=UTF16.getCharCount(c);index+=n;patternIndex+=n
                if(patternIndex==pattern.length)return index
            }else return -1
            wanted=UTF16.charAt(pattern,patternIndex)
        }
        return -1
    }
    fun parseChar(id: String, pos: IntArray, ch: Char): Boolean {
        val start = pos[0]
        pos[0] = PatternProps.skipWhiteSpace(id, pos[0])
        if (pos[0] == id.length || io.github.heapy.icu4k.text.transliterationCharAt(id,pos[0]) != ch) { pos[0] = start; return false }
        ++pos[0]
        return true
    }
    fun parseInteger(rule: String, pos: IntArray, limit: Int): Int {
        var count = 0
        var value = 0
        var p = pos[0]
        var radix = 10
        if (rule.regionMatches(p, "0x", 0, 2, true)) { p += 2; radix = 16 }
        else if (p < limit && io.github.heapy.icu4k.text.transliterationCharAt(rule,p) == '0') { ++p; count = 1; radix = 8 }
        while (p < limit) {
            val d = io.github.heapy.icu4k.lang.UCharacter.digit(io.github.heapy.icu4k.text.transliterationCharAt(rule,p++).code, radix)
            if (d < 0) { --p; break }
            ++count
            val v = value * radix + d
            if (v <= value) return 0
            value = v
        }
        if (count > 0) pos[0] = p
        return value
    }
    fun parsePattern(rule: String, initialPos: Int, limit: Int, pattern: String, parsedInts: IntArray?): Int {
        var pos = initialPos
        var count = 0
        val p = IntArray(1)
        for (c in pattern) when(c) {
            ' ' -> {
                if(pos >= limit || !PatternProps.isWhiteSpace(io.github.heapy.icu4k.text.transliterationCharAt(rule,pos++).code)) return -1
                pos = PatternProps.skipWhiteSpace(rule,pos)
            }
            '~' -> pos = PatternProps.skipWhiteSpace(rule,pos)
            '#' -> {
                p[0] = pos
                parsedInts!![count++] = parseInteger(rule,p,limit)
                if(p[0] == pos) return -1
                pos = p[0]
            }
            else -> {
                if(pos >= limit) return -1
                if(io.github.heapy.icu4k.lang.UCharacter.toLowerCase(io.github.heapy.icu4k.text.transliterationCharAt(rule,pos++).code).toChar() != c) return -1
            }
        }
        return pos
    }
    fun parseUnicodeIdentifier(text: String, pos: IntArray): String? {
        val buf = StringBuilder()
        var p = pos[0]
        while(p < text.length) {
            // Character.codePointAt examines a lead surrogate only, unlike UTF16.charAt.
            val first = io.github.heapy.icu4k.text.transliterationCharAt(text,p)
            val cp = if(first.isHighSurrogate() && p+1 < text.length && io.github.heapy.icu4k.text.transliterationCharAt(text,p+1).isLowSurrogate())
                0x10000 + ((first.code-0xd800) shl 10) + io.github.heapy.icu4k.text.transliterationCharAt(text,p+1).code-0xdc00 else first.code
            if(buf.isEmpty()) {
                if(!io.github.heapy.icu4k.lang.UCharacter.isUnicodeIdentifierStart(cp)) return null
            } else if(!io.github.heapy.icu4k.lang.UCharacter.isUnicodeIdentifierPart(cp)) break
            UTF16.append(buf,cp)
            p += UTF16.getCharCount(cp)
        }
        pos[0] = p
        return buf.toString()
    }
    fun quotedIndexOf(text: String, start: Int, limit: Int, chars: String): Int {
        var i = start
        while(i < limit) {
            val c = io.github.heapy.icu4k.text.transliterationCharAt(text,i)
            if(c == '\\') ++i
            else if(c == '\'') { do { ++i } while(i < limit && io.github.heapy.icu4k.text.transliterationCharAt(text,i) != '\'') }
            else if(chars.indexOf(c) >= 0) return i
            ++i
        }
        return -1
    }

    fun appendToRule(rule: StringBuilder, text: String, literal: Boolean, escape: Boolean, quote: StringBuilder) {
        for (c in text) appendToRule(rule, c.code, literal, escape, quote)
    }
    fun appendToRule(rule: StringBuilder, c: Int, literal: Boolean, escape: Boolean, quote: StringBuilder) {
        if (literal || (escape && isUnprintable(c))) {
            if (quote.isNotEmpty()) {
                while (quote.length >= 2 && quote[0] == '\'' && quote[1] == '\'') {
                    rule.append("\\'"); quote.deleteRange(0, 2)
                }
                var trailing = 0
                while (quote.length >= 2 && quote[quote.length - 2] == '\'' && quote[quote.length - 1] == '\'') {
                    quote.setLength(quote.length - 2); ++trailing
                }
                if (quote.isNotEmpty()) { rule.append('\'').append(quote).append('\''); quote.setLength(0) }
                repeat(trailing) { rule.append("\\'") }
            }
            if (c != -1) {
                if (c == 32) { if (rule.isNotEmpty() && rule.last() != ' ') rule.append(' ') }
                else if (!escape || !escapeUnprintable(rule, c)) UTF16.append(rule, c)
            }
        } else if (quote.isEmpty() && (c == 39 || c == 92)) {
            rule.append('\\').append(c.toChar())
        } else if (quote.isNotEmpty() || (c in 0x21..0x7e && c !in 0x30..0x39 && c !in 0x41..0x5a && c !in 0x61..0x7a) || PatternProps.isWhiteSpace(c)) {
            UTF16.append(quote, c)
            if (c == 39) quote.append(c.toChar())
        } else UTF16.append(rule, c)
    }

    /** Source parser advances one UTF-16 unit, including after supplementary digits. */
    fun parseNumber(text: String, pos: IntArray, radix: Int): Int {
        var number = 0
        var p = pos[0]
        while (p < text.length) {
            val first = text[p]
            val cp = if (first.isHighSurrogate() && p + 1 < text.length && text[p + 1].isLowSurrogate())
                0x10000 + ((first.code - 0xd800) shl 10) + text[p + 1].code - 0xdc00 else first.code
            val digit = io.github.heapy.icu4k.lang.UCharacter.digit(cp, radix)
            if (digit < 0) break
            number = radix * number + digit
            if (number < 0) return -1
            ++p
        }
        if (p == pos[0]) return -1
        pos[0] = p
        return number
    }

    fun charSequenceEquals(a: CharSequence?, b: CharSequence?): Boolean {
        if (a === b) return true
        if (a == null || b == null) return false
        if (a.length != b.length) return false
        var i = 0
        while (i < a.length) {
            if (a[i] != b[i]) return false
            i++
        }
        return true
    }
    fun <A : Appendable> appendTo(string: CharSequence, appendable: A): A {
        appendUtilityText(appendable, string)
        return appendable
    }
    const val LINE_SEPARATOR = "\n"

    private fun StringBuilder.appendSourceChar(c: Char) {
        when {
            c == '\n' -> append("\\n")
            c == '\t' -> append("\\t")
            c == '\r' -> append("\\r")
            c < ' ' || c == '"' || c == '\\' -> append('\\').append(c.code.toString(8).padStart(3, '0'))
            c <= '~' -> append(c)
            else -> append("\\u").append(hex(c.code.toLong()))
        }
    }

    fun formatForSource(s: String): String = buildString {
        var i = 0
        while (i < s.length) {
            if (i != 0) append('+').append(LINE_SEPARATOR)
            append("        \"")
            val start = length
            while (i < s.length && length - start < 69) appendSourceChar(s[i++])
            append('"')
        }
    }

    fun format1ForSource(s: String): String = buildString {
        append('"')
        for (c in s) appendSourceChar(c)
        append('"')
    }

    fun hex(s: CharSequence): String = hex(s, 4, ",")
    fun hex(s: CharSequence, width: Int, separator: CharSequence): String =
        hex(s, width, separator, true, StringBuilder()).toString()

    fun <T : Appendable> hex(s: CharSequence, width: Int, separator: CharSequence, useCodePoints: Boolean, result: T): T {
        var i = 0
        while (i < s.length) {
            if (i != 0) appendUtilityNumberPart(result, separator, false)
            val cp = if (useCodePoints) UTF16.charAt(s, i) else s[i].code
            appendUtilityNumberPart(result, hex(cp.toLong(), width), false)
            i += UTF16.getCharCount(cp)
        }
        return result
    }

    fun hex(bytes: ByteArray, start: Int, end: Int, separator: String): String = buildString {
        for (i in start until end) {
            if (i != 0) append(separator)
            append(hex(bytes[i].toLong()))
        }
    }

    fun split(s: String, divider: Char, output: Array<in String>) {
        var from = 0
        var n = 0
        for (i in s.indices) if (s[i] == divider) {
            output[n++] = s.substring(from, i)
            from = i + 1
        }
        output[n++] = s.substring(from)
        while (n < output.size) output[n++] = ""
    }

    fun split(s: String, divider: Char): Array<String> = s.split(divider).toTypedArray()
    fun lookup(source: String, target: Array<out String?>): Int = target.indexOfFirst { it == source }

    fun appendToRule(rule: StringBuilder, matcher: UnicodeMatcher?, escape: Boolean, quote: StringBuilder) {
        if (matcher != null) appendToRule(rule, matcher.toPattern(escape), true, escape, quote)
    }

    fun compareUnsigned(source: Int, target: Int): Int = source.toUInt().compareTo(target.toUInt())
    fun highBit(n: Int): Byte = if (n <= 0) -1 else (31 - n.countLeadingZeroBits()).toByte()
    fun valueOf(source: IntArray): String = buildString(source.size) { for (cp in source) UTF16.append(this, cp) }
    fun repeat(s: String, count: Int): String = if (count <= 0) "" else s.repeat(count)

    // Match Java's default (ASCII) whitespace class and discard trailing empty fields.
    private val whitespace = Regex("[ \\t\\n\\u000B\\f\\r]+")
    private fun List<String>.trimTrailingFields(): List<String> = if (size == 1) this else dropLastWhile { it.isEmpty() }

    fun splitString(src: String, target: String): Array<String> = when {
        src.isEmpty() -> arrayOf("")
        target.isEmpty() -> Array(src.length) { src[it].toString() }
        else -> src.split(target).trimTrailingFields().toTypedArray()
    }

    fun splitWhitespace(src: String): Array<String> = src.split(whitespace).trimTrailingFields().toTypedArray()

    fun fromHex(string: String, minLength: Int, separator: String?): String =
        fromHex(string, minLength, separator?.let { Regex(it) } ?: whitespace)

    fun fromHex(string: String, minLength: Int, separator: Regex): String = buildString {
        for (part in string.split(separator).trimTrailingFields()) {
            require(part.length >= minLength) { "code point too short: $part" }
            UTF16.append(this, part.toInt(16))
        }
    }

    fun addExact(x: Int, y: Int): Int {
        val sum = x + y
        if (((x xor sum) and (y xor sum)) < 0) throw ArithmeticException("integer overflow")
        return sum
    }

    fun charSequenceHashCode(value: CharSequence): Int {
        var hash = 0
        for (c in value) hash = hash * 31 + c.code
        return hash
    }

    fun joinStrings(delimiter: CharSequence, elements: Iterable<CharSequence?>): String =
        elements.asSequence().filterNotNull().joinToString(delimiter)

    fun escape(source: String): String = buildString {
        var i = 0
        while (i < source.length) {
            val c = UTF16.charAt(source, i)
            i += UTF16.getCharCount(c)
            if (c in 0x20..0x7f) {
                if (c == '\\'.code) append("\\\\") else append(c.toChar())
            } else {
                append(if (c <= 0xffff) "\\u" else "\\U")
                append(hex(c.toLong(), if (c <= 0xffff) 4 else 8))
            }
        }
    }
    fun hex(ch: Long): String = hex(ch, 4)
    fun hex(number: Long, places: Int): String {
        if (number == Long.MIN_VALUE) return "-8000000000000000"
        val negative = number < 0
        val value = if (negative) -number else number
        var result = value.toString(16).uppercase()
        if (result.length < places) {
            if (places > 16) throw IndexOutOfBoundsException("Hex padding width: $places")
            result = "0000000000000000".substring(result.length, places) + result
        }
        return if (negative) "-$result" else result
    }
    fun isUnprintable(c: Int): Boolean = c !in 0x20..0x7e
    fun shouldAlwaysBeEscaped(c: Int): Boolean = when {
        c < 0x20 -> true
        c <= 0x7e -> false
        c <= 0x9f -> true
        c < 0xd800 -> false
        c <= 0xdfff || c in 0xfdd0..0xfdef || c and 0xfffe == 0xfffe -> true
        else -> c > 0x10ffff
    }
    fun <T : Appendable> escape(result: T, c: Int): T {
        result.append('\\').append(if (c and -65536 != 0) 'U' else 'u')
        for (shift in (if (c and -65536 != 0) 28 else 12) downTo 0 step 4) result.append("0123456789ABCDEF"[(c shr shift) and 15])
        return result
    }
    fun escapeUnprintable(result: Appendable, c: Int): Boolean {
        if (!isUnprintable(c)) return false
        escape(result, c)
        return true
    }

    fun unescapeAndLengthAt(s: CharSequence, offset: Int): Int = unescapeAndLengthAt(s, offset, s.length)
    private fun unescapeAndLengthAt(s: CharSequence, initialOffset: Int, length: Int): Int {
        var offset = initialOffset
        var result = 0
        var n = 0
        var minDig = 0
        var maxDig = 0
        var bitsPerDigit = 4
        var braces = false
        if (offset < 0 || offset >= length) return -1
        val start = offset
        var c = s[offset++].code
        when (c) {
            'u'.code -> { minDig = 4; maxDig = 4 }
            'U'.code -> { minDig = 8; maxDig = 8 }
            'x'.code -> {
                minDig = 1
                if (offset < length && s[offset] == '{') { ++offset; braces = true; maxDig = 8 }
                else maxDig = 2
            }
            else -> {
                val digit = digit8(c)
                if (digit >= 0) { minDig = 1; maxDig = 3; n = 1; bitsPerDigit = 3; result = digit }
            }
        }
        if (minDig != 0) {
            while (offset < length && n < maxDig) {
                c = s[offset].code
                val digit = if (bitsPerDigit == 3) digit8(c) else digit16(c)
                if (digit < 0) break
                result = (result shl bitsPerDigit) or digit
                ++offset; ++n
            }
            if (n < minDig) return -1
            if (braces) { if (c != '}'.code) return -1; ++offset }
            if (result < 0 || result >= 0x110000) return -1
            if (offset < length && result in 0xd800..0xdbff) {
                var ahead = offset + 1
                c = s[offset].code
                if (c == '\\'.code && ahead < length) {
                    val decoded = unescapeAndLengthAt(s, ahead, minOf(ahead + 11, length))
                    if (decoded >= 0) { c = decoded shr 8; ahead += decoded and 255 }
                }
                if (c in 0xdc00..0xdfff) { offset = ahead; result = toCodePoint(result, c) }
            }
            return (result shl 8) or (offset - start)
        }
        for (i in unescapeMap.indices step 2) {
            if (c == unescapeMap[i]) return (unescapeMap[i + 1] shl 8) or (offset - start)
            if (c < unescapeMap[i]) break
        }
        if (c == 'c'.code && offset < length) {
            c = s[offset].code
            if (c in 0xd800..0xdbff && offset + 1 < s.length && s[offset + 1].code in 0xdc00..0xdfff) c = toCodePoint(c, s[offset + 1].code)
            return ((c and 31) shl 8) or (offset + (if (c > 0xffff) 2 else 1) - start)
        }
        if (c in 0xd800..0xdbff && offset < length && s[offset].code in 0xdc00..0xdfff) c = toCodePoint(c, s[offset++].code)
        return (c shl 8) or (offset - start)
    }
    fun cpFromCodePointAndLength(value: Int): Int = value shr 8
    fun lengthFromCodePointAndLength(value: Int): Int = value and 255
    fun unescape(s: CharSequence): String = decode(s, false)
    fun unescapeLeniently(s: CharSequence): String = decode(s, true)
    private fun decode(s: CharSequence, lenient: Boolean): String {
        var buffer: StringBuilder? = null
        var i = 0
        while (i < s.length) {
            val c = s[i++]
            if (c == '\\') {
                if (buffer == null) buffer = StringBuilder(s.length).append(s, 0, i - 1)
                val decoded = unescapeAndLengthAt(s, i)
                if (decoded < 0) {
                    if (!lenient) throw IllegalArgumentException("Invalid escape sequence " + s.subSequence(i - 1, minOf(i + 9, s.length)))
                    buffer.append(c)
                } else {
                    buffer.append(UTF16.valueOf(decoded shr 8))
                    i += decoded and 255
                }
            } else buffer?.append(c)
        }
        return buffer?.toString() ?: s.toString()
    }
    private fun toCodePoint(lead: Int, trail: Int): Int = ((lead - 0xd800) shl 10) + trail - 0xdc00 + 0x10000
    private fun digit8(c: Int): Int = if (c in 48..55) c - 48 else -1
    private fun digit16(c: Int): Int = when (c) { in 48..57 -> c - 48; in 65..70 -> c - 55; in 97..102 -> c - 87; else -> -1 }
    private val unescapeMap = intArrayOf(97, 7, 98, 8, 101, 27, 102, 12, 110, 10, 114, 13, 116, 9, 118, 11)
}

internal expect fun appendUtilityText(appendable: Appendable, string: CharSequence)

internal expect fun appendUtilityNumberPart(appendable: Appendable, text: CharSequence, character: Boolean)
