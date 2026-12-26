// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.text.MessagePatternUtil.ArgNode
import io.github.heapy.icu4k.text.MessagePatternUtil.MessageContentsNode.Type
import io.github.heapy.icu4k.text.MessagePatternUtil.TextNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class MessagePatternUtilTest {
    @Test
    fun textCoalescesAcrossSyntaxAndSurvivesReparse() {
        val pattern = MessagePattern("It''s '{here}' {0,NumBer, #,##0.0} {person}")
        val node = MessagePatternUtil.buildMessageNode(pattern)
        pattern.parse("different")
        val contents = node.getContents()
        assertEquals(listOf(Type.TEXT, Type.ARG, Type.TEXT, Type.ARG), contents.map { it.getType() })
        assertEquals("It's {here} ", (contents.first() as TextNode).getText())
        val argument = contents[1] as ArgNode
        assertEquals(0, argument.getNumber())
        assertEquals("NumBer", argument.getTypeName())
        assertEquals(" #,##0.0", argument.getSimpleStyle())
        assertNull(argument.getComplexStyle())
        val person = contents.last() as ArgNode
        assertEquals("person", person.getName())
        assertEquals(-1, person.getNumber())
        assertNull(person.getTypeName())
    }

    @Test
    fun distinguishesExplicitZeroOffsetAndKeepsFirstOther() {
        val message = MessagePatternUtil.buildMessageNode(
            "{n,plural, offset:0 =2{both} other{# files} one{'#'} other{ignored}}"
        )
        val style = (message.getContents().single() as ArgNode).getComplexStyle()!!
        assertTrue(style.hasExplicitOffset())
        assertEquals(0.0, style.getOffset())
        val numeric = style.getVariants().toMutableList()
        val keywords = style.getVariants().toMutableList()
        val other = style.getVariantsByType(numeric, keywords)!!
        assertSame(style.getVariants()[1], other)
        assertEquals(2.0, numeric.single().getSelectorValue())
        assertEquals("=2", numeric.single().getSelector())
        assertFalse(keywords.single().isSelectorNumeric())
        assertEquals("[«#»]", keywords.single().getMessage().toString())
        assertEquals(Type.REPLACE_NUMBER, other.getMessage().getContents().first().getType())
        assertEquals("[{REPLACE_NUMBER}, « files»]", other.getMessage().toString())
    }

    @Test
    fun acceptsEmptyMessagesButRejectsStandaloneStyles() {
        assertTrue(MessagePatternUtil.buildMessageNode("").getContents().isEmpty())
        assertFailsWith<IllegalArgumentException> { MessagePatternUtil.buildMessageNode(MessagePattern()) }
        assertFailsWith<IllegalArgumentException> {
            MessagePatternUtil.buildMessageNode(MessagePattern().parsePluralStyle("other{#}"))
        }
        val select = MessagePatternUtil.buildMessageNode("{s,select, other{}}")
        val style = (select.getContents().single() as ArgNode).getComplexStyle()!!
        assertFalse(style.hasExplicitOffset())
        assertEquals("[]", style.getVariantsByType(null, mutableListOf())!!.getMessage().toString())
    }
}
