package io.github.heapy.icu4k.impl

import com.ibm.icu.impl.PropsVectors as Source
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class PropsVectorsOracleTest {
    @Test fun maskedUpdatesSplitsAndCompactRowsMatchSource() {
        val rand = Random(474)
        for (columns in listOf(1, 3, 8)) {
            val left = Source(columns)
            val right = PropsVectors(columns)
            val events = mutableListOf<List<Int>>()
            val actual = mutableListOf<List<Int>>()
            repeat(3500) {
                val start = rand.nextInt(0x110000)
                val end = (start + rand.nextInt(180)).coerceAtMost(0x10ffff)
                val col = rand.nextInt(columns)
                val value = rand.nextInt()
                val mask = if (it % 5 == 0) -1 else 1 shl (it % 32)
                left.setValue(start, end, col, value, mask)
                right.setValue(start, end, col, value, mask)
                for (cp in intArrayOf(start - 1, start, end, end + 1)) {
                    assertEquals(left.getValue(cp, col), right.getValue(cp, col))
                }
            }
            left.setValue(0x110001, 0x110001, 0, -1, -1)
            right.setValue(0x110001, 0x110001, 0, -1, -1)
            var i = 0
            while (true) {
                assertEquals(left.getRowStart(i), right.getRowStart(i))
                assertEquals(left.getRowEnd(i), right.getRowEnd(i))
                assertContentEquals(left.getRow(i), right.getRow(i))
                if (left.getRowEnd(i++) == 0x110001) break
            }
            left.compact(object : Source.CompactHandler {
                override fun setRowIndexForRange(start: Int, end: Int, rowIndex: Int) { events.add(listOf(start, end, rowIndex)) }
                override fun setRowIndexForErrorValue(rowIndex: Int) { events.add(listOf(-1, rowIndex)) }
                override fun setRowIndexForInitialValue(rowIndex: Int) { events.add(listOf(-2, rowIndex)) }
                override fun startRealValues(rowIndex: Int) { events.add(listOf(-3, rowIndex)) }
            })
            right.compact(object : PropsVectors.CompactHandler {
                override fun setRowIndexForRange(start: Int, end: Int, rowIndex: Int) { actual.add(listOf(start, end, rowIndex)) }
                override fun setRowIndexForErrorValue(rowIndex: Int) { actual.add(listOf(-1, rowIndex)) }
                override fun setRowIndexForInitialValue(rowIndex: Int) { actual.add(listOf(-2, rowIndex)) }
                override fun startRealValues(rowIndex: Int) { actual.add(listOf(-3, rowIndex)) }
            })
            assertEquals(events, actual)
            assertEquals(left.compactedRows, right.getCompactedRows())
            assertEquals(left.compactedColumns, right.getCompactedColumns())
            assertContentEquals(left.compactedArray, right.getCompactedArray())
        }
    }

    @Test fun compactedTrieAndSpecialRowsMatchSourceForAllCodePoints() {
        val rand = Random(42)
        val a = Source(3)
        val b = PropsVectors(3)
        repeat(850) {
            val start = rand.nextInt(0x110000)
            val end = minOf(start + rand.nextInt(5000), 0x10ffff)
            val value = rand.nextInt(42)
            a.setValue(start, end, it % 3, value, -1)
            b.setValue(start, end, it % 3, value, -1)
        }
        for (cp in 0x110000..0x110001) {
            a.setValue(cp, cp, 0, -cp, -1)
            b.setValue(cp, cp, 0, -cp, -1)
        }
        val left = a.compactToTrieWithRowIndexes()
        val right = b.compactToTrieWithRowIndexes()
        assertContentEquals(a.compactedArray, b.getCompactedArray())
        assertEquals(left.serializedDataSize, right.getSerializedDataSize())
        for (cp in -1..0x110001) {
            if (left.getCodePointValue(cp) != right.getCodePointValue(cp)) {
                assertEquals(left.getCodePointValue(cp), right.getCodePointValue(cp), "cp=$cp")
            }
        }
    }
}
