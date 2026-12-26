package io.github.heapy.icu4k.impl

import com.ibm.icu.impl.IntTrieBuilder as SourceBuilder
import com.ibm.icu.impl.TrieBuilder as SourceBase
import io.github.heapy.icu4k.util.BinaryBuffer
import java.io.ByteArrayOutputStream
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class IntTrieBuilderOracleTest {
    @Test fun randomizedRangesCopiesAndBinaryFormsMatchSource() {
        val random = Random(31)
        for (linear in listOf(false, true)) for (initial in listOf(0, -7, 42)) {
            val a = SourceBuilder(null, 100000, initial, 0, linear)
            val b = IntTrieBuilder(null, 100000, initial, 0, linear)
            repeat(400) {
                val start = random.nextInt(if (it % 3 == 0) 65536 else 0x110000)
                val end = minOf(start + random.nextInt(3000), 0x110000)
                val value = if (it % 5 == 0) initial else random.nextInt()
                val overwrite = random.nextBoolean()
                if (it % 4 == 0) assertEquals(a.setValue(start, value), b.setValue(start, value))
                else assertEquals(a.setRange(start, end, value, overwrite), b.setRange(start, end, value, overwrite))
                for (cp in intArrayOf(start - 1, start, end - 1, end)) {
                    assertEquals(a.isInZeroBlock(cp), b.isInZeroBlock(cp))
                    assertEquals(a.getValue(cp), b.getValue(cp))
                }
            }
            val left = SourceBuilder(a)
            val right = IntTrieBuilder(b)
            val folded = SourceBase.DataManipulate { _, offset -> offset }
            val fold = TrieBuilder.DataManipulate { _, offset -> offset }
            for (reduce in listOf(false, true)) {
                val os = ByteArrayOutputStream()
                val n = left.serialize(os, reduce, folded)
                assertEquals(n, right.serialize(null, reduce, fold))
                val sink = BinaryBuffer(ByteArray(n + 5), BinaryBuffer.ByteOrder.LITTLE_ENDIAN).apply { position = 5 }
                assertEquals(n, right.serialize(sink, reduce, fold))
                assertEquals(n + 5, sink.position)
                assertContentEquals(os.toByteArray(), sink.bytes.copyOfRange(5, n + 5))
            }
            val expected = left.serialize(folded, null)
            val actual = right.serialize(fold, null)
            for (cp in 0..0x10ffff) {
                val ref = expected.getCodePointValue(cp)
                val value = actual.getCodePointValue(cp)
                if (ref != value) assertEquals(ref, value, "cp=$cp")
            }
            assertFalse(right.setValue(0x20, 1))
            assertEquals(0, right.getValue(0x20))
        }
    }

    @Test fun sourceAllocationLimitsArePreserved() {
        val a = SourceBuilder(null, 64, 0, 0, false)
        val b = IntTrieBuilder(null, 64, 0, 0, false)
        assertFailsWith<IndexOutOfBoundsException> { a.setValue(1, 2) }
        assertFailsWith<IndexOutOfBoundsException> { b.setValue(1, 2) }
        assertEquals(a.setValue(8, 3), b.setValue(8, 3))
        assertEquals(a.setValue(256, 1), b.setValue(256, 1))
    }
}
