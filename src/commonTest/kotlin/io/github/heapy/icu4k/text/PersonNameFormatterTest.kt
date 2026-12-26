// SPDX-License-Identifier: Unicode-3.0
@file:Suppress("DEPRECATION")

package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.text.PersonName.NameField.*
import io.github.heapy.icu4k.text.PersonNameFormatter.*
import io.github.heapy.icu4k.util.ULocale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PersonNameFormatterTest {
    private val en = ULocale("en")
    private val author = SimplePersonName.builder().setLocale(en)
        .addField(GIVEN, null, "Jean-Luc").addField(SURNAME, null, "Picard").build()

    @Test
    fun choicesAndBuilderCopies() {
        val f = PersonNameFormatter.builder().setLocale(en).setLength(Length.LONG)
            .setFormality(Formality.FORMAL).build()
        assertEquals("Jean-Luc Picard", f.formatToString(author))
        assertEquals("Jean-Luc PICARD", f.toBuilder().setSurnameAllCaps(true).build().formatToString(author))
        assertEquals("Picard, Jean-Luc", f.toBuilder().setDisplayOrder(DisplayOrder.SORTING).build().formatToString(author))
        assertEquals("Jean-Luc Picard", f.formatToString(author))
    }

    @Test
    fun initialsMonogramsAndPunctuation() {
        fun custom(vararg patterns: String) = PersonNameFormatter(en, arrayOf(*patterns), null, null, null)
        assertEquals("J.-L. Picard", custom("{given-initial-retain} {surname}").formatToString(author))
        assertEquals("J. L. Picard", custom("{given-initial} {surname}").formatToString(author))
        assertEquals("Jean-Luc Picard", custom("{given}", "{title} {given} {given2} {surname}, {credentials}")
            .formatToString(author))
        val single = SimplePersonName.builder().addField(GIVEN, null, "A\u0301da").build()
        assertEquals("A\u0301", custom("{surname-monogram}").formatToString(single))
        assertEquals("{Jean-Luc}", custom("\\{{given}\\}").formatToString(author))
        for (invalid in listOf("{}", "{bad}", "{given-bad}", "{{given}", "x}")) {
            assertFailsWith<IllegalArgumentException>(invalid) { custom(invalid) }
        }
    }

    @Test
    fun eastAsianNamesPreserveNativeOrder() {
        val name = SimplePersonName.builder().setLocale(ULocale("ja")).addField(SURNAME, null, "田中")
            .addField(GIVEN, null, "真理").build()
        val f = PersonNameFormatter.builder().setLocale(en).setLength(Length.LONG).build()
        assertEquals("田中真理", f.formatToString(name))
    }
}
