// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2011-2014, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.impl.number.CommonDoubleToDecimal
import io.github.heapy.icu4k.text.MessagePattern.ArgType
import io.github.heapy.icu4k.text.MessagePattern.Part.Type
import kotlin.jvm.JvmStatic

/** Builds an immutable tree from a parsed MessageFormat pattern. */
object MessagePatternUtil {
    @JvmStatic
    fun buildMessageNode(patternString: String): MessageNode = buildMessageNode(MessagePattern(patternString))

    @JvmStatic
    fun buildMessageNode(pattern: MessagePattern): MessageNode {
        val limit = pattern.countParts() - 1
        require(limit >= 0) { "The MessagePattern is empty" }
        require(pattern.getPartType(0) == Type.MSG_START) {
            "The MessagePattern does not represent a MessageFormat pattern"
        }
        return pattern.message(0, limit)
    }

    sealed class Node

    class MessageNode internal constructor(private val contents: List<MessageContentsNode>) : Node() {
        fun getContents(): List<MessageContentsNode> = contents
        override fun toString(): String = contents.toString()
    }

    open class MessageContentsNode internal constructor(private val type: Type) : Node() {
        enum class Type { TEXT, ARG, REPLACE_NUMBER }
        fun getType(): Type = type
        override fun toString(): String = "{REPLACE_NUMBER}"
    }

    class TextNode internal constructor(private val text: String) : MessageContentsNode(Type.TEXT) {
        fun getText(): String = text
        override fun toString(): String = "«$text»"
    }

    class ArgNode internal constructor(
        private val argType: ArgType,
        private val name: String,
        private val number: Int,
        private val typeName: String?,
        private val simpleStyle: String?,
        private val complexStyle: ComplexArgStyleNode?,
    ) : MessageContentsNode(Type.ARG) {
        fun getArgType(): ArgType = argType
        fun getName(): String = name
        fun getNumber(): Int = number
        fun getTypeName(): String? = typeName
        fun getSimpleStyle(): String? = simpleStyle
        fun getComplexStyle(): ComplexArgStyleNode? = complexStyle

        override fun toString(): String = buildString {
            append('{').append(name)
            if (argType != ArgType.NONE) {
                append(',').append(typeName)
                if (argType != ArgType.SIMPLE) append(',').append(complexStyle)
                else if (simpleStyle != null) append(',').append(simpleStyle)
            }
            append('}')
        }
    }

    class ComplexArgStyleNode internal constructor(
        private val argType: ArgType,
        private val offset: Double?,
        private val variants: List<VariantNode>,
    ) : Node() {
        fun getArgType(): ArgType = argType
        fun hasExplicitOffset(): Boolean = offset != null
        fun getOffset(): Double = offset ?: 0.0
        fun getVariants(): List<VariantNode> = variants

        /** Fills both output lists in source order. Only the first fallback is returned. */
        fun getVariantsByType(
            numericVariants: MutableList<VariantNode>?,
            keywordVariants: MutableList<VariantNode>,
        ): VariantNode? {
            numericVariants?.clear()
            keywordVariants.clear()
            var other: VariantNode? = null
            for (variant in variants) {
                when {
                    variant.isSelectorNumeric() -> numericVariants!!.add(variant)
                    variant.getSelector() == "other" -> if (other == null) other = variant
                    else -> keywordVariants.add(variant)
                }
            }
            return other
        }

        override fun toString(): String = buildString {
            append('(').append(argType).append(" style) ")
            if (offset != null) append("offset:").append(CommonDoubleToDecimal.format(offset)).append(' ')
            append(variants)
        }
    }

    class VariantNode internal constructor(
        private val selector: String,
        private val numericValue: Double,
        private val message: MessageNode,
    ) : Node() {
        fun getSelector(): String = selector
        fun isSelectorNumeric(): Boolean = numericValue != MessagePattern.NO_NUMERIC_VALUE
        fun getSelectorValue(): Double = numericValue
        fun getMessage(): MessageNode = message

        override fun toString(): String = buildString {
            if (isSelectorNumeric()) append(CommonDoubleToDecimal.format(numericValue)).append(" (").append(selector).append(')')
            else append(selector)
            append(" {").append(message).append('}')
        }
    }

    private fun MessagePattern.message(start: Int, limit: Int): MessageNode {
        val pattern = getPatternString()!!
        return MessageNode(buildList {
            val text = StringBuilder()
            var previous = getPart(start).getLimit()
            var index = start + 1
            while (index <= limit) {
                val part = getPart(index)
                if (previous < part.getIndex()) text.append(pattern, previous, part.getIndex())
                val type = part.getType()
                if (index == limit || type == Type.ARG_START || type == Type.REPLACE_NUMBER) {
                    if (text.isNotEmpty()) {
                        add(TextNode(text.toString()))
                        text.clear()
                    }
                    if (index == limit) break
                    if (type == Type.ARG_START) {
                        val end = getLimitPartIndex(index)
                        add(argument(index, end))
                        index = end
                    } else {
                        add(MessageContentsNode(MessageContentsNode.Type.REPLACE_NUMBER))
                    }
                }
                previous = getPart(index++).getLimit()
            }
        })
    }

    private fun MessagePattern.argument(start: Int, limit: Int): ArgNode {
        val type = getPart(start).getArgType()
        val id = getPart(start + 1)
        val name = getSubstring(id)
        val number = if (id.getType() == Type.ARG_NUMBER) id.getValue() else -1
        val style = start + 2
        return when (type) {
            ArgType.NONE -> ArgNode(type, name, number, null, null, null)
            ArgType.SIMPLE -> ArgNode(
                type, name, number, getSubstring(getPart(style)),
                if (style + 1 < limit) getSubstring(getPart(style + 1)) else null, null,
            )
            else -> ArgNode(type, name, number, type.name.lowercase(), null, complexStyle(type, style, limit))
        }
    }

    private fun MessagePattern.complexStyle(type: ArgType, start: Int, limit: Int): ComplexArgStyleNode {
        var index = start
        val offset = if (type.hasPluralStyle() && getPartType(index).hasNumericValue()) {
            getNumericValue(getPart(index++))
        } else null
        return ComplexArgStyleNode(type, offset, buildList {
            while (index < limit) {
                // In choice the value precedes the operator, in plural it follows the selector.
                var value = MessagePattern.NO_NUMERIC_VALUE
                if (type == ArgType.CHOICE) value = getNumericValue(getPart(index++))
                val selector = getSubstring(getPart(index++))
                if (type.hasPluralStyle() && getPartType(index).hasNumericValue()) {
                    value = getNumericValue(getPart(index++))
                }
                val end = getLimitPartIndex(index)
                add(VariantNode(selector, value, message(index, end)))
                index = end + 1
            }
        })
    }
}
