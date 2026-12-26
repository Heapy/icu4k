// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import com.ibm.icu.text.MessagePattern as IcuPattern
import com.ibm.icu.text.MessagePatternUtil as Icu
import kotlin.test.Test
import kotlin.test.assertEquals

class MessagePatternUtilOracleTest {
    @Test
    fun compareParsedTreesInBothQuotingModes() {
        val samples = listOf(
            "", "'{foo}'", "😀a''b '{1}' {23} {name,time}", "{a,Number,::currency/USD}",
            "{a,choice,-∞#none|-1.5<negative|0≤{0,number}|1#one|2<more|∞#infinite}",
            "{n,selectordinal,one{#st} two{#nd} few{#rd} other{#th}}",
            "{a,plural, offset:1.5 =0{None} =2.5{# left} one{{x}} other{{x,select, other{#}}}}",
            "{g,select, x{a ''b'' {n,choice,0#zero|1#one}} other{{n,plural,other{#}}}}",
            "{n,plural,one{one} other{first} other{next}}", "{a,choice,0#|1#'|'|2#''}",
        )
        for (sample in samples) for (mode in MessagePattern.ApostropheMode.entries) {
            val upstream = Icu.buildMessageNode(IcuPattern(IcuPattern.ApostropheMode.valueOf(mode.name)).parse(sample))
            val node = MessagePatternUtil.buildMessageNode(MessagePattern(mode).parse(sample))
            compare(upstream, node)
        }
    }

    private fun compare(expected: Icu.MessageNode, actual: MessagePatternUtil.MessageNode) {
        assertEquals(expected.toString(), actual.toString())
        assertEquals(expected.contents.map { it.type.name }, actual.getContents().map { it.getType().name })
        for ((i, part) in expected.contents.withIndex()) {
            val node = actual.getContents()[i]
            if (part is Icu.TextNode) assertEquals(part.text, (node as MessagePatternUtil.TextNode).getText())
            if (part !is Icu.ArgNode) continue
            node as MessagePatternUtil.ArgNode
            assertEquals(part.name, node.getName())
            assertEquals(part.number, node.getNumber())
            assertEquals(part.argType.name, node.getArgType().name)
            assertEquals(part.typeName, node.getTypeName())
            assertEquals(part.simpleStyle, node.getSimpleStyle())
            val source = part.complexStyle ?: continue
            val style = node.getComplexStyle()!!
            assertEquals(source.argType.name, style.getArgType().name)
            assertEquals(source.hasExplicitOffset(), style.hasExplicitOffset())
            assertEquals(source.offset, style.getOffset())
            val numbers = mutableListOf<MessagePatternUtil.VariantNode>()
            val words = mutableListOf<MessagePatternUtil.VariantNode>()
            val upstreamNumbers = mutableListOf<Icu.VariantNode>()
            val upstreamWords = mutableListOf<Icu.VariantNode>()
            val other = style.getVariantsByType(numbers, words)
            assertEquals(source.getVariantsByType(upstreamNumbers, upstreamWords)?.toString(), other?.toString())
            assertEquals(upstreamNumbers.toString(), numbers.toString())
            assertEquals(upstreamWords.toString(), words.toString())
            for ((j, variant) in source.variants.withIndex()) {
                val local = style.getVariants()[j]
                assertEquals(variant.selector, local.getSelector())
                assertEquals(variant.isSelectorNumeric, local.isSelectorNumeric())
                assertEquals(variant.selectorValue, local.getSelectorValue())
                compare(variant.message, local.getMessage())
            }
        }
    }
}
