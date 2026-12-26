// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.util.ParseException
import io.github.heapy.icu4k.util.ULocale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SpoofCheckerTest {
    @Test
    fun prototypesScriptsAndDefaultIgnorables() {
        val checker = SpoofChecker.Builder().build()
        assertEquals("rn", checker.getSkeleton("m"))
        assertEquals(checker.getSkeleton("A"), checker.getSkeleton("A\u200b"))
        assertEquals(checker.getSkeleton("a\u0301"), checker.getSkeleton("á"))
        assertEquals(SpoofChecker.SINGLE_SCRIPT_CONFUSABLE, checker.areConfusable("m", "rn"))
        assertEquals(SpoofChecker.MIXED_SCRIPT_CONFUSABLE or SpoofChecker.WHOLE_SCRIPT_CONFUSABLE,
            checker.areConfusable("a", "а"))
        assertEquals(SpoofChecker.MIXED_SCRIPT_CONFUSABLE, checker.areConfusable("ab", "аb"))
        assertEquals(0, checker.areConfusable("yes", "no"))
        assertFailsWith<IllegalArgumentException> { checker.getBidiSkeleton(3, "") }
        assertEquals("abc", checker.getBidiSkeleton(Bidi.DIRECTION_LEFT_TO_RIGHT, "abc"))
        val disabled = SpoofChecker.Builder(checker).setChecks(0).build()
        assertFailsWith<IllegalArgumentException> { disabled.areConfusable("x", "x") }
    }

    @Test
    fun restrictionLevelsAndCheckResultReuse() {
        val result = SpoofChecker.CheckResult()
        val checker = SpoofChecker.Builder().build()
        val levels = mapOf(
            "abc" to SpoofChecker.RestrictionLevel.ASCII,
            "かな漢字" to SpoofChecker.RestrictionLevel.SINGLE_SCRIPT_RESTRICTIVE,
            "abc漢字" to SpoofChecker.RestrictionLevel.HIGHLY_RESTRICTIVE,
            "abcא" to SpoofChecker.RestrictionLevel.MODERATELY_RESTRICTIVE,
            "abcя" to SpoofChecker.RestrictionLevel.MINIMALLY_RESTRICTIVE,
        )
        for ((text, level) in levels) {
            assertEquals(level > checker.getRestrictionLevel(), checker.failsChecks(text, result), text)
            assertEquals(level, result.restrictionLevel, text)
        }
        assertTrue(checker.failsChecks("a1٢", result))
        assertTrue(result.checks and SpoofChecker.MIXED_NUMBERS != 0)
        assertEquals(UnicodeSet().add('0'.code).add('٠'.code), result.numerics)
        val marks = SpoofChecker.Builder().setChecks(SpoofChecker.INVISIBLE or SpoofChecker.HIDDEN_OVERLAY).build()
        assertTrue(marks.failsChecks("i\u0323\u0307", result))
        assertEquals(SpoofChecker.HIDDEN_OVERLAY, result.checks)
        assertNull(result.numerics)
        assertNull(result.restrictionLevel)
        assertTrue(marks.failsChecks("e\u0301\u0301", result))
        assertEquals(SpoofChecker.INVISIBLE, result.checks)
        assertFalse(marks.failsChecks("e\u0301a\u0301", result))
        assertEquals(0, result.checks)
    }

    @Test
    fun buildsAreSnapshotsAndLocalesLimitCharacters() {
        val builder = SpoofChecker.Builder().setChecks(0).setAllowedLocales(setOf(ULocale.US))
        val english = builder.build()
        val unrestricted = builder.setAllowedLocales(emptySet()).build()
        assertTrue(english.failsChecks("漢"))
        assertFalse(english.failsChecks("abc.123"))
        assertFalse(unrestricted.failsChecks("漢"))
        assertEquals(setOf(ULocale.US), english.getAllowedLocales())
        assertFailsWith<UnsupportedOperationException> { english.getAllowedChars().clear() }
        val allowed = UnicodeSet('a'.code, 'z'.code)
        val customized = builder.setAllowedChars(allowed).build()
        allowed.clear()
        assertFalse(customized.failsChecks("a"))
        assertTrue(customized.failsChecks("A"))
        assertEquals(customized, SpoofChecker.Builder(customized).build())
        assertNotEquals(english, customized)
        assertTrue(SpoofChecker.INCLUSION.isFrozen())
        assertTrue(SpoofChecker.RECOMMENDED.contains('a'.code))
    }

    @Test
    fun mappingStreamAndUnicodeLimits() {
        val data = "# mappings\n0041 ; 0042 0043 ; MA\n0044 ; 1F600 ; ML"
        val checker = SpoofChecker.Builder().setData(data).build()
        assertEquals("BC😀!", checker.getSkeleton("AD!"))
        val failure = assertFailsWith<ParseException> { SpoofChecker.Builder().setData("# x\n110000 ; 0000 ; MA") }
        assertEquals(4, failure.getErrorOffset())
        val mapping = assertFailsWith<ParseException> {
            SpoofChecker.Builder().setData("# x\n  0041 ;\t0041 110000 ; MA")
        }
        assertEquals(13, mapping.getErrorOffset())
        assertFailsWith<IllegalArgumentException> {
            SpoofChecker.Builder().setData("0041 ; " + "0042 ".repeat(257) + "; MA")
        }
    }
}
