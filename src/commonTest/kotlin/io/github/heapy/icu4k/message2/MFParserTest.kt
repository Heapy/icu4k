// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.message2

import io.github.heapy.icu4k.message2.MFDataModel.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class MFParserTest {
    @Test
    fun placeholdersMarkupAndNormalization() {
        val input = "Hello {\$e\u0301 :ns:show x=|e\u0301| @lang=fr} {#br /} \\{\\}"
        val pattern = assertIs<PatternMessage>(MFParser.parse(input)).pattern
        val variable = assertIs<VariableExpression>(pattern.parts[1])
        assertEquals("é", variable.arg.name)
        assertEquals("ns:show", variable.function?.name)
        assertEquals("e\u0301", (variable.function!!.options.getValue("x").value as Literal).value)
        assertEquals("lang", variable.attributes.single().name)
        assertEquals(Markup.Kind.STANDALONE, (pattern.parts[3] as Markup).kind)
        assertEquals(" {}", (pattern.parts.last() as StringPart).value)
        assertEquals("Hello {\$é :ns:show x=e\u0301 @lang=fr} {#br/} \\{\\}", MFSerializer.dataModelToString(PatternMessage(emptyList(), pattern)))
    }

    @Test
    fun declarationsAndOrderedSelection() {
        val input = ".input {\$n :number}\n.local \$s = {\$x :string}\n.match \$s \$n yes 1 {{one}} * * {{other}}"
        val m = assertIs<SelectMessage>(MFParser.parse(input))
        assertEquals(listOf("n", "s"), m.declarations.map { it.name })
        assertEquals(2, m.selectors.size)
        assertEquals(listOf("yes", "1"), m.variants.first().keys.map { (it as Literal).value })
        assertTrue(m.variants.last().keys.all { it is CatchallKey })
        assertEquals(input.replace('\n', ' '), MFSerializer.dataModelToString(m))
    }

    @Test
    fun syntaxAndDataModelErrorsUseDifferentPositions() {
        val invalid = assertFailsWith<MFParseException> { MFParser.parse("🙃{\$1}") }
        assertEquals(4, invalid.getErrorOffset())
        assertTrue(invalid.message.orEmpty().endsWith("🙃{\$^^^1}"))
        for (text in listOf(
            ".input {\$x} .input {\$x} {{}}", ".match \$x one {{1}}",
            ".match \$a \$b * {{bad}}", ".match \$x * {{1}} * {{2}}",
        )) assertEquals(-1, assertFailsWith<MFParseException>(text) { MFParser.parse(text) }.getErrorOffset())
        assertFailsWith<MFParseException> { MFParser.parse("x\u0000y") }
        assertFailsWith<IllegalArgumentException> { MFParser.parse(null) }
    }
}
