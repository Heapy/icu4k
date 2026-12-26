// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import com.ibm.icu.impl.TimeZoneGenericNames as JNames
import com.ibm.icu.util.TimeZone as JZone
import com.ibm.icu.util.ULocale as JLocale
import io.github.heapy.icu4k.impl.TimeZoneGenericNames.GenericNameType
import io.github.heapy.icu4k.text.TimeZoneNames
import io.github.heapy.icu4k.util.TimeZone
import io.github.heapy.icu4k.util.ULocale
import java.io.*
import java.util.EnumSet
import kotlin.test.*

class TimeZoneGenericNamesOracleTest {
    @Test fun formatAndParseGenericNames() {
        val javaTypes = EnumSet.allOf(JNames.GenericNameType::class.java)
        val types = GenericNameType.entries.toSet()
        fun key(m: JNames.GenericMatchInfo?) = m?.let { listOf(it.nameType().name, it.tzID(), it.timeType().name, it.matchLength()) }
        fun key(m: TimeZoneGenericNames.GenericMatchInfo?) =
            m?.let { listOf(it.nameType()?.name, it.tzID(), it.timeType()?.name, it.matchLength()) }
        for (locale in listOf("en_US", "fr_CA", "zh_TW", "es", "de", "ru", "ja", "ar")) {
            val java = JNames.getInstance(JLocale(locale))
            val kotlin = TimeZoneGenericNames.getInstance(ULocale(locale))
            val texts = linkedSetOf<String>()
            for (id in listOf("US/Pacific", "Asia/Tokyo", "Africa/Dakar", "Europe/London", "Europe/Paris",
                "Pacific/Apia", "America/Toronto", "GMT+04:30")) {
                for (time in listOf(0L, 1719792000000L)) for (type in GenericNameType.entries) {
                    val expected = java.getDisplayName(JZone.getTimeZone(id), JNames.GenericNameType.valueOf(type.name), time)
                    assertEquals(expected, kotlin.getDisplayName(TimeZone.getTimeZone(id), type, time), "$locale $id $type")
                    expected?.let { texts.add("!$it?") }
                }
            }
            for (text in texts) {
                assertEquals(key(java.findBestMatch(text, 1, javaTypes)), key(kotlin.findBestMatch(text, 1, types)), text)
                assertEquals(java.find(text, 1, javaTypes)?.map { key(it) }, kotlin.find(text, 1, types)?.map { key(it) }, text)
            }
        }
    }

    @Test fun serializationRestoresNamesAndDiscardsTransientPatterns() {
        val names = TimeZoneGenericNames(ULocale.US, TimeZoneNames.getInstance(ULocale.US))
        names.setFormatPattern(TimeZoneGenericNames.Pattern.REGION_FORMAT, "X{0}").freeze()
        val out = ByteArrayOutputStream()
        ObjectOutputStream(out).use { it.writeObject(names) }
        val copy = ObjectInputStream(out.toByteArray().inputStream()).use { it.readObject() } as TimeZoneGenericNames
        assertFalse(copy.isFrozen())
        assertEquals("United Kingdom Time", copy.getGenericLocationName("Europe/London"))
    }
}
