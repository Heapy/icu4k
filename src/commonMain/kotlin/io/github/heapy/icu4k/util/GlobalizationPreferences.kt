// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2004-2014, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
@file:Suppress("DEPRECATION")
package io.github.heapy.icu4k.util

import io.github.heapy.icu4k.impl.ICUResourceLoader
import io.github.heapy.icu4k.text.BreakIterator
import io.github.heapy.icu4k.text.Collator
import io.github.heapy.icu4k.text.DateFormat
import io.github.heapy.icu4k.text.NumberFormat
import io.github.heapy.icu4k.text.SimpleDateFormat
import kotlin.concurrent.Volatile

/** Ordered locale preferences and optional overrides for ICU services. */
open class GlobalizationPreferences : ICUShallowCloneableBase(), Freezable<GlobalizationPreferences> {
    private var locales: List<ULocale>? = null
    @Volatile private var implicitLocales: List<ULocale>? = null
    private var territory: String? = null
    private var currency: Currency? = null
    private var calendar: Calendar? = null
    private var timezone: TimeZone? = null
    private var collator: Collator? = null
    private var iterators = arrayOfNulls<BreakIterator>(BI_TITLE + 1)
    private var numbers = arrayOfNulls<NumberFormat>(NF_INTEGER + 1)
    private var dates = Array(DF_NONE + 1) { arrayOfNulls<DateFormat>(DF_NONE + 1) }
    @Volatile private var frozen = false

    override fun isFrozen(): Boolean = frozen
    override fun freeze(): GlobalizationPreferences = apply { frozen = true }
    override fun clone(): GlobalizationPreferences = cloneAsThawed()
    override fun cloneAsThawed(): GlobalizationPreferences {
        val copy = cloneHost() as? GlobalizationPreferences ?: GlobalizationPreferences()
        copy.locales = locales
        copy.implicitLocales = implicitLocales
        copy.territory = territory
        copy.currency = currency
        copy.calendar = calendar
        copy.timezone = timezone
        copy.collator = collator
        copy.iterators = iterators.copyOf()
        copy.numbers = numbers.copyOf()
        copy.dates = Array(dates.size) { dates[it].copyOf() }
        copy.frozen = false
        return copy
    }

    private inline fun change(block: () -> Unit): GlobalizationPreferences {
        if (isFrozen()) throw UnsupportedOperationException("Attempt to modify immutable object")
        block()
        return this
    }

    open fun reset(): GlobalizationPreferences = change {
        locales = null
        implicitLocales = null
        territory = null
        currency = null
        calendar = null
        timezone = null
        collator = null
        iterators.fill(null)
        numbers.fill(null)
        dates.forEach { it.fill(null) }
    }

    open fun setLocales(inputLocales: List<ULocale>): GlobalizationPreferences = change {
        locales = processLocales(inputLocales)
    }

    open fun setLocales(inputLocales: Array<out ULocale>): GlobalizationPreferences = setLocales(inputLocales.asList())

    open fun setLocales(acceptLanguageString: String): GlobalizationPreferences = change {
        locales = processLocales(LocalePriorityList.add(acceptLanguageString).build().getULocales().filterNotNull())
    }

    open fun setLocale(locale: ULocale?): GlobalizationPreferences =
        if (locale == null) change { locales = null } else setLocales(listOf(locale))

    open fun getLocales(): List<ULocale> = (locales ?: guessLocales()).toList()
    open fun getLocale(index: Int): ULocale? = (locales ?: guessLocales()).getOrNull(index)

