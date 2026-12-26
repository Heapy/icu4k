// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.message2

import io.github.heapy.icu4k.util.ULocale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class MessageFormatterTest {
    private fun builder(pattern: String) = MessageFormatter.builder().setPattern(pattern).setLocale(ULocale("en"))

    @Test
    fun declarationBindingsAndMultipleSelectors() {
        val message = builder(
            ".input {\$kind :string} .input {\$count :number} .match \$kind \$count " +
                "book 1 {{a single book}} book one {{one book}} book * {{{\$count} books}} " +
                "* 1 {{a single item}} * * {{items}}"
        ).build()
        fun render(kind: String, count: Int) = message.formatToString(mapOf("kind" to kind, "count" to count))
        assertEquals("a single book", render("book", 1))
        assertEquals("a single item", render("pen", 1))
        assertEquals("3 books", render("book", 3))
        assertEquals("items", render("pen", 7))
        assertEquals("a single book", render("book", 1))
    }

    @Test
    fun builderReplacesPatternWithTreeAndBack() {
        val model = MFParser.parse("hi {\$é}")
        val builder = builder("{bad").setDataModel(model)
        val f = builder.build()
        assertSame(model, f.getDataModel())
        assertEquals("hi {\$é}", f.getPattern())
        assertEquals("hi Ana", f.format(mapOf("e\u0301" to "Ana")).toString())
        assertEquals("new", builder.setPattern("new").build().formatToString(null))
        assertFailsWith<IllegalArgumentException> { builder.setPattern(null).build() }
        assertFailsWith<IllegalArgumentException> { builder("{oops").build() }
    }

    @Test
    fun fallbackStrictErrorsAndIsolation() {
        val f = builder("{\$unknown}={|hi there| :unknown}")
        assertEquals("{\$unknown}={|hi there|}", f.build().formatToString(null))
        assertFailsWith<IllegalArgumentException> {
            f.setErrorHandlingBehavior(MessageFormatter.ErrorHandlingBehavior.STRICT).build().formatToString(null)
        }
        val isolated = builder("a{\$x :string u:dir=rtl}b{\$y}c").setBidiIsolation(MessageFormatter.BidiIsolation.DEFAULT).build()
        assertEquals("a\u2067אב\u2069b\u2068en\u2069c", isolated.formatToString(mapOf("x" to "אב", "y" to "en")))
    }

    @Test
    fun customFactoriesSeeFixedAndRuntimeOptions() {
        val registry = MFFunctionRegistry.builder().setFunction("echo") { locale, options ->
            object : Function {
                override fun format(toFormat: Any?, variableOptions: Map<String, Any?>): FormattedPlaceholder {
                    val value = listOf(locale, options["prefix"], toFormat, variableOptions["end"]).joinToString("/")
                    return FormattedPlaceholder(toFormat, PlainStringFormattedValue(value))
                }
            }
        }.build()
        val f = builder("{\$name :echo prefix=\$header}").setFunctionRegistry(registry).build()
        assertEquals("en/Ms/Lee/!", f.formatToString(mapOf("name" to "Lee", "header" to "Ms", "end" to "!")))
    }
}
