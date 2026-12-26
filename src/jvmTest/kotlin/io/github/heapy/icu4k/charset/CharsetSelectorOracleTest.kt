package io.github.heapy.icu4k.charset

import com.ibm.icu.charset.CharsetSelector as Reference
import com.ibm.icu.text.UnicodeSet as ReferenceSet
import io.github.heapy.icu4k.text.UnicodeSet
import kotlin.test.Test
import kotlin.test.assertEquals

class CharsetSelectorOracleTest {
    @Test fun intersectMasksAcrossBlocksAndHandleExclusionsLikeSource() {
        val all = CharsetProviderICU.getAvailableNames().toList()
        val cases = listOf(
            listOf("US-ASCII", "UTF-8", "ASCII", "latin1", "Shift_JIS", "cp1252", "HZ", "CESU-8", "BOCU-1"),
            List(70) { listOf("ASCII", "latin1", "UTF-16", "cp037")[it % 4] },
            all,
            emptyList(),
        )
        for (names in cases) {
            val excluded = UnicodeSet().add(0x1f600, 0x1f60f).add(0x20ac).add("ab")
            val source = Reference(names, ReferenceSet().add(0x1f600, 0x1f60f).add(0x20ac).add("ab"), 0)
            val port = CharsetSelector(names, excluded, 0)
            excluded.clear()
            for (text in listOf("", "ABC", "A😀€", "č€𝄞", "日本語", "فارسی", "русский", "ᄀ", "ً", "é",
                0xd800.toChar().toString(), "A" + 0xdc00.toChar(), "\ufffe", "\udbff\udfff")) {
                assertEquals(source.selectForString(text), port.selectForString(text), text)
            }
            for (cp in 0..0x10ffff step 509) {
                val s = String(Character.toChars(cp))
                assertEquals(source.selectForString(s), port.selectForString(s), "cp=$cp")
            }
        }
    }
}