    open fun getResourceBundle(baseName: String): UResourceBundle = getResourceBundle(baseName, null)
    open fun getResourceBundle(baseName: String, loader: ICUResourceLoader?): UResourceBundle {
        var fallback: UResourceBundle? = null
        var previous: UResourceBundle? = null
        for (locale in getLocales()) {
            val name = locale.toString()
            if (previous != null && previous.getULocale().getName() == name) return previous
            previous = try {
                if (loader == null) UResourceBundle.getBundleInstance(baseName, name)
                else UResourceBundle.getBundleInstance(baseName, name, loader)
            } catch (_: MissingResourceException) {
                null
            }
            if (previous != null) {
                if (previous.getULocale().getName() == name) return previous
                if (fallback == null) fallback = previous
            }
        }
        return fallback ?: throw MissingResourceException("Can't find bundle for base name $baseName", baseName, "")
    }

    open fun setTerritory(territory: String?) = change { this.territory = territory }
    open fun getTerritory(): String = territory ?: guessTerritory()
    open fun setCurrency(currency: Currency?) = change { this.currency = currency }
    open fun getCurrency(): Currency? = currency ?: guessCurrency()
    open fun setCalendar(calendar: Calendar?) = change { this.calendar = calendar?.clone() }
    open fun getCalendar(): Calendar = calendar?.clone()?.apply {
        setTimeZone(this@GlobalizationPreferences.getTimeZone())
        setTimeInMillis(Date().getTime())
    } ?: guessCalendar()
    open fun setTimeZone(timezone: TimeZone?) = change { this.timezone = timezone?.clone() }
    open fun getTimeZone(): TimeZone = timezone?.cloneAsThawed() ?: guessTimeZone()
    open fun setCollator(collator: Collator?) = change { this.collator = collator?.clone() }
    open fun getCollator(): Collator = collator?.clone() ?: guessCollator()

    open fun getBreakIterator(type: Int): BreakIterator {
        require(type in iterators.indices) { "Illegal break iterator type" }
        return iterators[type]?.clone() ?: guessBreakIterator(type)
    }

    open fun setBreakIterator(type: Int, iterator: BreakIterator?): GlobalizationPreferences {
        require(type in iterators.indices) { "Illegal break iterator type" }
        return change { iterators[type] = iterator?.clone() }
    }

    open fun getDateFormat(dateStyle: Int, timeStyle: Int): DateFormat {
        require(dateStyle in dates.indices && timeStyle in dates.indices && (dateStyle != DF_NONE || timeStyle != DF_NONE)) {
            "Illegal date format style arguments"
        }
        return dates[dateStyle][timeStyle]?.clone()?.also { it.setTimeZone(getTimeZone()) }
            ?: guessDateFormat(dateStyle, timeStyle)
    }

    open fun setDateFormat(dateStyle: Int, timeStyle: Int, format: DateFormat?) = change {
        dates[dateStyle][timeStyle] = format?.clone()
    }

    open fun getNumberFormat(style: Int): NumberFormat {
        require(style in numbers.indices) { "Illegal number format type" }
        return numbers[style]?.clone() ?: guessNumberFormat(style)
    }

    open fun setNumberFormat(style: Int, format: NumberFormat?) = change { numbers[style] = format?.clone() }

    open fun getDisplayName(id: String, type: Int): String {
        var result = id
        for (locale in getLocales()) {
            if (locale !in genericLocales) continue
            result = when (type) {
                ID_LOCALE -> ULocale.getDisplayName(id, locale)
                ID_LANGUAGE -> ULocale.getDisplayLanguage(id, locale)
                ID_SCRIPT -> ULocale.getDisplayScript("und-$id", locale)
                ID_TERRITORY -> ULocale.getDisplayCountry("und-$id", locale)
                ID_VARIANT -> ULocale.getDisplayVariant("und-QQ-$id", locale)
                ID_KEYWORD -> ULocale.getDisplayKeyword(id, locale)
                ID_KEYWORD_VALUE -> ULocale.getDisplayKeywordValue("und@$id", id.substringBefore('='), locale)
                ID_CURRENCY, ID_CURRENCY_SYMBOL -> Currency.createForUnit(id).getName(
                    locale, if (type == ID_CURRENCY) Currency.LONG_NAME else Currency.SYMBOL_NAME, null
                )
                ID_TIMEZONE -> SimpleDateFormat("vvvv", locale).apply {
                    setTimeZone(TimeZone.getFrozenTimeZone(id))
                }.format(Date())
                else -> throw IllegalArgumentException("Unknown type: $type")
            } ?: id
            if (type == ID_KEYWORD_VALUE && result == id.substringAfter('=')) continue
            if (type == ID_TIMEZONE) {
                val start = result.indexOf('(')
                val end = result.indexOf(')')
                val code = if (start >= 0 && end - start == 3) result.substring(start + 1, end) else result
                if (code.length == 2 && code.all { it in 'A'..'Z' }) continue
            }
            if (result != id) return result
        }
        return result
    }

