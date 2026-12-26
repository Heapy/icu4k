// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.impl.RBBIDataWrapper
import kotlin.test.*

class BreakDataDumpTest {
    @Test fun dumpIncludesSourceAndCategories() {
        val rules = RuleBasedBreakIterator("[a-z]+ {100}; .;")
        val dump = buildString { rules.dump(this) }
        assertContains(dump, "Forward State Table\n")
        assertContains(dump, "Reverse State Table\n")
        assertContains(dump, "Character Categories\n")
        assertContains(dump, " 61-7a")
        assertTrue(dump.endsWith("Source Rules: $rules\n"))
        assertTrue(RBBIDataWrapper.equals(null, null))
        assertFalse(RBBIDataWrapper.equals(rules.fRData.fFTable, null))
        assertEquals("   -3", RBBIDataWrapper.intToString(-3, 5))
        assertEquals("  z", RBBIDataWrapper.charToString('z', 3))
        assertEquals("ffffffff", RBBIDataWrapper.intToHexString(-1, 0))
    }
}
