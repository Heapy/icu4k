// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.locale

import com.ibm.icu.impl.ValidIdentifiers.Datasubtype as SourceStatus
import com.ibm.icu.impl.locale.LocaleValidityChecker as SourceChecker
import com.ibm.icu.util.ULocale as SourceLocale
import io.github.heapy.icu4k.impl.ValidIdentifiers.Datasubtype
import io.github.heapy.icu4k.util.ULocale
import kotlin.test.Test
import kotlin.test.assertEquals

class LocaleValidityCheckerOracleTest {
    @Test
    fun everyInstalledLocaleAndExtensionCombinations() {
        val tags = mutableSetOf<String>()
        for (locale in SourceLocale.getAvailableLocales()) tags.add(locale.toLanguageTag())
        for (base in listOf("en", "en-US", "fr-CA", "zh-Hant-HK", "und", "es-419", "qaa", "en-ZZ", "ru")) {
            for (extension in listOf(
                "x-whatever", "a-foo", "u-ca-gregory", "u-ca-islamic-civil", "u-ca-foo", "u-zz-foo", "u-co-phonebk",
                "u-ca-gregory-foo", "u-nu-latn", "u-rg-gbzzzz", "u-rg-zzzzzz", "u-rg-abc", "u-rg-419zzzz",
                "u-sd-usca", "u-sd-caqc", "u-sd-xxunk", "u-kr-latn-cyrl-space", "u-kr-zyyy", "u-kr-others-zzzz",
                "u-kr-latn-latn", "u-vt-0041-0062", "u-vt-110000", "u-vt-nothex", "u-kb-true", "u-foo",
                "t-ja-latn", "t-und-m0-ungegn", "t-en-us-x0-abc", "t-fr-zz", "t-zh-hant-h0-hybrid", "t-en-h0-foo",
            )) tags.add("$base-$extension")
        }
        for (statuses in listOf(setOf(Datasubtype.regular), Datasubtype.entries.toSet())) {
            val a = SourceChecker(statuses.map { SourceStatus.valueOf(it.name) }.toSet())
            val b = LocaleValidityChecker(statuses)
            val left = SourceChecker.Where()
            val right = LocaleValidityChecker.Where()
            for (tag in tags) {
                val expected = a.isValid(SourceLocale.forLanguageTag(tag), left)
                val actual = b.isValid(ULocale.forLanguageTag(tag), right)
                assertEquals(expected, actual, "$tag $statuses $left $right")
                assertEquals(left.toString(), right.toString(), "$tag $statuses")
            }
        }
    }
}
