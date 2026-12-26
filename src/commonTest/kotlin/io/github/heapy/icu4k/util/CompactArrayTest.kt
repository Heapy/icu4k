@file:Suppress("DEPRECATION")
package io.github.heapy.icu4k.util

import kotlin.test.*

class CompactArrayTest {
    @Test fun byteMapsShareBlocksAfterCompactionAndSeparateAfterMutation() {
        val bytes = CompactByteArray(-1)
        bytes.setElementAt('A', 'Z', 2)
        bytes.setElementAt('\uffff', 5)
        val before = bytes.clone()
        bytes.compact()
        assertEquals(before, bytes)
        assertEquals(384, bytes.getValueArray().size)
        val copy = bytes.clone()
        bytes.setElementAt('B', 9)
        assertEquals(2.toByte(), copy.elementAt('B'))
        assertEquals(9.toByte(), bytes.elementAt('B'))
        assertEquals((-1).toByte(), bytes.elementAt('a'))
        assertEquals(5.toByte(), bytes.elementAt('\uffff'))
        assertNotEquals(bytes, before)
    }

    @Test fun charMapsReuseAnOverlappingBlockAndRejectInvalidIndexTables() {
        val chars = CompactCharArray()
        for (i in 0..31) {
            chars.setElementAt(i.toChar(), (65 + i).toChar())
            chars.setElementAt((i + 32).toChar(), (66 + i).toChar())
        }
        val fast = chars.clone()
        fast.compact(false)
        chars.compact()
        assertEquals(fast, chars)
        assertEquals(1, chars.getIndexArray()[1].code)
        assertTrue(chars.getValueArray().size < fast.getValueArray().size)
        val copy = chars.clone()
        copy.setElementAt(' ', '*')
        assertEquals('B', chars.elementAt(' '))
        assertEquals('*', copy.elementAt(' '))
        assertFailsWith<IllegalArgumentException> { CompactCharArray(CharArray(1), CharArray(32)) }
        assertFailsWith<IllegalArgumentException> { CompactByteArray(CharArray(512) { '\uffff' }, ByteArray(128)) }
    }
}
