// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.locale

import io.github.heapy.icu4k.impl.ValidIdentifiers.Datasubtype
import io.github.heapy.icu4k.impl.ValidIdentifiers.Datatype
import io.github.heapy.icu4k.util.ULocale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LocaleValidityCheckerTest {
    private val regular = LocaleValidityChecker(Datasubtype.regular)
    private val where = LocaleValidityChecker.Where()

    @Test
    fun firstBadFieldAndReusableDiagnostic() {
        assertFailsWith<IllegalArgumentException> { LocaleValidityChecker() }
        assertFalse(regular.isValid(ULocale("en_ZZ"), where))
        assertEquals(Datatype.region, where.fieldFailure)
        assertEquals("ZZ", where.codeFailure)
        assertEquals("{region, ZZ}", where.toString())
        assertTrue(regular.isValid(ULocale("en_US_POSIX"), where))
        assertNull(where.fieldFailure)
        assertNull(where.codeFailure)
        assertEquals("OK", where.toString())
        val allowed = mutableSetOf(Datasubtype.regular, Datasubtype.unknown)
        val checker = LocaleValidityChecker(allowed)
        allowed.clear()
        assertTrue(checker.isValid(ULocale("en_ZZ"), where))
        assertEquals(2, checker.getDatasubtypes().size)
    }

    @Test
    fun unicodeAndTransformedExtensions() {
        fun checkTag(tag: String, expected: String) {
            assertEquals(expected == "OK", regular.isValid(ULocale.forLanguageTag(tag), where), tag)
            assertEquals(expected, where.toString(), tag)
        }
        checkTag("en-u-ca-gregory-nu-latn", "OK")
        checkTag("en-u-sd-usca", "OK")
        checkTag("en-GB-u-sd-usca", "{u, sd-usca}")
        checkTag("en-u-rg-gbzzzz", "OK")
        checkTag("en-u-kr-latn-others-zzzz", "{u, kr-zzzz}")
        checkTag("en-u-kr-zyyy", "{u, kr-zyyy}")
        checkTag("en-u-ca-foobar", "{u, ca-foobar}")
        checkTag("en-t-de-DE", "OK")
        checkTag("en-x-custom", "OK")
        checkTag("en-a-abc", "{illegal, a}")
    }
}
