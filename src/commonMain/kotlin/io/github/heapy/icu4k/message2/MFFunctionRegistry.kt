// © 2022 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.message2

import io.github.heapy.icu4k.util.ULocale
import kotlin.jvm.JvmStatic
import kotlin.reflect.KClass

interface Function {
    fun formatToString(toFormat: Any?, variableOptions: Map<String, Any?>): String? =
        format(toFormat, variableOptions)?.toString()
    fun format(toFormat: Any?, variableOptions: Map<String, Any?>): FormattedPlaceholder?
    fun matches(value: Any?, keys: List<String>, variableOptions: Map<String, Any?>): List<String>? = null
}

fun interface FunctionFactory {
    fun create(locale: ULocale, fixedOptions: Map<String, Any?>): Function
}

/** Maps NFC function names and default argument types to formatter and selector factories. */
class MFFunctionRegistry private constructor(
    private val functions: Map<String, FunctionFactory>,
    private val defaults: Map<KClass<*>, String>,
) {
    fun getFunction(functionName: String?): FunctionFactory? =
        functionName?.let { functions[StringUtils.toNfc(it)] }

    fun getFunctionNames(): Set<String> = functions.keys.toSet()
    fun getDefaultFunctionTypes(): Set<KClass<*>> = defaults.keys.toSet()

    fun getDefaultFunctionNameForType(clazz: KClass<*>): String? {
        defaults[clazz]?.let { return it }
        return when (clazz) {
            Int::class, Long::class, Float::class, Double::class, Short::class, Byte::class -> defaults[Number::class]
            String::class, StringBuilder::class -> defaults[CharSequence::class]
            else -> null
        } ?: defaults[Any::class]
    }

    internal fun defaultFor(value: Any): String? =
        defaults[value::class] ?: defaults.entries.firstOrNull { it.key.isInstance(value) }?.value

    class Builder internal constructor() {
        private val functions = mutableMapOf<String, FunctionFactory>()
        private val defaults = mutableMapOf<KClass<*>, String>()

        fun addAll(functionRegistry: MFFunctionRegistry): Builder = apply {
            functions.putAll(functionRegistry.functions)
            defaults.putAll(functionRegistry.defaults)
        }

        fun setFunction(functionName: String, functionFactory: FunctionFactory): Builder = apply {
            functions[StringUtils.toNfc(functionName)] = functionFactory
        }

        fun removeFunction(functionName: String): Builder = apply { functions.remove(StringUtils.toNfc(functionName)) }
        fun clearFunctions(): Builder = apply { functions.clear() }

        fun setDefaultFunctionNameForType(clazz: KClass<*>, functionName: String): Builder = apply {
            defaults[clazz] = StringUtils.toNfc(functionName)
        }

        fun removeDefaultFunctionNameForType(clazz: KClass<*>): Builder = apply { defaults.remove(clazz) }
        fun clearDefaultFunctionNames(): Builder = apply { defaults.clear() }

        fun build(): MFFunctionRegistry = MFFunctionRegistry(functions.toMap(), defaults.toMap())
    }

    companion object {
        @JvmStatic fun builder(): Builder = Builder()
    }
}
