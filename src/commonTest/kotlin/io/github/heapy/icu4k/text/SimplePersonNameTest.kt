// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.text.PersonName.FieldModifier.*
import io.github.heapy.icu4k.text.PersonName.NameField.*
import io.github.heapy.icu4k.text.PersonName.PreferredOrder
import io.github.heapy.icu4k.util.ULocale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SimplePersonNameTest {
    @Test
    fun surnameCompositionAndBuilderSnapshot() {
        val b = SimplePersonName.builder().setLocale(ULocale("nl")).setPreferredOrder(PreferredOrder.SURNAME_FIRST)
            .addField(SURNAME, listOf(PREFIX), "van").addField(SURNAME, listOf(CORE), "Dijk")
        val n = b.build()
        b.addField(SURNAME, null, "other")
        assertEquals(ULocale("nl"), n.getNameLocale())
        assertEquals(PreferredOrder.SURNAME_FIRST, n.getPreferredOrder())
        assertEquals("van Dijk", n.getFieldValue(SURNAME, mutableSetOf()))
        assertEquals("Dijk", n.getFieldValue(SURNAME, mutableSetOf(CORE)))
        assertNull(n.getFieldValue(GIVEN, mutableSetOf()))
    }

    @Test
    fun removesOnlyMatchedModifiers() {
        val n = SimplePersonName.builder().addField(GIVEN, null, "Anne")
            .addField(GIVEN, listOf(INFORMAL), "Annie")
            .addField(GIVEN, listOf(INFORMAL, ALL_CAPS, INFORMAL), "ANNIE").build()
        val modifiers = mutableSetOf(GENITIVE, ALL_CAPS, INFORMAL)
        assertEquals("ANNIE", n.getFieldValue(GIVEN, modifiers))
        assertEquals(setOf(GENITIVE), modifiers.toSet())
        modifiers.clear()
        modifiers.add(INFORMAL)
        assertEquals("Annie", n.getFieldValue(GIVEN, modifiers))
        assertTrue(modifiers.isEmpty())
        assertFailsWith<IllegalArgumentException> { PersonName.NameField.forString("Given") }
        assertFailsWith<IllegalArgumentException> { PersonName.FieldModifier.forString("allcaps") }
    }
}
