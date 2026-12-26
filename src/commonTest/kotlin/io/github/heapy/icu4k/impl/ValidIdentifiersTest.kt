// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import io.github.heapy.icu4k.impl.ValidIdentifiers.Datasubtype
import io.github.heapy.icu4k.impl.ValidIdentifiers.Datatype
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ValidIdentifiersTest {
    @Test
    fun casingRangesAndStatusRestrictions() {
        val regular = setOf(Datasubtype.regular)
        val all = Datasubtype.entries.toSet()
        assertEquals(Datasubtype.regular, ValidIdentifiers.isValid(Datatype.language, regular, "EN"))
        assertEquals(Datasubtype.regular, ValidIdentifiers.isValid(Datatype.currency, regular, "EuR"))
        assertEquals(Datasubtype.regular, ValidIdentifiers.isValid(Datatype.script, regular, "Latn"))
        assertEquals(Datasubtype.macroregion, ValidIdentifiers.isValid(Datatype.region, all, "001"))
        assertEquals(Datasubtype.unknown, ValidIdentifiers.isValid(Datatype.region, all, "ZZ"))
        assertEquals(Datasubtype.deprecated, ValidIdentifiers.isValid(Datatype.language, all, "iw"))
        assertNull(ValidIdentifiers.isValid(Datatype.language, regular, "iw"))
        assertNull(ValidIdentifiers.isValid(Datatype.x, all, "unknown"))
        assertEquals(Datasubtype.regular, ValidIdentifiers.isValid(Datatype.subdivision, regular, "US", "ca"))
        assertEquals(Datasubtype.regular, ValidIdentifiers.isValid(Datatype.subdivision, regular, "us-CA"))
    }

    @Test
    fun splitMixedSubdivisionKeys() {
        val set = ValidIdentifiers.ValiditySet(setOf("123abc", "us-ca", "usma", "ca-bc"), true)
        assertTrue(set.contains("123", "abc"))
        assertTrue("us-ca" in set)
        assertTrue(set.contains("us", "ma"))
        assertFalse("ca-ma" in set)
        assertFalse("invalid" in set)
        assertNull(set.regularData)
    }
}
