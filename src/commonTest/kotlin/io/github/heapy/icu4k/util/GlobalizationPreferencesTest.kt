// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

import io.github.heapy.icu4k.impl.ICUData
import io.github.heapy.icu4k.text.BreakIterator
import io.github.heapy.icu4k.text.NumberFormat
import io.github.heapy.icu4k.text.SimpleDateFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GlobalizationPreferencesTest {
    @Test
    fun languagePrioritiesAndOverrides() {
        val prefs = GlobalizationPreferences().setLocales("fr-CA, fr-FR;q=0.7, en-US;q=0.9, de;q=0")
        assertEquals(listOf("fr_CA", "en_US", "en", "fr_FR", "fr"), prefs.getLocales().map { it.getName() })
        assertNull(prefs.getLocale(-1))
        assertNull(prefs.getLocale(5))
        assertEquals("CA", prefs.getTerritory())
        assertEquals("CAD", prefs.getCurrency()?.getCurrencyCode())
        assertEquals("America/Toronto", prefs.getTimeZone().getID())
        prefs.setTerritory("JP")
        assertEquals("JPY", prefs.getCurrency()?.getCurrencyCode())
        prefs.setCurrency(Currency.getInstance("EUR"))
        assertEquals("EUR", prefs.getNumberFormat(GlobalizationPreferences.NF_CURRENCY).getCurrency()?.getCurrencyCode())
        prefs.reset().setLocale(ULocale("zh_Hant"))
        assertEquals("TW", prefs.getTerritory())
        assertEquals("TWD", prefs.getCurrency()?.getCurrencyCode())
        assertEquals("Asia/Taipei", prefs.getTimeZone().getID())
    }

    @Test
    fun frozenOverridesDoNotShareMutableSlotsWithCopies() {
        val prefs = GlobalizationPreferences().setLocale(ULocale.US)
        val format = NumberFormat.getNumberInstance(ULocale.US)
        val calendar = GregorianCalendar()
        val zone = TimeZone.getTimeZone("Europe/Warsaw")
        prefs.setNumberFormat(0, format).setDateFormat(3, 4, SimpleDateFormat("yyyy", ULocale.US))
            .setTimeZone(zone).setCalendar(calendar).setBreakIterator(0, BreakIterator.getCharacterInstance(ULocale.US))
            .freeze()
        format.setMaximumFractionDigits(0)
        zone.setID("changed")
        assertFailsWith<UnsupportedOperationException> { prefs.reset() }
        assertFailsWith<UnsupportedOperationException> { prefs.setLocale(ULocale.FRANCE) }
        val copy = prefs.cloneAsThawed()
        assertFalse(copy.isFrozen())
        copy.setNumberFormat(0, NumberFormat.getPercentInstance(ULocale.US))
        copy.setDateFormat(3, 4, SimpleDateFormat("MM", ULocale.US))
        copy.setBreakIterator(0, BreakIterator.getWordInstance(ULocale.US))
        assertEquals("150%", copy.getNumberFormat(0).format(1.5))
        assertEquals("1.5", prefs.getNumberFormat(0).format(1.5))
        assertEquals("1970", prefs.getDateFormat(3, 4).format(Date(0)))
        assertEquals("Europe/Warsaw", prefs.getCalendar().getTimeZone()?.getID())
        val iter = prefs.getBreakIterator(0)
        iter.setText("abc")
        assertEquals(1, iter.next())
        assertTrue(prefs.isFrozen())
    }

    @Test
    fun localeResourcesAndServiceValidation() {
        val prefs = GlobalizationPreferences().setLocales(arrayOf(ULocale("ru"), ULocale.US))
        assertEquals("ru", prefs.getBreakIterator(0).getLocale(ULocale.VALID_LOCALE)?.getName())
        assertEquals("ru", prefs.getResourceBundle(ICUData.ICU_LANG_BASE_NAME).getULocale().getName())
        assertEquals("Германия", prefs.getDisplayName("DE", GlobalizationPreferences.ID_TERRITORY))
        assertNotNull(prefs.getCollator())
        assertFailsWith<MissingResourceException> { prefs.getResourceBundle("invalid.bundle.name") }
        assertFailsWith<IllegalArgumentException> { prefs.getBreakIterator(5) }
        assertFailsWith<IllegalArgumentException> { prefs.getNumberFormat(-1) }
        assertFailsWith<IllegalArgumentException> { prefs.getDateFormat(4, 4) }
        assertFailsWith<IllegalArgumentException> { prefs.getDisplayName("x", 10) }
    }
}
