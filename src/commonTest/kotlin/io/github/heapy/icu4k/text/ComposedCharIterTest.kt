// SPDX-License-Identifier: Unicode-3.0
@file:Suppress("DEPRECATION")

package io.github.heapy.icu4k.text

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ComposedCharIterTest {
    @Test
    fun lookaheadAndCompatibilityMappings() {
        val canonical = ComposedCharIter()
        assertEquals("", canonical.decomposition())
        assertTrue(canonical.hasNext())
        assertTrue(canonical.hasNext())
        assertEquals("A\u0300", canonical.decomposition())
        assertEquals('À', canonical.next())
        assertEquals('Á', canonical.next())
        assertEquals("A\u0301", canonical.decomposition())
        val compatibility = ComposedCharIter(true, 1)
        assertEquals('\u00a0', compatibility.next())
        assertEquals(" ", compatibility.decomposition())
    }
}
