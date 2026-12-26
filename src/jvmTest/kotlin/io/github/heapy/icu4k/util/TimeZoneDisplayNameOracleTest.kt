// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

import com.ibm.icu.util.TimeZone as SourceZone
import com.ibm.icu.util.ULocale as SourceLocale
import kotlin.test.Test
import kotlin.test.assertEquals

class TimeZoneDisplayNameOracleTest {
    @Test fun allLocaleLayouts() {
        for (locale in SourceLocale.getAvailableLocales() + SourceLocale("xx_YY")) {
            val actual = ULocale(locale.name)
            assertEquals(locale.characterOrientation, actual.getCharacterOrientation(), locale.name)
            assertEquals(locale.lineOrientation, actual.getLineOrientation(), locale.name)
        }
    }

    @Test fun timeZoneNamesAndOffsets() {
        val ids = listOf("Europe/Warsaw", "Asia/Kathmandu", "US/Eastern", "Africa/Cairo",
            "Pacific/Chatham", "Australia/Lord_Howe", "GMT+04:23", "Etc/Unknown")
        for (name in listOf("en_US", "fr_CA", "ru", "ar", "zh_TW", "es_MX", "fa", "de")) {
            val source = SourceLocale(name)
            val actual = ULocale(name)
            for (id in if (name == "en_US") SourceZone.getAvailableIDs().toList() + ids else ids) {
                val zone = TimeZone.getTimeZone(id)
                val original = SourceZone.getTimeZone(id)
                assertEquals(original.getDisplayName(source), zone.getDisplayName(source.toLocale()), "$name $id")
                for (dst in listOf(true, false)) for (style in 0..7) {
                    val expected = original.getDisplayName(dst, style, source)
                    assertEquals(expected, zone.getDisplayName(dst, style, actual), "$name $id $dst $style")
                    assertEquals(expected, zone.getDisplayName(dst, style, source.toLocale()), "$name $id $dst $style")
                }
            }
        }
    }
}