    /** Prefer specific variants of a language, expand parents, then keep the last occurrence. */
    protected open fun processLocales(inputLocales: List<ULocale>): List<ULocale> {
        val sorted = ArrayList<ULocale>(inputLocales.size)
        for (locale in inputLocales) {
            val language = locale.getLanguage()
            val script = locale.getScript()
            val country = locale.getCountry()
            val variant = locale.getVariant()
            val insertion = sorted.indexOfFirst { existing ->
                if (existing.getLanguage() != language) return@indexOfFirst false
                val s = existing.getScript()
                val c = existing.getCountry()
                val v = existing.getVariant()
                if (s != script) {
                    s.isEmpty() && (c.isEmpty() && v.isEmpty() || c == country) ||
                        script.isEmpty() && country.isNotEmpty() && c.isEmpty()
                } else {
                    v.isEmpty() && (c != country && c.isEmpty() || v != variant)
                }
            }
            if (insertion == -1) sorted.add(locale) else sorted.add(insertion, locale)
        }
        val ordered = linkedSetOf<ULocale>()
        for (locale in sorted) {
            var current = locale
            while (true) {
                ordered.remove(current)
                ordered.add(current)
                current = current.getFallback() ?: break
                if (current.getLanguage().isEmpty()) break
            }
        }
        return ordered.toList()
    }

    private fun available(locales: Set<ULocale>, fallback: ULocale = ULocale.ROOT): ULocale =
        getLocales().firstOrNull { it in locales } ?: fallback

    protected open fun guessDateFormat(dateStyle: Int, timeStyle: Int): DateFormat {
        val locale = available(dateLocales)
        return when {
            timeStyle == DF_NONE -> DateFormat.getDateInstance(getCalendar(), dateStyle, locale)
            dateStyle == DF_NONE -> DateFormat.getTimeInstance(getCalendar(), timeStyle, locale)
            else -> DateFormat.getDateTimeInstance(getCalendar(), dateStyle, timeStyle, locale)
        }
    }

    protected open fun guessNumberFormat(style: Int): NumberFormat {
        val locale = available(numberLocales)
        return when (style) {
            NF_NUMBER -> NumberFormat.getInstance(locale)
            NF_SCIENTIFIC -> NumberFormat.getScientificInstance(locale)
            NF_INTEGER -> NumberFormat.getIntegerInstance(locale)
            NF_PERCENT -> NumberFormat.getPercentInstance(locale)
            NF_CURRENCY -> NumberFormat.getCurrencyInstance(locale).also { it.setCurrency(getCurrency()) }
            else -> throw IllegalArgumentException("Unknown number format style")
        }
    }

    protected open fun guessTerritory(): String {
        for (locale in getLocales()) {
            val country = locale.getCountry()
            if (country.isNotEmpty()) return country
        }
        val first = getLocale(0) ?: return "US"
        val language = first.getLanguage()
        val script = first.getScript()
        if (script.isNotEmpty()) languageTerritories["${language}_$script"]?.let { return it }
        return languageTerritories[language] ?: "US"
    }

    protected open fun guessCurrency(): Currency? = Currency.getInstance(ULocale("und-${getTerritory()}"))

