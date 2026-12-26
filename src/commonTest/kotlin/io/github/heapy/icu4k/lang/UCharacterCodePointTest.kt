// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.lang

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UCharacterCodePointTest {
    @Test
    fun directionalAccessRespectsSlices() {
        val s = "x😀\ud800\uD800\uDC00\uDC00z"
        val bytes = s.toCharArray()
        assertEquals(0x1f600, UCharacter.codePointAt(s, 1))
        assertEquals(0xde00, UCharacter.codePointAt(s, 2))
        assertEquals(0xd83d, UCharacter.codePointBefore(s, 2))
        assertEquals(0x1f600, UCharacter.codePointBefore(s, 3))
        assertEquals(0xd83d, UCharacter.codePointAt(bytes, 1, 2))
        assertEquals(0xde00, UCharacter.codePointBefore(bytes, 3, 2))
        assertEquals(6, UCharacter.codePointCount(s, 0, s.length))
        assertEquals(4, UCharacter.codePointCount(bytes, 1, bytes.size - 1))
        assertEquals(6, UCharacter.offsetByCodePoints(s, 1, 3))
        assertEquals(1, UCharacter.offsetByCodePoints(bytes, 1, 5, 6, -3))
        assertFailsWith<IndexOutOfBoundsException> { UCharacter.offsetByCodePoints(bytes, 1, 5, 6, 1) }
        assertFailsWith<IndexOutOfBoundsException> { UCharacter.codePointAt(bytes, -1) }
        assertFailsWith<IndexOutOfBoundsException> { UCharacter.codePointBefore(s, 0) }
    }

    @Test
    fun primitivesAndScalarIteration() {
        val all = UCharacter.allCodePoints().iterator()
        assertEquals(0, all.nextInt())
        assertEquals(1, all.nextInt())
        assertEquals(0, UCharacter.allCodePointsStream().first())
        val scalars = UCharacter.allScalarValues().iterator()
        repeat(0xd800) { assertEquals(it, scalars.nextInt()) }
        assertEquals(0xe000, scalars.nextInt())
        assertTrue(UCharacter.isScalarValue(0x10ffff))
        assertTrue(UCharacter.isNoncharacter(0x10ffff))
        assertFalse(UCharacter.isNoncharacter(0x11ffff))
        assertFalse(UCharacter.isScalarValue(0xd800))
        assertEquals(0x10ffff, UCharacter.getCodePoint(0xdbff, 0xdfff))
        assertContentEquals(charArrayOf('\udbff', '\udfff'), UCharacter.toChars(0x10ffff))
        assertEquals(97, UCharacter.getCodePoint('a'))
        assertFailsWith<IllegalArgumentException> { UCharacter.getCodePoint('\uffff') }
        assertFailsWith<IllegalArgumentException> { UCharacter.getCodePoint(0xd800, 0xd801) }
        assertFailsWith<IllegalArgumentException> { UCharacter.toChars(-1) }
        assertFailsWith<IndexOutOfBoundsException> { UCharacter.toChars(0x10000, CharArray(1), 0) }
    }

    @Test
    fun javaIdentifiersAndDigits() {
        assertTrue(UCharacter.isJavaIdentifierStart('_'.code))
        assertTrue(UCharacter.isJavaIdentifierStart('$'.code))
        assertTrue(UCharacter.isJavaIdentifierPart(0x0301))
        assertFalse(UCharacter.isJavaIdentifierStart(0x0301))
        assertTrue(UCharacter.isJavaIdentifierStart(0x10041))
        assertFalse(UCharacter.isJavaIdentifierStart(0x088f))
        assertEquals('z', UCharacter.forDigit(35, 36))
        assertEquals('\u0000', UCharacter.forDigit(2, 2))
    }
}
