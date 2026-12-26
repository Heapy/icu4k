// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.lang

import com.ibm.icu.lang.UCharacter as Source
import com.ibm.icu.lang.UCharacter.UnicodeBlock as SourceBlock
import io.github.heapy.icu4k.lang.UCharacter.UnicodeBlock
import kotlin.test.Test
import kotlin.test.assertEquals

class UnicodeBlockOracleTest {
    @Test
    fun everyPropertyConstantAndBlockLabel() {
        val nested = UCharacter::class.java.declaredClasses.associateBy { it.simpleName }
        for (type in Source::class.java.declaredClasses.filter { java.lang.reflect.Modifier.isPublic(it.modifiers) }) {
            val target = nested.getValue(type.simpleName)
            if (type.isEnum) {
                assertEquals(type.enumConstants.map { it.toString() }, target.enumConstants.map { it.toString() })
                continue
            }
            fun constants(owner: Class<*>) = owner.fields.filter { it.type == Int::class.javaPrimitiveType }
                .associate { it.name to it.getInt(null) }
            assertEquals(constants(type), constants(target), type.name)
        }
        for (field in SourceBlock::class.java.fields.filter { it.type == SourceBlock::class.java }) {
            val source = field.get(null) as SourceBlock
            val port = UnicodeBlock::class.java.getField(field.name).get(null) as UnicodeBlock
            assertEquals(source.id, port.getID(), field.name)
            assertEquals(source.toString(), port.toString(), field.name)
        }
    }

    @Test
    fun allCodePointsAndNames() {
        for (ch in -1..0x110000) assertEquals(SourceBlock.of(ch).id, UnicodeBlock.of(ch).getID())
        for (id in -1..347) {
            val label = SourceBlock.getInstance(id).toString()
            for (name in listOf(label, label.lowercase().replace('_', ' '), label.replace("_", ""))) {
                val expected = runCatching { SourceBlock.forName(name).id }.getOrNull()
                assertEquals(expected, runCatching { UnicodeBlock.forName(name).getID() }.getOrNull(), name)
            }
        }
    }
}
