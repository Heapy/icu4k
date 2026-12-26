package io.github.heapy.icu4k.charset

import com.ibm.icu.charset.CharsetICU
import com.ibm.icu.text.UnicodeSet as ReferenceSet
import io.github.heapy.icu4k.text.UnicodeSet
import kotlin.test.Test
import kotlin.test.assertEquals

class MBCSUnicodeSetOracleTest {
    private val type = Class.forName("com.ibm.icu.charset.CharsetMBCS")
    private val constructor = type.getDeclaredConstructor(
        String::class.java, String::class.java, Array<String>::class.java,
    ).apply { isAccessible = true }
    private val data = type.getDeclaredField("sharedData").apply { isAccessible = true }
    private val enumerate = type.getDeclaredMethod(
        "MBCSGetFilteredUnicodeSetForUnicode", data.type, ReferenceSet::class.java,
        Int::class.javaPrimitiveType, Int::class.javaPrimitiveType,
    ).apply { isAccessible = true }

    private fun compare(expected: ReferenceSet, actual: UnicodeSet, label: String) {
        assertEquals(expected.rangeCount, actual.getRangeCount(), label)
        for (i in 0 until expected.rangeCount) {
            assertEquals(expected.getRangeStart(i), actual.getRangeStart(i), label)
            assertEquals(expected.getRangeEnd(i), actual.getRangeEnd(i), label)
        }
        assertEquals(expected.strings().toList(), actual.strings().toList(), label)
    }

    @Test fun allConverterRepertoiresAndFilteredMappingsMatchIcu() {
        for (row in mbcsLoaderGoldenRows) {
            val name = row.substringBefore('|')
            val cs = constructor.newInstance(name, "x-icu4k-set", emptyArray<String>()) as CharsetICU
            val port = MBCSConverterData.load(name)
            val actual = UnicodeSet()
            val expected = ReferenceSet()
            cs.getUnicodeSet(expected, CharsetICU.ROUNDTRIP_SET)
            port.addUnicodeSet(actual)
            compare(expected, actual, name)
            if (name.endsWith(",swaplfnl")) continue

            val table = port.sharedData.mbcs
            val filters = when (table.outputType.toInt()) {
                1, 8, 12, 0xdb -> MBCSFilter.entries.filter { it != MBCSFilter.CNS_PLANES_1_2 }
                2, 9 -> listOf(MBCSFilter.NONE, MBCSFilter.CNS_PLANES_1_2)
                else -> listOf(MBCSFilter.NONE)
            }
            for (filter in filters) for (which in 0..1) {
                val label = "$name $filter $which"
                expected.clear().add(0x10ffff)
                actual.clear().add(0x10ffff)
                enumerate.invoke(cs, data.get(cs), expected, which, filter.ordinal + 1)
                table.addFilteredUnicodeSet(actual, which == 1, filter)
                compare(expected, actual, label)
            }
        }
    }
}
