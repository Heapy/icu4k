// © 2022 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.personname

import io.github.heapy.icu4k.impl.ICUData
import io.github.heapy.icu4k.impl.ICUResourceBundle
import io.github.heapy.icu4k.impl.ICUResourceBundle.OpenType.LOCALE_DEFAULT_ROOT
import io.github.heapy.icu4k.lang.UScript
import io.github.heapy.icu4k.text.PersonName
import io.github.heapy.icu4k.text.PersonName.NameField
import io.github.heapy.icu4k.text.PersonName.PreferredOrder
import io.github.heapy.icu4k.text.PersonNameFormatter.DisplayOrder
import io.github.heapy.icu4k.text.PersonNameFormatter.Formality
import io.github.heapy.icu4k.text.PersonNameFormatter.Length
import io.github.heapy.icu4k.text.PersonNameFormatter.Usage
import io.github.heapy.icu4k.text.UTF16
import io.github.heapy.icu4k.util.ULocale
import io.github.heapy.icu4k.util.UResourceBundle

internal class PersonNameFormatterImpl(
    val locale: ULocale,
    val length: Length,
    val usage: Usage,
    val formality: Formality,
    val displayOrder: DisplayOrder,
    val surnameAllCaps: Boolean,
    custom: Patterns? = null,
) {
    internal class Patterns(
        val given: Array<String>,
        val surname: Array<String>?,
        val givenLocales: Set<String>?,
        val surnameLocales: Set<String>?,
    )

    constructor(
        locale: ULocale, given: Array<String>, surname: Array<String>?,
        givenLocales: Array<String>?, surnameLocales: Array<String>?,
    ) : this(locale, Length.MEDIUM, Usage.REFERRING, Formality.FORMAL, DisplayOrder.DEFAULT, false,
        Patterns(given, surname, givenLocales?.toSet(), surnameLocales?.toSet()))

    val modifier: FieldModifierImpl
    private val givenPatterns: List<PersonNamePattern>
    private val surnamePatterns: List<PersonNamePattern>?
    private val givenLocales: Set<String>
    private val surnameLocales: Set<String>
    private val nativeSpace: String
    private val foreignSpace: String

    init {
        val patterns: Patterns
        if (custom != null) {
            patterns = custom
            nativeSpace = " "
            foreignSpace = " "
            modifier = FieldModifierImpl(locale, "{0}.", "{0} {1}")
        } else {
            val rb = bundle(locale)
            fun string(path: String) = rb.getStringWithFallback("personNames/$path")
            fun strings(path: String): Array<String> {
                val r = rb.getWithFallback("personNames/$path")
                return when (r.getType()) {
                    UResourceBundle.STRING -> arrayOf(r.getString())
                    UResourceBundle.ARRAY -> r.getStringArray()
                    else -> error("Unsupported resource type " + r.getType())
                }
            }
            modifier = FieldModifierImpl(locale, string("initialPattern/initial"), string("initialPattern/initialSequence"))
            nativeSpace = string("nativeSpaceReplacement")
            foreignSpace = string("foreignSpaceReplacement")
            val sorting = displayOrder == DisplayOrder.SORTING && usage != Usage.MONOGRAM
            val l = if (length == Length.DEFAULT) string("parameterDefault/length") else length.name.lowercase()
            val u = if (sorting) "referring" else usage.name.lowercase()
            val f = if (formality == Formality.DEFAULT) string("parameterDefault/formality") else formality.name.lowercase()
            val key = "$l-$u-$f"
            patterns = if (sorting) {
                Patterns(strings("namePattern/sorting-$key"), null, null, null)
            } else {
                Patterns(
                    strings("namePattern/givenFirst-$key"), strings("namePattern/surnameFirst-$key"),
                    strings("nameOrderLocales/givenFirst").toSet(), strings("nameOrderLocales/surnameFirst").toSet(),
                )
            }
        }
        givenPatterns = patterns.given.map { PersonNamePattern(it, this) }
        surnamePatterns = patterns.surname?.map { PersonNamePattern(it, this) }
        givenLocales = patterns.givenLocales.orEmpty()
        surnameLocales = patterns.surnameLocales.orEmpty()
    }

    override fun toString(): String = "PersonNameFormatter: $displayOrder-$length-$usage-$formality, $locale"

    fun formatToString(name: PersonName): String {
        val script = nameScript(name)
        val nameLocale = withScript(name.getNameLocale(), script, null) ?: locale
        if (!matches(script, locale)) {
            val target = if (hasFormattingData(nameLocale)) nameLocale else withScript(null, script, nameLocale.getCountry())!!
            if (target != locale && matches(script, target)) {
                return PersonNameFormatterImpl(target, length, usage, formality, displayOrder, surnameAllCaps)
                    .formatToString(name)
            }
        }
        val patterns = if (surnamePatterns == null || givenFirst(name, nameLocale)) givenPatterns else surnamePatterns
        val result = bestPattern(patterns, name).format(name)
        if (nativeSpace == " " && foreignSpace == " ") return result
        val first = locale.getLanguage()
        val second = nameLocale.getLanguage()
        val native = first == second || first in eastAsian && second in eastAsian
        return result.replace(" ", if (native) nativeSpace else foreignSpace)
    }

    private fun givenFirst(name: PersonName, inferred: ULocale): Boolean {
        if (displayOrder == DisplayOrder.FORCE_GIVEN_FIRST) return true
        if (displayOrder == DisplayOrder.FORCE_SURNAME_FIRST) return false
        when (name.getPreferredOrder()) {
            PreferredOrder.GIVEN_FIRST -> return true
            PreferredOrder.SURNAME_FIRST -> return false
            PreferredOrder.DEFAULT -> Unit
        }
        var loc = name.getNameLocale() ?: inferred
        if (loc.getScript() in nonDefaultScripts) {
            loc = ULocale.addLikelySubtags(ULocale.Builder().setLocale(loc).setScript(null).build())
        }
        val language = loc.getLanguage()
        val original = loc.getName()
        var id = original
        while (true) {
            if (id in givenLocales) return true
            if (id in surnameLocales) return false
            val und = "und" + id.removePrefix(language)
            if (und in givenLocales) return true
            if (und in surnameLocales) return false
            if (id == language) return true
            id = ICUResourceBundle.getParentLocaleID(id, original, LOCALE_DEFAULT_ROOT) ?: language
        }
    }

    private fun bestPattern(patterns: List<PersonNamePattern>, name: PersonName): PersonNamePattern {
        var best = patterns.first()
        if (patterns.size == 1) return best
        var maxPopulated = -1
        var minEmpty = Int.MAX_VALUE
        for (pattern in patterns) {
            val populated = pattern.populated(name)
            val empty = pattern.fieldCount - populated
            if (populated > maxPopulated || populated == maxPopulated && empty < minEmpty) {
                maxPopulated = populated
                minEmpty = empty
                best = pattern
            }
        }
        return best
    }

    private companion object {
        val nonDefaultScripts = setOf("Hani", "Hira", "Kana")
        val eastAsian = setOf("ja", "zh")

        fun bundle(locale: ULocale): ICUResourceBundle =
            ICUResourceBundle.getBundleInstance(ICUData.ICU_BASE_NAME, locale, LOCALE_DEFAULT_ROOT)

        fun hasFormattingData(locale: ULocale): Boolean {
            val rb = bundle(locale)
            val language = locale.getLanguage()
            if (rb.getULocale().getLanguage() != language) return false
            return rb.getWithFallback("personNames/nameOrderLocales/givenFirst").getULocale().getLanguage() == language ||
                rb.getWithFallback("personNames/nameOrderLocales/surnameFirst").getULocale().getLanguage() == language
        }

        fun nameScript(name: PersonName): String {
            val surname = name.getFieldValue(NameField.SURNAME, mutableSetOf())
            val given = name.getFieldValue(NameField.GIVEN, mutableSetOf())
            val text = given.orEmpty() + surname.orEmpty()
            var index = 0
            while (index < text.length) {
                val cp = UTF16.charAt(text, index)
                val script = UScript.getScript(cp)
                if (script != UScript.COMMON && script != UScript.INHERITED && script != UScript.UNKNOWN) {
                    return UScript.getShortName(script)!!
                }
                index += UTF16.getCharCount(cp)
            }
            return "Zzzz"
        }

        fun withScript(old: ULocale?, script: String, region: String?): ULocale? {
            if (script == "Zzzz") return old
            val builder = ULocale.Builder()
            val working: ULocale
            val defaultScript: String
            if (old != null) {
                builder.setLocale(old)
                working = old
                defaultScript = ULocale.addLikelySubtags(old).getScript()
            } else {
                val language = ULocale.addLikelySubtags(ULocale("und_$script")).getLanguage()
                builder.setLanguage(language)
                working = ULocale.addLikelySubtags(ULocale(language))
                defaultScript = working.getScript()
                if (region != null) builder.setRegion(region)
            }
            val selected = if (script != defaultScript && matches(script, working)) defaultScript else script
            return builder.setScript(selected).build()
        }

        fun matches(script: String, locale: ULocale): Boolean {
            if (script == "Zzzz") return true
            val code = UScript.getCodeFromName(script)
            return UScript.getCode(locale)?.any {
                it == code || (it == UScript.SIMPLIFIED_HAN || it == UScript.TRADITIONAL_HAN) && code == UScript.HAN
            } == true
        }
    }
}
