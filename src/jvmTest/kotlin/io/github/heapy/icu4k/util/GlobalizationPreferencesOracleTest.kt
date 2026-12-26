// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

import com.ibm.icu.util.GlobalizationPreferences as Source
import com.ibm.icu.util.ULocale as JLocale
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class GlobalizationPreferencesOracleTest {
    @Test
    fun specificityFallbackAndLastOccurrence() {
        val choices = listOf(
            "en", "en_US", "en_GB", "en_Latn", "en_Latn_US", "en_US_POSIX", "zh", "zh_TW",
            "zh_Hant_TW", "zh_Hant", "zh_Hans_CN", "fr_CA", "fr", "it_IT", "es_419", "de@currency=USD", "",
        )
        val random = Random(783)
        repeat(500) {
            val names = List(random.nextInt(1, 15)) { choices.random(random) }
            val a = Source().setLocales(names.map(::JLocale))
            val b = GlobalizationPreferences().setLocales(names.map(::ULocale))
            assertEquals(a.locales.map { it.name }, b.getLocales().map { it.getName() }, names.toString())
            assertEquals(a.territory, b.getTerritory(), names.toString())
        }
    }

    @Test
    fun serviceDefaultsAndDisplayNames() {
        val labels = listOf("fr_CA", "ja", "Latn", "CH", "POSIX", "calendar", "calendar=gregorian", "EUR", "USD", "America/Chicago")
        val date = Date(1704123456000)
        for (langs in listOf(
            "en-US", "fr-CA, fr;q=0.8, en;q=0.2", "es, de-CH", "zh-Hant", "ru", "ja", "pt-BR", "pl-PL",
            "de-AT", "ar-EG", "zz-ZZ, it", "th-TH", "en-GB", "he-IL", "hi-IN", "ko-KR", "nl-NL",
        )) {
            val a = Source().setLocales(langs)
            val b = GlobalizationPreferences().setLocales(langs)
            assertEquals(a.locales.map { it.name }, b.getLocales().map { it.getName() }, langs)
            assertEquals(a.territory, b.getTerritory(), langs)
            assertEquals(a.currency?.currencyCode, b.getCurrency()?.getCurrencyCode(), langs)
            assertEquals(a.timeZone.id, b.getTimeZone().getID(), langs)
            assertEquals(a.calendar.type, b.getCalendar().getType(), langs)
            assertEquals(a.collator.compare("z", "ä"), b.getCollator().compare("z", "ä"), langs)
            for (i in 0..4) {
                val expected = a.getBreakIterator(i).getLocale(JLocale.VALID_LOCALE)
                val actual = b.getBreakIterator(i).getLocale(ULocale.VALID_LOCALE)
                assertEquals(expected?.name, actual?.getName(), "$langs break $i")
                assertEquals(a.getNumberFormat(i).format(12345.6), b.getNumberFormat(i).format(12345.6), "$langs number $i")
                val time = if (i == 4) 1 else 4
                assertEquals(a.getDateFormat(i, time).format(date), b.getDateFormat(i, time).format(date), "$langs date $i")
            }
            for ((type, id) in labels.withIndex()) {
                assertEquals(a.getDisplayName(id, type), b.getDisplayName(id, type), "$langs $type $id")
            }
        }
    }
}