    protected open fun guessLocales(): List<ULocale> =
        implicitLocales ?: processLocales(listOf(ULocale.getDefault())).also { implicitLocales = it }

    protected open fun guessCollator(): Collator = Collator.getInstance(available(collationLocales))

    protected open fun guessBreakIterator(type: Int): BreakIterator =
        BreakIterator.getBreakInstance(available(breakLocales), type)

    protected open fun guessTimeZone(): TimeZone {
        val region = getTerritory()
        val zone = territoryZones[region] ?: TimeZone.getAvailableIDs(region).let { ids ->
            ids.firstOrNull { '/' in it } ?: ids.firstOrNull() ?: "Etc/GMT"
        }
        return TimeZone.getTimeZone(zone)
    }

    protected open fun guessCalendar(): Calendar = Calendar.getInstance(getTimeZone(), available(calendarLocales, ULocale.US))

    companion object {
        const val NF_NUMBER = 0
        const val NF_CURRENCY = 1
        const val NF_PERCENT = 2
        const val NF_SCIENTIFIC = 3
        const val NF_INTEGER = 4

        const val DF_FULL = DateFormat.FULL
        const val DF_LONG = DateFormat.LONG
        const val DF_MEDIUM = DateFormat.MEDIUM
        const val DF_SHORT = DateFormat.SHORT
        const val DF_NONE = 4

        const val ID_LOCALE = 0
        const val ID_LANGUAGE = 1
        const val ID_SCRIPT = 2
        const val ID_TERRITORY = 3
        const val ID_VARIANT = 4
        const val ID_KEYWORD = 5
        const val ID_KEYWORD_VALUE = 6
        const val ID_CURRENCY = 7
        const val ID_CURRENCY_SYMBOL = 8
        const val ID_TIMEZONE = 9

        const val BI_CHARACTER = BreakIterator.KIND_CHARACTER
        const val BI_WORD = BreakIterator.KIND_WORD
        const val BI_LINE = BreakIterator.KIND_LINE
        const val BI_SENTENCE = BreakIterator.KIND_SENTENCE
        const val BI_TITLE = BreakIterator.KIND_TITLE

        private val genericLocales by lazy { ULocale.getAvailableLocales().toSet() }
        private val calendarLocales by lazy { Calendar.getAvailableULocales().toSet() }
        private val dateLocales by lazy { DateFormat.getAvailableULocales().orEmpty().toSet() }
        private val numberLocales by lazy { NumberFormat.getAvailableULocales().orEmpty().toSet() }
        private val collationLocales by lazy { Collator.getAvailableULocales().toSet() }
        private val breakLocales by lazy { BreakIterator.getAvailableULocales().toSet() }

        private val languageTerritories = mapOf(
            "af" to "ZA", "am" to "ET", "ar" to "SA", "as" to "IN", "ay" to "PE",
            "az" to "AZ", "bal" to "PK", "be" to "BY", "bg" to "BG", "bn" to "IN",
            "bs" to "BA", "ca" to "ES", "ch" to "MP", "cpe" to "SL", "cs" to "CZ",
            "cy" to "GB", "da" to "DK", "de" to "DE", "dv" to "MV", "dz" to "BT",
            "el" to "GR", "en" to "US", "es" to "ES", "et" to "EE", "eu" to "ES",
            "fa" to "IR", "fi" to "FI", "fil" to "PH", "fj" to "FJ", "fo" to "FO",
            "fr" to "FR", "ga" to "IE", "gd" to "GB", "gl" to "ES", "gn" to "PY",
            "gu" to "IN", "gv" to "GB", "ha" to "NG", "he" to "IL", "hi" to "IN",
            "ho" to "PG", "hr" to "HR", "ht" to "HT", "hu" to "HU", "hy" to "AM",
            "id" to "ID", "is" to "IS", "it" to "IT", "ja" to "JP", "ka" to "GE",
            "kk" to "KZ", "kl" to "GL", "km" to "KH", "kn" to "IN", "ko" to "KR",
            "kok" to "IN", "ks" to "IN", "ku" to "TR", "ky" to "KG", "la" to "VA",
            "lb" to "LU", "ln" to "CG", "lo" to "LA", "lt" to "LT", "lv" to "LV",
            "mai" to "IN", "men" to "GN", "mg" to "MG", "mh" to "MH", "mk" to "MK",
            "ml" to "IN", "mn" to "MN", "mni" to "IN", "mo" to "MD", "mr" to "IN",
            "ms" to "MY", "mt" to "MT", "my" to "MM", "na" to "NR", "nb" to "NO",
            "nd" to "ZA", "ne" to "NP", "niu" to "NU", "nl" to "NL", "nn" to "NO",
            "no" to "NO", "nr" to "ZA", "nso" to "ZA", "ny" to "MW", "om" to "KE",
            "or" to "IN", "pa" to "IN", "pau" to "PW", "pl" to "PL", "ps" to "PK",
            "pt" to "BR", "qu" to "PE", "rn" to "BI", "ro" to "RO", "ru" to "RU",
            "rw" to "RW", "sd" to "IN", "sg" to "CF", "si" to "LK", "sk" to "SK",
            "sl" to "SI", "sm" to "WS", "so" to "DJ", "sq" to "CS", "sr" to "CS",
            "ss" to "ZA", "st" to "ZA", "sv" to "SE", "sw" to "KE", "ta" to "IN",
            "te" to "IN", "tem" to "SL", "tet" to "TL", "th" to "TH", "ti" to "ET",
            "tg" to "TJ", "tk" to "TM", "tkl" to "TK", "tvl" to "TV", "tl" to "PH",
            "tn" to "ZA", "to" to "TO", "tpi" to "PG", "tr" to "TR", "ts" to "ZA",
            "uk" to "UA", "ur" to "IN", "uz" to "UZ", "ve" to "ZA", "vi" to "VN",
            "wo" to "SN", "xh" to "ZA", "zh" to "CN", "zh_Hant" to "TW", "zu" to "ZA",
            "aa" to "ET", "byn" to "ER", "eo" to "DE", "gez" to "ET", "haw" to "US",
            "iu" to "CA", "kw" to "GB", "sa" to "IN", "sh" to "HR", "sid" to "ET",
            "syr" to "SY", "tig" to "ER", "tt" to "RU", "wal" to "ET",
        )

        private val territoryZones = mapOf(
            "AQ" to "Antarctica/McMurdo", "AR" to "America/Buenos_Aires",
            "AU" to "Australia/Sydney", "BR" to "America/Sao_Paulo",
            "CA" to "America/Toronto", "CD" to "Africa/Kinshasa",
            "CL" to "America/Santiago", "CN" to "Asia/Shanghai",
            "EC" to "America/Guayaquil", "ES" to "Europe/Madrid",
            "GB" to "Europe/London", "GL" to "America/Godthab",
            "ID" to "Asia/Jakarta", "ML" to "Africa/Bamako",
            "MX" to "America/Mexico_City", "MY" to "Asia/Kuala_Lumpur",
            "NZ" to "Pacific/Auckland", "PT" to "Europe/Lisbon",
            "RU" to "Europe/Moscow", "UA" to "Europe/Kiev",
            "US" to "America/New_York", "UZ" to "Asia/Tashkent",
            "PF" to "Pacific/Tahiti", "FM" to "Pacific/Kosrae",
            "KI" to "Pacific/Tarawa", "KZ" to "Asia/Almaty",
            "MH" to "Pacific/Majuro", "MN" to "Asia/Ulaanbaatar",
            "SJ" to "Arctic/Longyearbyen", "UM" to "Pacific/Midway",
        )
    }
}
