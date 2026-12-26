@file:Suppress("DEPRECATION")
package io.github.heapy.icu4k.charset

import com.ibm.icu.charset.CharsetICU as Reference
import com.ibm.icu.charset.CharsetProviderICU as ReferenceProvider
import com.ibm.icu.charset.CharsetEncoderICU as ReferenceEncoder
import com.ibm.icu.charset.CharsetDecoderICU as ReferenceDecoder
import com.ibm.icu.text.UnicodeSet as ReferenceSet
import io.github.heapy.icu4k.text.UnicodeSet
import java.nio.ByteBuffer
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CharsetProviderOracleTest {
    private val source = ReferenceProvider()
    private val port = CharsetProviderICU()
    private val canonical = Reference::class.java.getDeclaredField("icuCanonicalName").apply { isAccessible = true }

    private fun pending(cs: Reference): Boolean = canonical.get(cs).toString().let {
        it == "SCSU" || it.startsWith("LMBCS-") || it.startsWith("ISCII,") ||
            it.startsWith("ISO_2022,") || it == "x11-compound-text"
    }

    @Test fun canonicalNamesAndEveryAliasMatchSource() {
        val all = ReferenceProvider.getAllNames()
        assertContentEquals(all, CharsetProviderICU.getAllNames())
        val aliases = buildSet {
            addAll(all)
            source.charsets().forEach { addAll(it.aliases()) }
            addAll(listOf(null, "", "UNKNOWN", "X-ascii", "x-cp01047", "x-XUnknown", "iBm-037,swaplfnl", "utf 08"))
        }
        for (alias in aliases) {
            assertEquals(ReferenceProvider.getICUCanonicalName(alias), CharsetProviderICU.getICUCanonicalName(alias), alias)
            assertEquals(ReferenceProvider.getJavaCanonicalName(alias), CharsetProviderICU.getJavaCanonicalName(alias), alias)
        }
    }

    @Test fun namesMetadataAndRepertoiresMatchSource() {
        val expected = source.charsets().asSequence().map { it as Reference }.filterNot(::pending).toList()
        assertEquals(expected.map { it.name() }, CharsetProviderICU.getAvailableNames().toList())
        val offered = port.charsets()
        val left = ReferenceSet()
        val right = UnicodeSet()
        for (ref in expected) {
            val actual = offered.next()
            val name = ref.name()
            assertEquals(name, actual.name())
            assertEquals(canonical.get(ref), actual.icuCanonicalName, name)
            assertEquals(ref.aliases(), actual.aliases(), name)
            assertEquals(ref.isFixedWidth, actual.isFixedWidth(), name)
            assertEquals(ref.isRegistered, actual.isRegistered(), name)
            val enc = ref.newEncoder() as ReferenceEncoder
            val dec = ref.newDecoder() as ReferenceDecoder
            val e = actual.newEncoder()
            val d = actual.newDecoder()
            assertContentEquals(enc.replacement(), e.replacement(), name)
            assertEquals(dec.replacement(), d.replacement(), name)
            assertEquals(enc.maxBytesPerChar(), e.maxBytesPerChar(), name)
            assertEquals(enc.averageBytesPerChar(), e.averageBytesPerChar(), name)
            assertEquals(enc.maxCharsPerByte(), e.maxCharsPerByte(), name)
            assertEquals(dec.maxBytesPerChar(), d.maxBytesPerChar(), name)
            assertEquals(dec.averageCharsPerByte(), d.averageCharsPerByte(), name)
            assertEquals(dec.maxCharsPerByte(), d.maxCharsPerByte(), name)
            ref.getUnicodeSet(left, 0)
            actual.getUnicodeSet(right)
            assertEquals(left.rangeCount, right.getRangeCount(), name)
            for (i in 0 until left.rangeCount) {
                assertEquals(left.getRangeStart(i), right.getRangeStart(i), name)
                assertEquals(left.getRangeEnd(i), right.getRangeEnd(i), name)
            }
            assertEquals(left.strings().toSet(), right.strings().toSet(), name)
        }
        assertTrue(!offered.hasNext())
    }

    @Test fun rawNamesOptionsAndAliasesResolveTheSameConverters() {
        for (name in ReferenceProvider.getAllNames() + arrayOf("UTF-8,swaplfnl", "x-UTF-8", "cp037,swaplfnl",
            "x-cp1251", "x-foo", "latin1", "ibm-37", "gb18030", "utf_8", "cp932", "Big5", "")) {
            val ref = source.charsetForName(name) as Reference?
            if (ref != null && pending(ref)) continue
            val actual = port.charsetForName(name)
            if (ref == null) {
                assertNull(actual, name)
                continue
            }
            assertNotNull(actual, name)
            assertEquals(canonical.get(ref), actual.icuCanonicalName, name)
            assertEquals(ref.name(), actual.name(), name)
            assertEquals(ref.aliases(), actual.aliases(), name)
        }
    }

    @Test fun completeConversionsAndReplacementMatchSource() {
        val hi = 0xd800.toChar()
        val lo = 0xdc00.toChar()
        val samples = listOf("", "A", "A\tB\nC", "£", "Κόσμε", "русский", "日本語 中文 한글", "😀",
            "a$hi", "$lo", "a$hi" + "b", "éöﬀ\u200d", "\u0000\u0085\ufffd\uffff", "A中国~B", "台北")
        val bytes = listOf(byteArrayOf(), byteArrayOf(0), byteArrayOf(65), byteArrayOf(-1, -2, 0), byteArrayOf(-128),
            byteArrayOf(-61), byteArrayOf(-30, -126), byteArrayOf(0, -19, -96, -128), byteArrayOf(0x1b, 0x24))
        val offered = port.charsets()
        for (ref in source.charsets().asSequence().map { it as Reference }.filterNot(::pending)) {
            val cs = offered.next()
            assertEquals(ref.name(), cs.name())
            for (text in samples) {
                val out = ref.encode(text)
                val encoded = ByteArray(out.remaining()).also { out.get(it) }
                assertContentEquals(encoded, cs.encode(text), cs.name() + " " + text.map { it.code })
                assertEquals(ref.decode(ByteBuffer.wrap(encoded)).toString(), cs.decode(encoded), cs.name() + " " + text)
            }
            for (input in bytes) {
                assertEquals(ref.decode(ByteBuffer.wrap(input)).toString(), cs.decode(input), cs.name() + " " + input.toList())
            }
        }
    }
}
