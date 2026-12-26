package io.github.heapy.icu4k.impl

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PropsVectorsTest {
    @Test fun overlappingUpdatesSplitInclusiveRangesAndPreserveUnmaskedBits() {
        val vectors = PropsVectors(2)
        vectors.setValue(20, 59, 0, 0x5a, -1)
        vectors.setValue(25, 30, 0, 0xc3, 15)
        vectors.setValue(29, 59, 1, 0xff, 0x80)
        assertEquals(29, vectors.getRowStart(3))
        assertEquals(30, vectors.getRowEnd(3))
        assertContentEquals(intArrayOf(0x53, 0x80), vectors.getRow(3))
        assertEquals(0x5a, vectors.getValue(31, 0))
        assertEquals(0, vectors.getValue(60, 1))
        assertFailsWith<IllegalStateException> { vectors.getCompactedArray() }
    }

    @Test fun equalVectorsShareOffsetsAcrossPlanesAndDefaultsRemainDistinct() {
        val vectors = PropsVectors(2)
        vectors.setValue(7, 9, 0, 21, -1)
        vectors.setValue(0x1f600, 0x1f600, 0, 21, -1)
        vectors.setValue(PropsVectors.INITIAL_VALUE_CP, PropsVectors.INITIAL_VALUE_CP, 1, 17, -1)
        vectors.setValue(PropsVectors.ERROR_VALUE_CP, PropsVectors.ERROR_VALUE_CP, 1, 23, -1)
        val trie = vectors.compactToTrieWithRowIndexes()
        assertEquals(4, vectors.getCompactedRows())
        assertEquals(2, vectors.getCompactedColumns())
        assertContentEquals(intArrayOf(0, 0, 0, 17, 0, 23, 21, 0), vectors.getCompactedArray())
        assertEquals(6, trie.getCodePointValue(7))
        assertEquals(6, trie.getCodePointValue(0x1f600))
        assertEquals(0, trie.getCodePointValue(0x10ffff))
        assertEquals(2, trie.getCodePointValue(-1))
        assertFailsWith<IllegalStateException> { vectors.setValue(0, 1, 0, 3, -1) }
    }
}
