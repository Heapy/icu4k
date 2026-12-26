// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import io.github.heapy.icu4k.text.ReplaceableString
import io.github.heapy.icu4k.text.Transliterator.Position
import kotlin.test.*

class UtilityExtensionsTest {
    @Test fun contextAndActiveRanges() {
        val text = ReplaceableString("xabcdy")
        assertEquals("{a|bc|d}", UtilityExtensions.formatInput(text, Position(1, 5, 2, 4)))
        val out = StringBuilder("before")
        assertSame(out, UtilityExtensions.formatInput(out, text, Position(0, 0, 0, 0)))
        assertEquals("before{||}", out.toString())
        assertEquals("INVALID Position {cs=1, s=2, l=4, cl=7} on xabcdy",
            UtilityExtensions.formatInput(text, Position(1, 7, 2, 4)))
    }

    @Test fun assertionMessages() {
        Assert.assrt("valid", true)
        Assert.assrt(true)
        assertEquals("assert failed", assertFailsWith<IllegalStateException> { Assert.assrt(false) }.message)
        assertEquals("assert 'name' failed", assertFailsWith<IllegalStateException> { Assert.assrt("name", false) }.message)
        assertEquals("failure 'null'", assertFailsWith<IllegalStateException> { Assert.fail(null as String?) }.message)
        val cause = IllegalArgumentException("err")
        assertEquals("failure '$cause'", assertFailsWith<IllegalStateException> { Assert.fail(cause) }.message)
    }
}
