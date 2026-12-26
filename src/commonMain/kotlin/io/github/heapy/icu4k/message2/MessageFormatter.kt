// © 2022 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.message2

import io.github.heapy.icu4k.util.ULocale
import kotlin.jvm.JvmStatic

/** Locale-specific MessageFormat 2 formatter. Each call resolves its own variable bindings. */
class MessageFormatter private constructor(
    private val locale: ULocale,
    private val errorHandlingBehavior: ErrorHandlingBehavior,
    private val bidiIsolation: BidiIsolation,
    private val pattern: String,
    private val dataModel: MFDataModel.Message,
    functions: MFFunctionRegistry,
) {
    enum class ErrorHandlingBehavior { BEST_EFFORT, STRICT }
    enum class BidiIsolation { NONE, DEFAULT }

    private val formatter = MFDataModelFormatter(dataModel, locale, errorHandlingBehavior, bidiIsolation, functions)

    fun getLocale(): ULocale = locale
    fun getErrorHandlingBehavior(): ErrorHandlingBehavior = errorHandlingBehavior
    fun getBidiIsolation(): BidiIsolation = bidiIsolation
    fun getPattern(): String = pattern
    fun getDataModel(): MFDataModel.Message = dataModel

    fun formatToString(arguments: Map<String, Any?>?): String = formatter.format(arguments.orEmpty())
    fun format(arguments: Map<String, Any?>?): FormattedMessage = FormattedMessage(formatToString(arguments))

    class Builder internal constructor() {
        private var locale = ULocale.getDefault(ULocale.Category.FORMAT)
        private var pattern: String? = null
        private var dataModel: MFDataModel.Message? = null
        private var errors = ErrorHandlingBehavior.BEST_EFFORT
        private var isolation = BidiIsolation.NONE
        private var registry = MFFunctionRegistry.builder().build()

        fun setLocale(locale: ULocale): Builder = apply { this.locale = locale }
        fun setErrorHandlingBehavior(errorHandlingBehavior: ErrorHandlingBehavior): Builder = apply { errors = errorHandlingBehavior }
        fun setBidiIsolation(bidiIsolation: BidiIsolation): Builder = apply { isolation = bidiIsolation }
        fun setFunctionRegistry(functionRegistry: MFFunctionRegistry): Builder = apply { registry = functionRegistry }

        fun setPattern(pattern: String?): Builder = apply {
            this.pattern = pattern
            dataModel = null
        }

        fun setDataModel(dataModel: MFDataModel.Message?): Builder = apply {
            this.dataModel = dataModel
            pattern = null
        }

        fun build(): MessageFormatter {
            val model = dataModel
            val source = pattern ?: MFSerializer.dataModelToString(requireNotNull(model) {
                "You need to set either a pattern, or a dataModel, but not both."
            })
            val parsed = model ?: try {
                MFParser.parse(source)
            } catch (e: MFParseException) {
                throw IllegalArgumentException("Parse error:\nMessage: <<$source>>\nError: " + e.message + "\n")
            }
            return MessageFormatter(locale, errors, isolation, source, parsed, registry)
        }
    }

    companion object {
        @JvmStatic fun builder(): Builder = Builder()
    }
}
