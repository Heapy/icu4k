// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2016, International Business Machines Corporation and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.lang

import io.github.heapy.icu4k.impl.IllegalIcuArgumentException
import io.github.heapy.icu4k.impl.UPropertyAliases
import io.github.heapy.icu4k.impl.CaseMapImpl
import io.github.heapy.icu4k.impl.UCaseProps
import io.github.heapy.icu4k.impl.UCharacterProperty
import io.github.heapy.icu4k.impl.UBiDiProps
import io.github.heapy.icu4k.text.UTF16
import io.github.heapy.icu4k.text.BreakIterator
import io.github.heapy.icu4k.text.CaseMap
import io.github.heapy.icu4k.util.ULocale
import io.github.heapy.icu4k.util.VersionInfo
import io.github.heapy.icu4k.util.RangeValueIterator
import io.github.heapy.icu4k.impl.Trie2
import io.github.heapy.icu4k.impl.number.javaCompatibleDoubleString

/**
 * Unicode character operations backed by pinned ICU data on every target.
 * Category/numeric/bidi operations, simple case mappings and full case folding
 * and locale-sensitive string casing use the common case-mapping engine.
 * Remaining API coverage is tracked in the porting notes.
 */
class UCharacter private constructor() {
    interface JoiningType {
        companion object {
            const val NON_JOINING = 0
            const val JOIN_CAUSING = 1
            const val DUAL_JOINING = 2
            const val LEFT_JOINING = 3
            const val RIGHT_JOINING = 4
            const val TRANSPARENT = 5
            @Deprecated("Use property maximum") const val COUNT = 6
        }
    }
    interface BidiPairedBracketType {
        companion object {
            const val NONE = 0
            const val OPEN = 1
            const val CLOSE = 2
            @Deprecated("Use property maximum") const val COUNT = 3
        }
    }
    interface NumericType {
        companion object {
            const val NONE = 0
            const val DECIMAL = 1
            const val DIGIT = 2
            const val NUMERIC = 3
            @Deprecated("Use property maximum") const val COUNT = 4
        }
    }
    interface HangulSyllableType {
        companion object {
            const val NOT_APPLICABLE = 0
            const val LEADING_JAMO = 1
            const val VOWEL_JAMO = 2
            const val TRAILING_JAMO = 3
            const val LV_SYLLABLE = 4
            const val LVT_SYLLABLE = 5
            @Deprecated("Use property maximum") const val COUNT = 6
        }
    }
    enum class IdentifierStatus { RESTRICTED, ALLOWED }
    enum class IdentifierType { NOT_CHARACTER, DEPRECATED, DEFAULT_IGNORABLE, NOT_NFKC, NOT_XID, EXCLUSION, OBSOLETE, TECHNICAL, UNCOMMON_USE, LIMITED_USE, INCLUSION, RECOMMENDED }
    private class UCharacterTypeIterator : RangeValueIterator {
        private var iterator=typeRanges()
        override fun next(element: RangeValueIterator.Element): Boolean {
            if(!iterator.hasNext())return false
            val range=iterator.next()
            if(range.leadSurrogate)return false
            element.start=range.startCodePoint;element.limit=range.endCodePoint+1;element.value=range.value
            return true
        }
        override fun reset() { iterator=typeRanges() }
        private fun typeRanges(): Iterator<Trie2.Range> = UCharacterProperty.INSTANCE.m_trie_.iterator(Trie2.ValueMapper {it and UCharacterProperty.TYPE_MASK})
    }
    companion object {
        fun getTypeIterator(): RangeValueIterator = UCharacterTypeIterator()
        fun hasIdentifierType(c: Int, type: IdentifierType): Boolean = UCharacterProperty.INSTANCE.hasIDType(c, type.ordinal)
        fun getIdentifierTypes(c: Int, types: MutableSet<IdentifierType>): Int = UCharacterProperty.INSTANCE.getIDTypes(c, types)

        fun getPropertyName(property: Int, nameChoice: Int): String? = UPropertyAliases.INSTANCE.getPropertyName(property, nameChoice)
        fun getPropertyEnum(propertyAlias: CharSequence): Int {
            val value = UPropertyAliases.INSTANCE.getPropertyEnum(propertyAlias)
            if (value == -1) throw IllegalIcuArgumentException("Invalid name: $propertyAlias")
            return value
        }
        fun getPropertyValueName(property: Int, value: Int, nameChoice: Int): String? {
            // Combining classes are unsigned bytes, including values with no UCD alias.
            if ((property == UProperty.CANONICAL_COMBINING_CLASS || property == UProperty.LEAD_CANONICAL_COMBINING_CLASS || property == UProperty.TRAIL_CANONICAL_COMBINING_CLASS)
                && value in 0..255 && nameChoice >= 0 && nameChoice < UProperty.NameChoice.COUNT) {
                try { return UPropertyAliases.INSTANCE.getPropertyValueName(property, value, nameChoice) }
                catch (_: IllegalArgumentException) { return null }
            }
            return UPropertyAliases.INSTANCE.getPropertyValueName(property, value, nameChoice)
        }
        fun getPropertyValueEnum(property: Int, valueAlias: CharSequence): Int {
            val value = UPropertyAliases.INSTANCE.getPropertyValueEnum(property, valueAlias)
            if (value == -1) throw IllegalIcuArgumentException("Invalid name: $valueAlias")
            return value
        }
        fun getPropertyValueEnumNoThrow(property: Int, valueAlias: CharSequence): Int = UPropertyAliases.INSTANCE.getPropertyValueEnumNoThrow(property, valueAlias)

        const val UNASSIGNED: Byte = UCharacterEnums.ECharacterCategory.UNASSIGNED
        const val GENERAL_OTHER_TYPES: Byte = UCharacterEnums.ECharacterCategory.GENERAL_OTHER_TYPES
        const val UPPERCASE_LETTER: Byte = UCharacterEnums.ECharacterCategory.UPPERCASE_LETTER
        const val LOWERCASE_LETTER: Byte = UCharacterEnums.ECharacterCategory.LOWERCASE_LETTER
        const val TITLECASE_LETTER: Byte = UCharacterEnums.ECharacterCategory.TITLECASE_LETTER
        const val MODIFIER_LETTER: Byte = UCharacterEnums.ECharacterCategory.MODIFIER_LETTER
        const val OTHER_LETTER: Byte = UCharacterEnums.ECharacterCategory.OTHER_LETTER
        const val NON_SPACING_MARK: Byte = UCharacterEnums.ECharacterCategory.NON_SPACING_MARK
        const val ENCLOSING_MARK: Byte = UCharacterEnums.ECharacterCategory.ENCLOSING_MARK
        const val COMBINING_SPACING_MARK: Byte = UCharacterEnums.ECharacterCategory.COMBINING_SPACING_MARK
        const val DECIMAL_DIGIT_NUMBER: Byte = UCharacterEnums.ECharacterCategory.DECIMAL_DIGIT_NUMBER
        const val LETTER_NUMBER: Byte = UCharacterEnums.ECharacterCategory.LETTER_NUMBER
        const val OTHER_NUMBER: Byte = UCharacterEnums.ECharacterCategory.OTHER_NUMBER
        const val SPACE_SEPARATOR: Byte = UCharacterEnums.ECharacterCategory.SPACE_SEPARATOR
        const val LINE_SEPARATOR: Byte = UCharacterEnums.ECharacterCategory.LINE_SEPARATOR
        const val PARAGRAPH_SEPARATOR: Byte = UCharacterEnums.ECharacterCategory.PARAGRAPH_SEPARATOR
        const val CONTROL: Byte = UCharacterEnums.ECharacterCategory.CONTROL
        const val FORMAT: Byte = UCharacterEnums.ECharacterCategory.FORMAT
        const val PRIVATE_USE: Byte = UCharacterEnums.ECharacterCategory.PRIVATE_USE
        const val SURROGATE: Byte = UCharacterEnums.ECharacterCategory.SURROGATE
        const val DASH_PUNCTUATION: Byte = UCharacterEnums.ECharacterCategory.DASH_PUNCTUATION
        const val START_PUNCTUATION: Byte = UCharacterEnums.ECharacterCategory.START_PUNCTUATION
        const val END_PUNCTUATION: Byte = UCharacterEnums.ECharacterCategory.END_PUNCTUATION
        const val CONNECTOR_PUNCTUATION: Byte = UCharacterEnums.ECharacterCategory.CONNECTOR_PUNCTUATION
        const val OTHER_PUNCTUATION: Byte = UCharacterEnums.ECharacterCategory.OTHER_PUNCTUATION
        const val MATH_SYMBOL: Byte = UCharacterEnums.ECharacterCategory.MATH_SYMBOL
        const val CURRENCY_SYMBOL: Byte = UCharacterEnums.ECharacterCategory.CURRENCY_SYMBOL
        const val MODIFIER_SYMBOL: Byte = UCharacterEnums.ECharacterCategory.MODIFIER_SYMBOL
        const val OTHER_SYMBOL: Byte = UCharacterEnums.ECharacterCategory.OTHER_SYMBOL
        const val INITIAL_PUNCTUATION: Byte = UCharacterEnums.ECharacterCategory.INITIAL_PUNCTUATION
        const val INITIAL_QUOTE_PUNCTUATION: Byte = UCharacterEnums.ECharacterCategory.INITIAL_QUOTE_PUNCTUATION
        const val FINAL_PUNCTUATION: Byte = UCharacterEnums.ECharacterCategory.FINAL_PUNCTUATION
        const val FINAL_QUOTE_PUNCTUATION: Byte = UCharacterEnums.ECharacterCategory.FINAL_QUOTE_PUNCTUATION
        const val CHAR_CATEGORY_COUNT: Byte = UCharacterEnums.ECharacterCategory.CHAR_CATEGORY_COUNT
        const val LEFT_TO_RIGHT: Int = UCharacterEnums.ECharacterDirection.LEFT_TO_RIGHT
        const val DIRECTIONALITY_LEFT_TO_RIGHT: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_LEFT_TO_RIGHT
        const val RIGHT_TO_LEFT: Int = UCharacterEnums.ECharacterDirection.RIGHT_TO_LEFT
        const val DIRECTIONALITY_RIGHT_TO_LEFT: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_RIGHT_TO_LEFT
        const val EUROPEAN_NUMBER: Int = UCharacterEnums.ECharacterDirection.EUROPEAN_NUMBER
        const val DIRECTIONALITY_EUROPEAN_NUMBER: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_EUROPEAN_NUMBER
        const val EUROPEAN_NUMBER_SEPARATOR: Int = UCharacterEnums.ECharacterDirection.EUROPEAN_NUMBER_SEPARATOR
        const val DIRECTIONALITY_EUROPEAN_NUMBER_SEPARATOR: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_EUROPEAN_NUMBER_SEPARATOR
        const val EUROPEAN_NUMBER_TERMINATOR: Int = UCharacterEnums.ECharacterDirection.EUROPEAN_NUMBER_TERMINATOR
        const val DIRECTIONALITY_EUROPEAN_NUMBER_TERMINATOR: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_EUROPEAN_NUMBER_TERMINATOR
        const val ARABIC_NUMBER: Int = UCharacterEnums.ECharacterDirection.ARABIC_NUMBER
        const val DIRECTIONALITY_ARABIC_NUMBER: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_ARABIC_NUMBER
        const val COMMON_NUMBER_SEPARATOR: Int = UCharacterEnums.ECharacterDirection.COMMON_NUMBER_SEPARATOR
        const val DIRECTIONALITY_COMMON_NUMBER_SEPARATOR: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_COMMON_NUMBER_SEPARATOR
        const val BLOCK_SEPARATOR: Int = UCharacterEnums.ECharacterDirection.BLOCK_SEPARATOR
        const val DIRECTIONALITY_PARAGRAPH_SEPARATOR: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_PARAGRAPH_SEPARATOR
        const val SEGMENT_SEPARATOR: Int = UCharacterEnums.ECharacterDirection.SEGMENT_SEPARATOR
        const val DIRECTIONALITY_SEGMENT_SEPARATOR: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_SEGMENT_SEPARATOR
        const val WHITE_SPACE_NEUTRAL: Int = UCharacterEnums.ECharacterDirection.WHITE_SPACE_NEUTRAL
        const val DIRECTIONALITY_WHITESPACE: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_WHITESPACE
        const val OTHER_NEUTRAL: Int = UCharacterEnums.ECharacterDirection.OTHER_NEUTRAL
        const val DIRECTIONALITY_OTHER_NEUTRALS: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_OTHER_NEUTRALS
        const val LEFT_TO_RIGHT_EMBEDDING: Int = UCharacterEnums.ECharacterDirection.LEFT_TO_RIGHT_EMBEDDING
        const val DIRECTIONALITY_LEFT_TO_RIGHT_EMBEDDING: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_LEFT_TO_RIGHT_EMBEDDING
        const val LEFT_TO_RIGHT_OVERRIDE: Int = UCharacterEnums.ECharacterDirection.LEFT_TO_RIGHT_OVERRIDE
        const val DIRECTIONALITY_LEFT_TO_RIGHT_OVERRIDE: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_LEFT_TO_RIGHT_OVERRIDE
        const val RIGHT_TO_LEFT_ARABIC: Int = UCharacterEnums.ECharacterDirection.RIGHT_TO_LEFT_ARABIC
        const val DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC
        const val RIGHT_TO_LEFT_EMBEDDING: Int = UCharacterEnums.ECharacterDirection.RIGHT_TO_LEFT_EMBEDDING
        const val DIRECTIONALITY_RIGHT_TO_LEFT_EMBEDDING: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_RIGHT_TO_LEFT_EMBEDDING
        const val RIGHT_TO_LEFT_OVERRIDE: Int = UCharacterEnums.ECharacterDirection.RIGHT_TO_LEFT_OVERRIDE
        const val DIRECTIONALITY_RIGHT_TO_LEFT_OVERRIDE: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_RIGHT_TO_LEFT_OVERRIDE
        const val POP_DIRECTIONAL_FORMAT: Int = UCharacterEnums.ECharacterDirection.POP_DIRECTIONAL_FORMAT
        const val DIRECTIONALITY_POP_DIRECTIONAL_FORMAT: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_POP_DIRECTIONAL_FORMAT
        const val DIR_NON_SPACING_MARK: Int = UCharacterEnums.ECharacterDirection.DIR_NON_SPACING_MARK
        const val DIRECTIONALITY_NONSPACING_MARK: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_NONSPACING_MARK
        const val BOUNDARY_NEUTRAL: Int = UCharacterEnums.ECharacterDirection.BOUNDARY_NEUTRAL
        const val DIRECTIONALITY_BOUNDARY_NEUTRAL: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_BOUNDARY_NEUTRAL
        const val FIRST_STRONG_ISOLATE: Byte = UCharacterEnums.ECharacterDirection.FIRST_STRONG_ISOLATE
        const val LEFT_TO_RIGHT_ISOLATE: Byte = UCharacterEnums.ECharacterDirection.LEFT_TO_RIGHT_ISOLATE
        const val RIGHT_TO_LEFT_ISOLATE: Byte = UCharacterEnums.ECharacterDirection.RIGHT_TO_LEFT_ISOLATE
        const val POP_DIRECTIONAL_ISOLATE: Byte = UCharacterEnums.ECharacterDirection.POP_DIRECTIONAL_ISOLATE
        const val CHAR_DIRECTION_COUNT: Int = UCharacterEnums.ECharacterDirection.CHAR_DIRECTION_COUNT
        const val DIRECTIONALITY_UNDEFINED: Byte = UCharacterEnums.ECharacterDirection.DIRECTIONALITY_UNDEFINED

        const val MIN_VALUE = 0
        const val MAX_VALUE = 0x10ffff
        const val SUPPLEMENTARY_MIN_VALUE = 0x10000
        const val REPLACEMENT_CHAR = 0xfffd
        const val NO_NUMERIC_VALUE = UCharacterProperty.NO_NUMERIC_VALUE
        const val MIN_RADIX = 2
        const val MAX_RADIX = 36

        const val MIN_HIGH_SURROGATE = '\ud800'
        const val MAX_HIGH_SURROGATE = '\udbff'
        const val MIN_LOW_SURROGATE = '\udc00'
        const val MAX_LOW_SURROGATE = '\udfff'
        const val MIN_SURROGATE = MIN_HIGH_SURROGATE
        const val MAX_SURROGATE = MAX_LOW_SURROGATE
        const val MIN_SUPPLEMENTARY_CODE_POINT = SUPPLEMENTARY_MIN_VALUE
        const val MAX_CODE_POINT = MAX_VALUE
        const val MIN_CODE_POINT = MIN_VALUE

        private val codePoints = UnicodeCodePoints(false)
        private val scalarValues = UnicodeCodePoints(true)
        fun allCodePoints(): IterableOfInt = codePoints
        fun allScalarValues(): IterableOfInt = scalarValues
        fun allCodePointsStream(): Sequence<Int> = codePoints.asSequence()
        fun allScalarValuesStream(): Sequence<Int> = scalarValues.asSequence()
        fun isValidCodePoint(cp: Int): Boolean = cp in MIN_CODE_POINT..MAX_CODE_POINT
        fun isScalarValue(cp: Int): Boolean = isValidCodePoint(cp) && cp !in 0xd800..0xdfff
        fun isNoncharacter(cp: Int): Boolean = cp in 0xfdd0..MAX_CODE_POINT && (cp <= 0xfdef || cp and 0xfffe == 0xfffe)
        fun isHighSurrogate(codePoint: Int): Boolean = UTF16.isLeadSurrogate(codePoint)
        fun isLowSurrogate(codePoint: Int): Boolean = UTF16.isTrailSurrogate(codePoint)
        fun isSurrogatePair(high: Int, low: Int): Boolean = isHighSurrogate(high) && isLowSurrogate(low)
        fun charCount(cp: Int): Int = if (cp >= MIN_SUPPLEMENTARY_CODE_POINT) 2 else 1
        fun toCodePoint(high: Int, low: Int): Int = ((high - 0xd800) shl 10) + low - 0xdc00 + 0x10000

        fun getCodePoint(lead: Int, trail: Int): Int {
            require(isSurrogatePair(lead, trail)) { "Not a valid surrogate pair" }
            return toCodePoint(lead, trail)
        }

        fun getCodePoint(char16: Char): Int {
            require(isLegal(char16.code)) { "Illegal codepoint" }
            return char16.code
        }

        fun codePointAt(seq: CharSequence, index: Int): Int {
            if (index !in seq.indices) throw IndexOutOfBoundsException()
            return forward(index, seq.length) { seq[it].code }
        }

        fun codePointAt(text: CharArray, index: Int): Int = codePointAt(text, index, text.size)
        fun codePointAt(text: CharArray, index: Int, limit: Int): Int {
            if (index < 0 || index >= limit || limit > text.size) throw IndexOutOfBoundsException()
            return forward(index, limit) { text[it].code }
        }

        // Unlike UTF16.charAt, these operations never look behind a forward cursor or ahead of a backward cursor.
        private inline fun forward(index: Int, limit: Int, at: (Int) -> Int): Int {
            val first = at(index)
            if (isHighSurrogate(first) && index + 1 < limit) {
                val second = at(index + 1)
                if (isLowSurrogate(second)) return toCodePoint(first, second)
            }
            return first
        }

        fun codePointBefore(seq: CharSequence, index: Int): Int {
            if (index <= 0 || index > seq.length) throw IndexOutOfBoundsException()
            return backward(index, 0) { seq[it].code }
        }

        fun codePointBefore(text: CharArray, index: Int): Int = codePointBefore(text, index, 0)
        fun codePointBefore(text: CharArray, index: Int, limit: Int): Int {
            if (limit < 0 || index <= limit || index > text.size) throw IndexOutOfBoundsException()
            return backward(index, limit) { text[it].code }
        }

        private inline fun backward(index: Int, start: Int, at: (Int) -> Int): Int {
            val last = at(index - 1)
            if (isLowSurrogate(last) && index - 1 > start) {
                val first = at(index - 2)
                if (isHighSurrogate(first)) return toCodePoint(first, last)
            }
            return last
        }

        fun toChars(cp: Int, dst: CharArray, dstIndex: Int): Int {
            require(isValidCodePoint(cp)) { "Not a valid Unicode code point: 0x${cp.toUInt().toString(16).uppercase()}" }
            val width = charCount(cp)
            if (dstIndex < 0 || dstIndex > dst.size - width) throw IndexOutOfBoundsException()
            if (width == 1) dst[dstIndex] = cp.toChar() else {
                dst[dstIndex] = UTF16.getLeadSurrogate(cp)
                dst[dstIndex + 1] = UTF16.getTrailSurrogate(cp)
            }
            return width
        }

        fun toChars(cp: Int): CharArray = CharArray(charCount(cp)).also { toChars(cp, it, 0) }

        fun codePointCount(text: CharSequence, start: Int, limit: Int): Int {
            if (start < 0 || limit < start || limit > text.length) throw IndexOutOfBoundsException(
                "start ($start) or limit ($limit) invalid or out of range 0, ${text.length}"
            )
            var count = 0
            var i = start
            while (i < limit) {
                i += charCount(forward(i, limit) { text[it].code })
                count++
            }
            return count
        }

        fun codePointCount(text: CharArray, start: Int, limit: Int): Int = UTF16.countCodePoint(text, start, limit)
        fun offsetByCodePoints(text: CharSequence, index: Int, codePointOffset: Int): Int =
            UTF16.moveCodePointOffset(text, index, codePointOffset)

        fun offsetByCodePoints(text: CharArray, start: Int, count: Int, index: Int, codePointOffset: Int): Int {
            if (start < 0 || count < 0 || start > text.size - count || index !in start..start + count) {
                throw IndexOutOfBoundsException("index ( $index) out of range $start, ${start + count} in array 0, ${text.size}")
            }
            return start + UTF16.moveCodePointOffset(text, start, start + count, index - start, codePointOffset)
        }

        fun forDigit(digit: Int, radix: Int): Char = when {
            radix !in MIN_RADIX..MAX_RADIX || digit !in 0 until radix -> '\u0000'
            digit < 10 -> '0' + digit
            else -> 'a' + (digit - 10)
        }

        // ICU4J casts to char before consulting java.lang.Character. JDK 25 uses Unicode 16.
        private fun javaIdentifierType(cp: Int): Int {
            val ch = cp and 0xffff
            return if (ch >= 0x80 && getAge(ch).major > 16) 0 else getType(ch)
        }

        private fun isJavaStartCategory(type: Int): Boolean = type in 1..5 || type == LETTER_NUMBER.toInt() ||
            type == CONNECTOR_PUNCTUATION.toInt() || type == CURRENCY_SYMBOL.toInt()

        fun isJavaIdentifierStart(cp: Int): Boolean = isJavaStartCategory(javaIdentifierType(cp))
        fun isJavaIdentifierPart(cp: Int): Boolean {
            val type = javaIdentifierType(cp)
            return isJavaStartCategory(type) || type == NON_SPACING_MARK.toInt() ||
                type == COMBINING_SPACING_MARK.toInt() || type == DECIMAL_DIGIT_NUMBER.toInt() ||
                isIdentifierIgnorable(cp and 0xffff)
        }

        @Deprecated("Use isJavaIdentifierStart") fun isJavaLetter(cp: Int): Boolean = isJavaIdentifierStart(cp)
        @Deprecated("Use isJavaIdentifierPart") fun isJavaLetterOrDigit(cp: Int): Boolean = isJavaIdentifierPart(cp)

        fun digit(ch: Int): Int = UCharacterProperty.INSTANCE.digit(ch)
        fun digit(ch: Int, radix: Int): Int {
            if (radix !in MIN_RADIX..MAX_RADIX) return -1
            var value = digit(ch)
            if (value < 0) value = UCharacterProperty.getEuropeanDigit(ch)
            return if (value < radix) value else -1
        }
        const val FOLD_CASE_DEFAULT = 0
        const val FOLD_CASE_EXCLUDE_SPECIAL_I = 1
        const val TITLECASE_NO_LOWERCASE = 0x100
        const val TITLECASE_NO_BREAK_ADJUSTMENT = 0x200
        fun toLowerCase(str: String?): String = toLowerCase(ULocale.getDefault(), str)
        fun toUpperCase(str: String?): String = toUpperCase(ULocale.getDefault(), str)
        fun toLowerCase(locale: ULocale?, str: String?): String = CaseMap.toLower().apply(locale, str)
        fun toUpperCase(locale: ULocale?, str: String?): String = CaseMap.toUpper().apply(locale, str)
        fun toTitleCase(str: String?, breakiter: BreakIterator?): String = toTitleCase(ULocale.getDefault(), str, breakiter, 0)
        fun toTitleCase(locale: ULocale?, str: String?, titleIter: BreakIterator?): String = toTitleCase(locale, str, titleIter, 0)
        fun toTitleCase(locale: ULocale?, str: String?, titleIter: BreakIterator?, options: Int): String =
            CaseMap.Title.withOptions(options).applyToString(locale, titleIter, str)
        fun toLowerCase(ch: Int): Int = UCaseProps.INSTANCE.tolower(ch)
        fun toUpperCase(ch: Int): Int = UCaseProps.INSTANCE.toupper(ch)
        fun toTitleCase(ch: Int): Int = UCaseProps.INSTANCE.totitle(ch)
        fun hasBinaryProperty(ch: Int, property: Int): Boolean = UCharacterProperty.INSTANCE.hasBinaryProperty(ch, property)
        fun hasBinaryProperty(s: CharSequence, property: Int): Boolean {
            if (s.length == 1) return hasBinaryProperty(s[0].code, property)
            if (s.length == 2) {
                val c = UTF16.charAt(s, 0)
                if (c > 0xffff) return hasBinaryProperty(c, property)
            }
            return property in UProperty.BASIC_EMOJI..UProperty.RGI_EMOJI && io.github.heapy.icu4k.impl.EmojiProps.INSTANCE.hasBinaryProperty(s, property)
        }
        fun isUAlphabetic(ch: Int): Boolean = hasBinaryProperty(ch, UProperty.ALPHABETIC)
        fun isULowercase(ch: Int): Boolean = hasBinaryProperty(ch, UProperty.LOWERCASE)
        fun isUUppercase(ch: Int): Boolean = hasBinaryProperty(ch, UProperty.UPPERCASE)
        fun isUWhiteSpace(ch: Int): Boolean = hasBinaryProperty(ch, UProperty.WHITE_SPACE)
        fun getNameIterator(): io.github.heapy.icu4k.util.ValueIterator = UCharacterNameIterator(io.github.heapy.icu4k.impl.UCharacterName.INSTANCE, io.github.heapy.icu4k.impl.UCharacterNameChoice.UNICODE_CHAR_NAME)
        fun getExtendedNameIterator(): io.github.heapy.icu4k.util.ValueIterator = UCharacterNameIterator(io.github.heapy.icu4k.impl.UCharacterName.INSTANCE, io.github.heapy.icu4k.impl.UCharacterNameChoice.EXTENDED_CHAR_NAME)
        @Deprecated("Unicode_1_Name has no values")
        fun getName1_0Iterator(): io.github.heapy.icu4k.util.ValueIterator = object : io.github.heapy.icu4k.util.ValueIterator {
            override fun next(element: io.github.heapy.icu4k.util.ValueIterator.Element): Boolean = false
            override fun reset() { }
            override fun setRange(start: Int, limit: Int) { }
        }
        fun getCharFromName(name: String?): Int = io.github.heapy.icu4k.impl.UCharacterName.INSTANCE.getCharFromName(io.github.heapy.icu4k.impl.UCharacterNameChoice.UNICODE_CHAR_NAME, name)
        fun getCharFromExtendedName(name: String?): Int = io.github.heapy.icu4k.impl.UCharacterName.INSTANCE.getCharFromName(io.github.heapy.icu4k.impl.UCharacterNameChoice.EXTENDED_CHAR_NAME, name)
        fun getCharFromNameAlias(name: String?): Int = io.github.heapy.icu4k.impl.UCharacterName.INSTANCE.getCharFromName(io.github.heapy.icu4k.impl.UCharacterNameChoice.CHAR_NAME_ALIAS, name)
        @Deprecated("Unicode_1_Name has no values")
        @Suppress("UNUSED_PARAMETER")
        fun getCharFromName1_0(name: String?): Int = -1
        fun getName(ch: Int): String? = io.github.heapy.icu4k.impl.UCharacterName.INSTANCE.getName(ch, io.github.heapy.icu4k.impl.UCharacterNameChoice.UNICODE_CHAR_NAME)
        fun getName(s: String, separator: String?): String? {
            if (s.length == 1) return getName(s[0].code)
            val out = StringBuilder()
            var i = 0
            while (i < s.length) {
                val cp = UTF16.charAt(s, i)
                if (i != 0) out.append(separator)
                out.append(getName(cp))
                i += UTF16.getCharCount(cp)
            }
            return out.toString()
        }
        fun getExtendedName(ch: Int): String? = io.github.heapy.icu4k.impl.UCharacterName.INSTANCE.getName(ch, io.github.heapy.icu4k.impl.UCharacterNameChoice.EXTENDED_CHAR_NAME)
        fun getNameAlias(ch: Int): String? = io.github.heapy.icu4k.impl.UCharacterName.INSTANCE.getName(ch, io.github.heapy.icu4k.impl.UCharacterNameChoice.CHAR_NAME_ALIAS)
        @Deprecated("Unicode_1_Name has no values")
        @Suppress("UNUSED_PARAMETER")
        fun getName1_0(ch: Int): String? = null
        @Deprecated("ISO_Comment has no values")
        @Suppress("UNUSED_PARAMETER")
        fun getISOComment(ch: Int): String? = null
        fun getCombiningClass(ch: Int): Int = io.github.heapy.icu4k.text.Normalizer2.getNFDInstance().getCombiningClass(ch)
        fun getIntPropertyValue(ch: Int, type: Int): Int = UCharacterProperty.INSTANCE.getIntPropertyValue(ch, type)
        /** All binary and enumerated properties have minimum zero, including undefined IDs. */
        @Suppress("UNUSED_PARAMETER")
        fun getIntPropertyMinValue(type: Int): Int = 0
        fun getIntPropertyMaxValue(type: Int): Int = UCharacterProperty.INSTANCE.getIntPropertyMaxValue(type)
        fun foldCase(ch: Int, options: Int): Int = UCaseProps.INSTANCE.fold(ch, options)
        fun foldCase(ch: Int, defaultMapping: Boolean): Int = foldCase(ch, if (defaultMapping) FOLD_CASE_DEFAULT else FOLD_CASE_EXCLUDE_SPECIAL_I)
        fun foldCase(str: String, options: Int): String = CaseMapImpl.fold(options, str)
        fun foldCase(str: String, defaultMapping: Boolean): String = foldCase(str, if (defaultMapping) FOLD_CASE_DEFAULT else FOLD_CASE_EXCLUDE_SPECIAL_I)
        /** The legacy Han numeral list is narrower than the Unicode numeric-value property. */
        fun getHanNumericValue(ch: Int): Int = when (ch) {
            0x3007, 0x96f6 -> 0
            0x4e00, 0x58f9 -> 1
            0x4e8c, 0x8cb3 -> 2
            0x4e09, 0x53c3 -> 3
            0x56db, 0x8086 -> 4
            0x4e94, 0x4f0d -> 5
            0x516d, 0x9678 -> 6
            0x4e03, 0x67d2 -> 7
            0x516b, 0x634c -> 8
            0x4e5d, 0x7396 -> 9
            0x5341, 0x62fe -> 10
            0x767e, 0x4f70 -> 100
            0x5343, 0x4edf -> 1000
            0x824c -> 10000
            0x5104 -> 100000000
            else -> -1
        }

        @Suppress("DEPRECATION")
        fun getStringPropertyValue(propertyEnum: Int, codepoint: Int, nameChoice: Int): String? = when (propertyEnum) {
            in UProperty.BINARY_START until UProperty.BINARY_LIMIT, in UProperty.INT_START until UProperty.INT_LIMIT ->
                getPropertyValueName(propertyEnum, getIntPropertyValue(codepoint, propertyEnum), nameChoice)
            UProperty.NUMERIC_VALUE -> javaCompatibleDoubleString(getUnicodeNumericValue(codepoint))
            UProperty.AGE -> getAge(codepoint).toString()
            UProperty.ISO_COMMENT -> getISOComment(codepoint)
            UProperty.BIDI_MIRRORING_GLYPH -> toString(getMirror(codepoint))
            UProperty.CASE_FOLDING, UProperty.SIMPLE_CASE_FOLDING -> toString(foldCase(codepoint, true))
            UProperty.LOWERCASE_MAPPING, UProperty.SIMPLE_LOWERCASE_MAPPING -> toString(toLowerCase(codepoint))
            UProperty.UPPERCASE_MAPPING, UProperty.SIMPLE_UPPERCASE_MAPPING -> toString(toUpperCase(codepoint))
            UProperty.TITLECASE_MAPPING, UProperty.SIMPLE_TITLECASE_MAPPING -> toString(toTitleCase(codepoint))
            UProperty.NAME -> getName(codepoint)
            UProperty.UNICODE_1_NAME -> getName1_0(codepoint)
            else -> throw IllegalArgumentException("Illegal Property Enum")
        }

        fun getNumericValue(ch: Int): Int = UCharacterProperty.INSTANCE.getNumericValue(ch)
        fun getUnicodeNumericValue(ch: Int): Double = UCharacterProperty.INSTANCE.getUnicodeNumericValue(ch)
        fun getType(ch: Int): Int = UCharacterProperty.INSTANCE.getType(ch)
        fun isDefined(ch: Int): Boolean = getType(ch) != 0
        fun isDigit(ch: Int): Boolean = getType(ch) == 9
        fun isISOControl(ch: Int): Boolean = ch in 0..0x9f && (ch <= 0x1f || ch >= 0x7f)
        fun isLetter(ch: Int): Boolean = getType(ch) in 1..5
        fun isLetterOrDigit(ch: Int): Boolean = getType(ch).let { it in 1..5 || it == 9 }
        fun isLowerCase(ch: Int): Boolean = getType(ch) == 2
        fun isUpperCase(ch: Int): Boolean = getType(ch) == 1
        fun isTitleCase(ch: Int): Boolean = getType(ch) == 3
        fun isWhitespace(ch: Int): Boolean =
            (isSpaceChar(ch) && ch != 0x00a0 && ch != 0x2007 && ch != 0x202f) || ch in 0x9..0xd || ch in 0x1c..0x1f
        fun isSpaceChar(ch: Int): Boolean = getType(ch) in 12..14
        fun isIdentifierIgnorable(ch: Int): Boolean = if (ch <= 0x9f) {
            isISOControl(ch) && ch !in 0x9..0xd && ch !in 0x1c..0x1f
        } else getType(ch) == 16
        fun isUnicodeIdentifierStart(ch: Int): Boolean = (UCharacterProperty.INSTANCE.getAdditional(ch, 1) and (1 shl 24)) != 0
        fun isUnicodeIdentifierPart(ch: Int): Boolean = (UCharacterProperty.INSTANCE.getAdditional(ch, 1) and (1 shl 25)) != 0
        @Deprecated("Deprecated in ICU; use isWhitespace or isSpaceChar as appropriate")
        fun isSpace(ch: Int): Boolean = ch == 0x20 || ch == 9 || ch == 10 || ch == 12 || ch == 13
        fun toString(ch: Int): String? = if (ch in MIN_VALUE..MAX_VALUE) UTF16.valueOf(ch) else null
        fun isSupplementary(ch: Int): Boolean = ch in SUPPLEMENTARY_MIN_VALUE..MAX_VALUE
        fun isSupplementaryCodePoint(cp: Int): Boolean = isSupplementary(cp)
        fun isBMP(ch: Int): Boolean = ch in 0..0xffff
        fun isPrintable(ch: Int): Boolean = getType(ch).let { it != 0 && it !in 15..18 }
        fun isBaseForm(ch: Int): Boolean = getType(ch) in 1..11
        fun getDirection(ch: Int): Int = UBiDiProps.INSTANCE.getClass(ch)
        fun getDirectionality(cp: Int): Byte = getDirection(cp).toByte()
        fun isMirrored(ch: Int): Boolean = UBiDiProps.INSTANCE.isMirrored(ch)
        fun getMirror(ch: Int): Int = UBiDiProps.INSTANCE.getMirror(ch)
        fun getBidiPairedBracket(c: Int): Int = UBiDiProps.INSTANCE.getPairedBracket(c)
        fun isLegal(ch: Int): Boolean = isScalarValue(ch) && !isNoncharacter(ch)
        fun isLegal(str: String): Boolean {
            var index = 0
            while (index < str.length) {
                val cp = UTF16.charAt(str, index)
                if (!isLegal(cp)) return false
                index += UTF16.getCharCount(cp)
            }
            return true
        }
        fun getUnicodeVersion(): VersionInfo = UCharacterProperty.INSTANCE.m_unicodeVersion_
        fun getAge(ch: Int): VersionInfo {
            require(ch in MIN_VALUE..MAX_VALUE) { "Codepoint out of bounds" }
            return UCharacterProperty.INSTANCE.getAge(ch)
        }
    }
}
