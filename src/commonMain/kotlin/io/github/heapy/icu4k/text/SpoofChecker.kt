// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2008-2016, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.impl.locale.LocaleReadOnlySet
import io.github.heapy.icu4k.lang.UCharacter
import io.github.heapy.icu4k.lang.UCharacterCategory
import io.github.heapy.icu4k.lang.UProperty
import io.github.heapy.icu4k.lang.UScript
import io.github.heapy.icu4k.util.ULocale

/** Unicode identifier restriction, mixed-number, invisible mark and confusability checks. */
class SpoofChecker private constructor(
    private val checks: Int,
    private val data: ConfusableData,
    private val allowed: UnicodeSet,
    private val locales: Set<ULocale>,
    private val level: RestrictionLevel,
) {
    enum class RestrictionLevel {
        ASCII,
        SINGLE_SCRIPT_RESTRICTIVE,
        HIGHLY_RESTRICTIVE,
        MODERATELY_RESTRICTIVE,
        MINIMALLY_RESTRICTIVE,
        UNRESTRICTIVE,
    }

    class Builder {
        private var checks = ALL_CHECKS
        private var data: ConfusableData? = null
        private val allowed = UnicodeSet(0, 0x10ffff)
        private val locales = linkedSetOf<ULocale>()
        private var level = RestrictionLevel.HIGHLY_RESTRICTIVE

        constructor()

        constructor(source: SpoofChecker) {
            checks = source.checks
            data = source.data
            allowed.set(source.allowed)
            locales.addAll(source.locales)
            level = source.level
        }

        fun build(): SpoofChecker = SpoofChecker(
            checks, data ?: ConfusableData.default, UnicodeSet(allowed).freeze(), locales.toSet(), level
        )

        fun setData(text: CharSequence): Builder = setData(text.lineSequence())

        fun setData(lines: Sequence<String>): Builder = apply { data = ConfusableData.parse(lines) }

        @Deprecated("Whole-script data is no longer used.")
        fun setData(text: CharSequence, @Suppress("UNUSED_PARAMETER") wholeScript: CharSequence): Builder = setData(text)

        fun setChecks(checks: Int): Builder = apply { this.checks = checks }

        fun setAllowedLocales(locales: Set<ULocale>): Builder = apply {
            allowed.clear()
            this.locales.clear()
            if (locales.isEmpty()) {
                allowed.add(0, 0x10ffff)
                checks = checks and CHAR_LIMIT.inv()
            } else {
                val scripts = mutableSetOf(UScript.COMMON, UScript.INHERITED)
                for (locale in locales) UScript.getCode(locale)?.forEach { scripts.add(it) }
                val chars = UnicodeSet()
                for (script in scripts) allowed.addAll(chars.applyIntPropertyValue(UProperty.SCRIPT, script))
                this.locales.addAll(locales)
                checks = checks or CHAR_LIMIT
            }
        }

        fun setAllowedChars(chars: UnicodeSet): Builder = apply {
            allowed.set(chars)
            locales.clear()
            checks = checks or CHAR_LIMIT
        }

        fun setRestrictionLevel(level: RestrictionLevel): Builder = apply {
            this.level = level
            checks = checks or RESTRICTION_LEVEL or MIXED_NUMBERS
        }
    }

    class CheckResult {
        var checks: Int = 0
        var position: Int = 0
        var numerics: UnicodeSet? = null
        var restrictionLevel: RestrictionLevel? = null

        override fun toString(): String = buildString {
            append("checks:")
            when (checks) {
                0 -> append(" none")
                ALL_CHECKS -> append(" all")
                else -> checkNames.forEachIndexed { index, name ->
                    if ((checks and (1 shl index)) != 0) append(' ').append(name)
                }
            }
            append(", numerics: ").append(numerics?.toPattern(false))
            append(", position: ").append(position)
            append(", restrictionLevel: ").append(restrictionLevel)
        }
    }

    fun getRestrictionLevel(): RestrictionLevel = level
    fun getChecks(): Int = checks
    fun getAllowedLocales(): Set<ULocale> = LocaleReadOnlySet({ locales }, null)
    fun getAllowedChars(): UnicodeSet = allowed

    fun failsChecks(text: String): Boolean = failsChecks(text, null)

    fun failsChecks(text: String, checkResult: CheckResult?): Boolean {
        var result = 0
        checkResult?.position = 0
        checkResult?.numerics = null
        checkResult?.restrictionLevel = null
        if (enabled(RESTRICTION_LEVEL)) {
            val actual = restriction(text)
            if (actual > level) result = result or RESTRICTION_LEVEL
            checkResult?.restrictionLevel = actual
        }
        if (enabled(MIXED_NUMBERS)) {
            val numerics = UnicodeSet()
            forCodePoints(text) { cp ->
                if (UCharacter.isDigit(cp)) numerics.add(cp - UCharacter.getNumericValue(cp))
            }
            if (numerics.size() > 1) result = result or MIXED_NUMBERS
            checkResult?.numerics = numerics
        }
        if (enabled(HIDDEN_OVERLAY) && findHiddenOverlay(text) != -1) result = result or HIDDEN_OVERLAY
        if (enabled(CHAR_LIMIT)) {
            forCodePoints(text) { cp ->
                if (!allowed.contains(cp)) result = result or CHAR_LIMIT
            }
        }
        if (enabled(INVISIBLE) && repeatedMark(text)) result = result or INVISIBLE
        checkResult?.checks = result
        return result != 0
    }

    private fun enabled(check: Int): Boolean = (checks and check) != 0

    private fun repeatedMark(text: String): Boolean {
        val normalized = nfd.normalize(text)
        var first = -1
        val marks = mutableSetOf<Int>()
        var i = 0
        // ICU 78.3 bounds this scan by the original UTF-16 length.
        while (i < text.length && i < normalized.length) {
            val cp = UTF16.charAt(normalized, i)
            i += UTF16.getCharCount(cp)
            if (UCharacter.getType(cp) != UCharacterCategory.NON_SPACING_MARK.toInt()) {
                first = -1
                if (marks.isNotEmpty()) marks.clear()
            } else if (first < 0) {
                first = cp
            } else if (cp == first || !marks.add(cp)) {
                return true
            }
        }
        return false
    }

    internal fun findHiddenOverlay(text: String): Int {
        var lead = false
        val mapped = StringBuilder()
        var i = 0
        while (i < text.length) {
            val cp = UTF16.charAt(text, i)
            if (lead && cp == 0x0307) return i
            when (UCharacter.getCombiningClass(cp)) {
                0, 230 -> {
                    lead = dotLead(cp)
                    if (!lead) {
                        mapped.clear()
                        data.append(cp, mapped)
                        val last = UTF16.charAt(mapped, mapped.lastIndex)
                        lead = cp != last && dotLead(last)
                    }
                }
            }
            i += UTF16.getCharCount(cp)
        }
        return -1
    }

    private fun dotLead(cp: Int): Boolean = cp == 'i'.code || cp == 'j'.code || cp == 'l'.code ||
        cp == 0x131 || cp == 0x237 || UCharacter.hasBinaryProperty(cp, UProperty.SOFT_DOTTED)

    fun getSkeleton(str: CharSequence): String {
        val normalized = nfd.normalize(str)
        val mapped = StringBuilder(normalized.length)
        forCodePoints(normalized) { cp ->
            if (!UCharacter.hasBinaryProperty(cp, UProperty.DEFAULT_IGNORABLE_CODE_POINT)) data.append(cp, mapped)
        }
        return nfd.normalize(mapped)
    }

    @Deprecated("Use getSkeleton(id).")
    fun getSkeleton(@Suppress("UNUSED_PARAMETER") type: Int, id: String): String = getSkeleton(id)

    fun getBidiSkeleton(direction: Int, str: CharSequence): String {
        require(direction == Bidi.DIRECTION_LEFT_TO_RIGHT || direction == Bidi.DIRECTION_RIGHT_TO_LEFT) {
            "direction should be DIRECTION_LEFT_TO_RIGHT or DIRECTION_RIGHT_TO_LEFT"
        }
        val bidi = Bidi(str.toString(), direction)
        return getSkeleton(bidi.writeReordered(Bidi.KEEP_BASE_COMBINING.toInt() or Bidi.DO_MIRRORING.toInt()))
    }

    fun areConfusable(s1: String, s2: String): Int = compare(s1, s2, ::getSkeleton)

    fun areConfusable(direction: Int, s1: CharSequence, s2: CharSequence): Int =
        compare(s1, s2) { getBidiSkeleton(direction, it) }

    private inline fun compare(a: CharSequence, b: CharSequence, skeleton: (CharSequence) -> String): Int {
        require(enabled(CONFUSABLE)) { "No confusable checks are enabled." }
        if (skeleton(a) != skeleton(b)) return 0
        val left = resolvedScripts(a)
        val right = resolvedScripts(b)
        val flags = when {
            left.any { it in right } -> SINGLE_SCRIPT_CONFUSABLE
            left.isNotEmpty() && right.isNotEmpty() -> MIXED_SCRIPT_CONFUSABLE or WHOLE_SCRIPT_CONFUSABLE
            else -> MIXED_SCRIPT_CONFUSABLE
        }
        return flags and checks
    }

    private fun restriction(text: String): RestrictionLevel {
        if (!allowed.containsAll(text)) return RestrictionLevel.UNRESTRICTIVE
        if (text.all { it.code <= 0x7f }) return RestrictionLevel.ASCII
        if (resolvedScripts(text).isNotEmpty()) return RestrictionLevel.SINGLE_SCRIPT_RESTRICTIVE
        val other = resolvedScripts(text, excludeLatin = true)
        return when {
            UScript.HAN_WITH_BOPOMOFO in other || UScript.JAPANESE in other || UScript.KOREAN in other ->
                RestrictionLevel.HIGHLY_RESTRICTIVE
            other.isNotEmpty() && UScript.CYRILLIC !in other && UScript.GREEK !in other && UScript.CHEROKEE !in other ->
                RestrictionLevel.MODERATELY_RESTRICTIVE
            else -> RestrictionLevel.MINIMALLY_RESTRICTIVE
        }
    }

    /** Common and inherited characters do not narrow the script intersection. */
    private fun resolvedScripts(input: CharSequence, excludeLatin: Boolean = false): Set<Int> {
        val temp = mutableSetOf<Int>()
        var resolved: MutableSet<Int>? = null
        forCodePoints(input) { cp ->
            UScript.getScriptExtensions(cp, temp)
            if (UScript.COMMON in temp || UScript.INHERITED in temp || excludeLatin && UScript.LATIN in temp) {
                return@forCodePoints
            }
            if (UScript.HAN in temp || UScript.BOPOMOFO in temp) temp.add(UScript.HAN_WITH_BOPOMOFO)
            if (UScript.HAN in temp || UScript.HIRAGANA in temp || UScript.KATAKANA in temp) temp.add(UScript.JAPANESE)
            if (UScript.HAN in temp || UScript.HANGUL in temp) temp.add(UScript.KOREAN)
            val scripts = resolved
            if (scripts == null) resolved = temp.toMutableSet() else {
                scripts.retainAll(temp)
                if (scripts.isEmpty()) return emptySet()
            }
        }
        return resolved ?: allScripts
    }

    override fun equals(other: Any?): Boolean = this === other || other is SpoofChecker &&
        checks == other.checks && data == other.data && allowed == other.allowed &&
        locales == other.locales && level == other.level

    override fun hashCode(): Int = checks xor data.hashCode() xor locales.hashCode() xor allowed.hashCode() xor level.ordinal

    companion object {
        const val SINGLE_SCRIPT_CONFUSABLE = 1
        const val MIXED_SCRIPT_CONFUSABLE = 2
        const val WHOLE_SCRIPT_CONFUSABLE = 4
        const val CONFUSABLE = SINGLE_SCRIPT_CONFUSABLE or MIXED_SCRIPT_CONFUSABLE or WHOLE_SCRIPT_CONFUSABLE
        const val ANY_CASE = 8
        const val RESTRICTION_LEVEL = 16
        const val SINGLE_SCRIPT = RESTRICTION_LEVEL
        const val INVISIBLE = 32
        const val CHAR_LIMIT = 64
        const val MIXED_NUMBERS = 128
        const val HIDDEN_OVERLAY = 256
        const val ALL_CHECKS = -1

        val INCLUSION: UnicodeSet by lazy {
            UnicodeSet().applyIntPropertyValue(UProperty.IDENTIFIER_TYPE, UCharacter.IdentifierType.INCLUSION.ordinal).freeze()
        }
        val RECOMMENDED: UnicodeSet by lazy {
            UnicodeSet().applyIntPropertyValue(UProperty.IDENTIFIER_TYPE, UCharacter.IdentifierType.RECOMMENDED.ordinal).freeze()
        }
        private val checkNames = listOf(
            "SINGLE_SCRIPT_CONFUSABLE", "MIXED_SCRIPT_CONFUSABLE", "WHOLE_SCRIPT_CONFUSABLE", "ANY_CASE",
            "RESTRICTION_LEVEL", "INVISIBLE", "CHAR_LIMIT", "MIXED_NUMBERS"
        )
        private val nfd by lazy { Normalizer2.getNFDInstance() }
        private val allScripts by lazy { (0 until UScript.CODE_LIMIT).toSet() }

        private inline fun forCodePoints(s: CharSequence, action: (Int) -> Unit) {
            var i = 0
            while (i < s.length) {
                val cp = UTF16.charAt(s, i)
                action(cp)
                i += UTF16.getCharCount(cp)
            }
        }
    }
}
