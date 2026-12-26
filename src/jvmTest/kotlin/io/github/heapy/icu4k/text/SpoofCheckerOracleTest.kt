// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import com.ibm.icu.text.SpoofChecker as Source
import com.ibm.icu.text.UnicodeSet as JSet
import io.github.heapy.icu4k.impl.ICUData
import java.io.StringReader
import java.nio.ByteBuffer
import java.text.ParseException
import java.util.Locale
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SpoofCheckerOracleTest {
    private val source = Source.Builder().build()
    private val local = SpoofChecker.Builder().build()

    @Test
    fun fullConfusablesTableAndProfileSets() {
        val bytes = ByteBuffer.wrap(ICUData.getBytes("confusables.cfu")!!)
        val base = bytes.getShort(0).toInt() and 0xffff
        val keys = base + bytes.getInt(base + 12)
        val count = bytes.getInt(base + 16)
        assertEquals(6565, count)
        repeat(count) { i ->
            val cp = bytes.getInt(keys + i * 4) and 0xffffff
            val text = Character.toString(cp)
            assertEquals(source.getSkeleton(text), local.getSkeleton(text), "U+${cp.toString(16)}")
        }
        compareSets(Source.INCLUSION, SpoofChecker.INCLUSION)
        compareSets(Source.RECOMMENDED, SpoofChecker.RECOMMENDED)
        assertEquals(source.hashCode(), local.hashCode())
    }

    private fun compareSets(a: JSet, b: UnicodeSet) {
        assertEquals(a.rangeCount, b.getRangeCount())
        repeat(a.rangeCount) { i ->
            assertEquals(a.getRangeStart(i), b.getRangeStart(i))
            assertEquals(a.getRangeEnd(i), b.getRangeEnd(i))
        }
    }

    @Test
    fun profilesAndBidiChecks() {
        val atoms = listOf(
            "a", "Z", "0", "㍿", "漢", "か", "ア", "나", "ㄅ", "ء", "ئ", "λ", "я", "ϲ", "ि", "ก",
            "Ꭰ", "א", "٠", "۱", "９", "१", "\u0307", "\u0301", "\u0323", "\u200b", "é", "ø", "\u0323\u0323",
            "l", "ı", "i", "j", "ｊ", "!", "(", ")", "[", " ]", "᠆", "𐌀", "𞥐", "𝟡", "😀", "\uD800",
        )
        val random = Random(783)
        val texts = List(750) { buildString { repeat(random.nextInt(0, 10)) { append(atoms.random(random)) } } }
        for (locale in listOf(emptySet(), setOf(Locale.US, Locale.JAPAN), setOf(Locale.KOREA, Locale.TAIWAN))) {
            val a = if (locale.isEmpty()) source else Source.Builder().setAllowedJavaLocales(locale).build()
            val b = if (locale.isEmpty()) local else SpoofChecker.Builder().setAllowedJavaLocales(locale).build()
            compareSets(a.allowedChars, b.getAllowedChars())
            assertEquals(a.allowedJavaLocales, b.getAllowedJavaLocales())
            val left = Source.CheckResult()
            val right = SpoofChecker.CheckResult()
            for ((i, text) in texts.withIndex()) {
                val label = "$i $locale $text"
                assertEquals(a.failsChecks(text, left), b.failsChecks(text, right), label)
                assertEquals(left.checks, right.checks, label)
                assertEquals(left.toString(), right.toString(), label)
                assertEquals(a.getSkeleton(text), b.getSkeleton(text), label)
                val other = if (i % 2 == 0) text else a.getSkeleton(text)
                assertEquals(a.areConfusable(text, other), b.areConfusable(text, other), label)
                if (locale.isEmpty()) for (dir in 0..1) {
                    assertEquals(a.getBidiSkeleton(dir, text), b.getBidiSkeleton(dir, text), label)
                    assertEquals(a.areConfusable(dir, text, other), b.areConfusable(dir, text, other), label)
                }
            }
        }
    }

    @Test
    fun customDataAndDiagnostics() {
        val map = "\ufeff# header\n0041 ; 0061 0062 ; MA\n0042 ; 1D403 ; ML\n0041 ; 0043 ; SL\n0043 ; 0061 0062 ; SA\n"
        val a = Source.Builder().setData(StringReader(map)).build()
        val b = SpoofChecker.Builder().setData(StringReader(map)).build()
        assertEquals(a.hashCode(), b.hashCode())
        assertEquals(a.getSkeleton("ABCD"), b.getSkeleton("ABCD"))
        for (invalid in listOf("incorrect", "#x\n0041 ; 0061 ; QQ", " 110000 ; 0000 ; MA", "  0000 ; 110000 ; MA",
            "# x\n  0041 ;\t0041 110000 ; MA")) {
            val original = assertFailsWith<ParseException> { Source.Builder().setData(StringReader(invalid)) }
            val port = assertFailsWith<ParseException> { SpoofChecker.Builder().setData(invalid) }
            assertEquals(original.errorOffset, port.errorOffset, invalid)
            assertEquals(original.message, port.message, invalid)
        }
    }
}
