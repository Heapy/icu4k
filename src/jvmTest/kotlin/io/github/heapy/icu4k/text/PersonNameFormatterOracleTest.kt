// SPDX-License-Identifier: Unicode-3.0
@file:Suppress("DEPRECATION")

package io.github.heapy.icu4k.text

import com.ibm.icu.text.PersonName as JName
import com.ibm.icu.text.PersonNameFormatter as JFormat
import com.ibm.icu.text.SimplePersonName as JSimple
import io.github.heapy.icu4k.text.PersonName.FieldModifier
import io.github.heapy.icu4k.text.PersonName.NameField
import io.github.heapy.icu4k.text.PersonNameFormatter.*
import io.github.heapy.icu4k.util.ULocale
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class PersonNameFormatterOracleTest {
    private fun names(locale: String?, given: String, surname: String?, extra: Boolean): Pair<PersonName, JName> {
        val b = SimplePersonName.builder().setLocale(locale?.let(::ULocale))
        val j = JSimple.builder().setLocale(locale?.let(Locale::forLanguageTag))
        fun field(id: NameField, value: String, vararg modifiers: FieldModifier) {
            b.addField(id, modifiers.toList(), value)
            j.addField(JName.NameField.valueOf(id.name), modifiers.map { JName.FieldModifier.valueOf(it.name) }, value)
        }
        field(NameField.GIVEN, given)
        if (surname != null) field(NameField.SURNAME, surname)
        if (extra) {
            field(NameField.GIVEN, "Sam", FieldModifier.INFORMAL)
            field(NameField.GIVEN2, "Elliot")
            field(NameField.TITLE, "Dr.")
            field(NameField.GENERATION, "Jr.")
            field(NameField.CREDENTIALS, "PhD")
        }
        return b.build() to j.build()
    }

    @Test
    fun compareCldrPatternsAndLocaleSwitching() {
        val samples = listOf(
            names("en", "Samuel", "Hart", true), names(null, "Ada", null, false),
            names("fr", "Jean-Luc", "de la Tour", false), names("hu", "Ágnes", "Nagy", false),
            names("ja", "真理", "田中", false), names("zh", "明", "王", false),
            names("ru", "Анна", "Иванова", false), names("ar", "زيد", "حسن", false),
        )
        for (locale in listOf("en", "fr", "ja", "zh", "de", "hu", "ru", "ar", "ko", "vi", "es", "nl")) {
            for (i in 0 until 144) {
                val length = Length.entries[i % 4]
                val formality = Formality.entries[(i / 4) % 3]
                val usage = Usage.entries[(i / 12) % 3]
                val order = DisplayOrder.entries[i / 36]
                val upper = i % 2 == 0
                val j = JFormat.builder().setLocale(Locale.forLanguageTag(locale)).setLength(JFormat.Length.valueOf(length.name))
                    .setUsage(JFormat.Usage.valueOf(usage.name)).setFormality(JFormat.Formality.valueOf(formality.name))
                    .setDisplayOrder(JFormat.DisplayOrder.valueOf(order.name)).setSurnameAllCaps(upper).build()
                val k = PersonNameFormatter.builder().setLocale(ULocale(locale)).setLength(length).setUsage(usage)
                    .setFormality(formality).setDisplayOrder(order).setSurnameAllCaps(upper).build()
                for ((name, source) in samples) {
                    assertEquals(j.formatToString(source), k.formatToString(name), "$j $source upper=$upper")
                }
                assertEquals(j.toString(), k.toBuilder().build().toString())
            }
        }
    }
}
