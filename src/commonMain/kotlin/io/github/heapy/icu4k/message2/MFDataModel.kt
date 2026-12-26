// © 2022 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.message2

import io.github.heapy.icu4k.util.ParseException
import kotlin.jvm.JvmStatic

/** MessageFormat 2 syntax tree. Declaration, option and variant order are significant. */
class MFDataModel private constructor() {
    sealed interface Message {
        val declarations: List<Declaration>
    }

    class PatternMessage(override val declarations: List<Declaration>, val pattern: Pattern) : Message
    class SelectMessage(
        override val declarations: List<Declaration>,
        val selectors: List<Expression>,
        val variants: List<Variant>,
    ) : Message

    sealed interface Declaration {
        val name: String
        val value: Expression?
    }
    class InputDeclaration(override val name: String, override val value: VariableExpression) : Declaration
    class LocalDeclaration(override val name: String, override val value: Expression?) : Declaration

    sealed interface LiteralOrCatchallKey
    class Variant(val keys: List<LiteralOrCatchallKey>, val value: Pattern) : LiteralOrCatchallKey
    class CatchallKey : LiteralOrCatchallKey {
        companion object {
            internal const val AS_KEY_STRING = "<<::CatchallKey::>>"
            @JvmStatic fun isCatchAll(key: String?): Boolean = key == AS_KEY_STRING
        }
    }

    class Pattern(val parts: MutableList<PatternPart> = mutableListOf())
    sealed interface PatternPart
    class StringPart(val value: String) : PatternPart

    sealed interface Expression : PatternPart {
        val attributes: List<Attribute>
    }
    class LiteralExpression(
        val arg: Literal,
        val function: FunctionRef?,
        override val attributes: List<Attribute> = emptyList(),
    ) : Expression
    class VariableExpression(
        val arg: VariableRef,
        val function: FunctionRef?,
        override val attributes: List<Attribute> = emptyList(),
    ) : Expression
    class FunctionExpression(
        val function: FunctionRef,
        override val attributes: List<Attribute> = emptyList(),
    ) : Expression
    class FunctionRef(val name: String, val options: Map<String, Option> = emptyMap())
    class Attribute(val name: String?, val value: LiteralOrVariableRef?)
    sealed interface LiteralOrVariableRef
    class Literal(val value: String) : LiteralOrVariableRef, LiteralOrCatchallKey
    class VariableRef(val name: String) : LiteralOrVariableRef
    class Option(val name: String, val value: LiteralOrVariableRef)
    class Markup(
        val kind: Kind,
        val name: String,
        val options: Map<String, Option> = emptyMap(),
        override val attributes: List<Attribute> = emptyList(),
    ) : Expression {
        enum class Kind { OPEN, CLOSE, STANDALONE }
    }
}

class MFParseException(message: String, errorOffset: Int) : ParseException(message, errorOffset)
