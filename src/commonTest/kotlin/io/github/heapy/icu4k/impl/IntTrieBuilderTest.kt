package io.github.heapy.icu4k.impl

import io.github.heapy.icu4k.util.BinaryBuffer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IntTrieBuilderTest {
    @Test fun changingPartOfASharedBlockPreservesItsNeighboursAndTheCopy() {
        val builder = IntTrieBuilder(null, 4096, 9, 0, false)
        assertTrue(builder.setRange(32, 160, 5, true))
        val copy = IntTrieBuilder(builder)
        assertTrue(builder.setRange(63, 65, 8, true))
        assertTrue(builder.setRange(0, 192, 7, false))
        for (c in 0..192) {
            assertEquals(if (c in 32..159) 5 else 9, copy.getValue(c))
            assertEquals(when (c) {
                in 63..64 -> 8
                in 32..159 -> 5
                192 -> 9
                else -> 7
            }, builder.getValue(c))
        }
        assertFalse(builder.setRange(20, 19, 3, true))
        assertFalse(builder.setValue(0x110000, 3))
    }

    @Test fun binaryFormsRetainSurrogateCodePointsSeparatelyFromFoldedOffsets() {
        val builder = IntTrieBuilder(null, 4096, 0, 0, true)
        val entries = mapOf(65 to 47, 0xd800 to 6, 0x10000 to 3, 0x10ffff to 0x1ffff)
        for ((cp, v) in entries) assertTrue(builder.setValue(cp, v))
        val fold = TrieBuilder.DataManipulate { _, offset -> offset }
        val length = builder.serialize(null, true, fold)
        val bytes = BinaryBuffer(ByteArray(length))
        assertEquals(length, builder.serialize(bytes, true, fold))
        bytes.position = 0
        val chars = CharTrie(bytes, null)
        val ints = builder.serialize(fold, null)
        for ((cp, v) in entries) {
            assertEquals(v and 0xffff, chars.getCodePointValue(cp).code)
            assertEquals(v, ints.getCodePointValue(cp))
        }
        assertEquals(47, chars.getLatin1LinearValue('A').code)
        assertEquals(0, ints.getCodePointValue(0x10001))
        assertFalse(builder.setValue(65, 0))
        assertEquals(0, builder.getValue(65))
    }
}
