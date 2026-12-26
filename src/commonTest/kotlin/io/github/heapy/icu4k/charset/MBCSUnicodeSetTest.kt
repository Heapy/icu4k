package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.text.UnicodeSet
import io.github.heapy.icu4k.util.BinaryBuffer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MBCSUnicodeSetTest {
    @Test fun gb18030CoversExactlyTheUnicodeScalars() {
        val set = UnicodeSet()
        MBCSConverterData.load("gb18030-2022").addUnicodeSet(set)
        assertEquals(0x110000 - 0x800, set.size())
        assertTrue(set.contains(0, 0xd7ff))
        assertTrue(set.contains(0xe000, 0x10ffff))
    }

    @Test fun stringMappingsKeepPartialPrefixesAndRespectLengthFilters() {
        for (order in BinaryBuffer.ByteOrder.entries) {
            val table = MBCSConverterData.load("ibm-37_P100-1995").sharedData.mbcs
            table.fromUnicodeTable = CharArray(64)
            table.extIndexes = fromUnicodeFixture(5, order)
            val actual = UnicodeSet()
            table.addFilteredUnicodeSet(actual, false, MBCSFilter.NONE)
            val lead = 0xd800.toChar()
            assertFalse(actual.contains(0x41))
            assertTrue(actual.contains("AA"))
            assertTrue(actual.contains("A$lead"))
            assertTrue(actual.contains("A${lead}B"))
            assertTrue(actual.contains("𐀀A"))
            assertEquals(0, table.extIndexes!!.position)
            table.addFilteredUnicodeSet(actual.clear(), true, MBCSFilter.NONE)
            assertTrue(actual.contains(0x41))
            table.addFilteredUnicodeSet(actual.clear(), true, MBCSFilter.HZ)
            assertFalse(actual.contains(0x41))
            assertFalse(actual.contains("A$lead"))
            assertTrue(actual.contains("AA"))
            assertTrue(actual.contains("A${lead}B"))
            table.addFilteredUnicodeSet(actual.clear(), false, MBCSFilter.CNS_PLANES_1_2)
            assertFalse(actual.contains("AA"))
            assertTrue(actual.contains("A${lead}B"))
        }
    }
}
