// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.lang

import com.ibm.icu.lang.UCharacter as Source
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class UCharacterCodePointOracleTest {
    @Test
    fun everyCodePointAndScalar() {
        val all = UCharacter.allCodePoints().iterator()
        val scalar = UCharacter.allScalarValues().iterator()
        val buffer = CharArray(2)
        var count = 0
        for (cp in Source.allCodePoints()) {
            assertEquals(cp, all.nextInt())
            if (Source.isScalarValue(cp)) assertEquals(cp, scalar.nextInt())
            assertEquals(Source.isNoncharacter(cp), UCharacter.isNoncharacter(cp))
            assertEquals(Source.charCount(cp), UCharacter.toChars(cp, buffer, 0))
            assertEquals(cp, UCharacter.codePointAt(buffer, 0, Source.charCount(cp)))
            count++
        }
        assertEquals(0x110000, count)
        assertFalse(all.hasNext())
        assertFalse(scalar.hasNext())
        assertFailsWith<NoSuchElementException> { scalar.nextInt() }
        assertEquals(Source.allScalarValuesStream().count(), UCharacter.allScalarValuesStream().count().toLong())
    }

    @Test
    fun javaCharPredicatesAndConversions() {
        for (cp in 0..65535) {
            assertEquals(Source.isJavaIdentifierStart(cp), UCharacter.isJavaIdentifierStart(cp))
            assertEquals(Source.isJavaIdentifierPart(cp), UCharacter.isJavaIdentifierPart(cp))
        }
        for (radix in 0..38) for (value in -1..40) {
            assertEquals(Source.forDigit(value, radix), UCharacter.forDigit(value, radix))
        }
        for (cp in listOf(0, 0xd800, 0xffff, 0x10000, 0x10ffff)) assertContentEquals(Source.toChars(cp), UCharacter.toChars(cp))
    }

    @Test
    fun randomUtf16WindowsAndShifts() {
        val random = Random(783)
        repeat(3500) {
            val text = CharArray(30) {
                if (random.nextBoolean()) random.nextInt(0xd800, 0xe000).toChar() else random.nextInt(0x10000).toChar()
            }
            val s = text.concatToString()
            val start = random.nextInt(text.size)
            val limit = random.nextInt(start + 1, text.size + 1)
            assertEquals(Source.codePointAt(text, start, limit), UCharacter.codePointAt(text, start, limit))
            assertEquals(Source.codePointBefore(text, limit, start), UCharacter.codePointBefore(text, limit, start))
            assertEquals(Source.codePointAt(s, start), UCharacter.codePointAt(s, start))
            assertEquals(Source.codePointBefore(s, limit), UCharacter.codePointBefore(s, limit))
            assertEquals(Source.codePointCount(text, start, limit), UCharacter.codePointCount(text, start, limit))
            assertEquals(Source.codePointCount(s, start, limit), UCharacter.codePointCount(s, start, limit))
            val index = random.nextInt(start, limit + 1)
            val offset = random.nextInt(-8, 9)
            assertEquals(shift { Source.offsetByCodePoints(s, index, offset) },
                shift { UCharacter.offsetByCodePoints(s, index, offset) })
            assertEquals(shift { Source.offsetByCodePoints(text, start, limit - start, index, offset) },
                shift { UCharacter.offsetByCodePoints(text, start, limit - start, index, offset) })
        }
    }

    private fun shift(block: () -> Int): Int? = try { block() } catch (_: IndexOutOfBoundsException) { null }
}
