// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2007-2009, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.duration.impl

/** ICU duration grammar and affix data, in the order used by its XML records. */
class DataRecord {
    internal var pl: Int = 0
    internal var pluralNames: Array<Array<String?>>? = null
    internal var genders: IntArray? = null
    internal var singularNames: Array<String?>? = null
    internal var halfNames: Array<String?>? = null
    internal var numberNames: Array<String?>? = null
    internal var mediumNames: Array<String?>? = null
    internal var shortNames: Array<String?>? = null
    internal var measures: Array<String?>? = null
    internal var rqdSuffixes: Array<String?>? = null
    internal var optSuffixes: Array<String?>? = null
    internal var halves: Array<String?>? = null
    internal var halfPlacements: IntArray? = null
    internal var halfSupport: IntArray? = null
    internal var fifteenMinutes: String? = null
    internal var fiveMinutes: String? = null
    internal var requiresDigitSeparator: Boolean = false
    internal var digitPrefix: String? = null
    internal var countSep: String? = null
    internal var shortUnitSep: String? = null
    internal var unitSep: Array<String?>? = null
    internal var unitSepRequiresDP: BooleanArray? = null
    internal var requiresSkipMarker: BooleanArray? = null
    internal var numberSystem: Int = 0
    internal var zero: Char = '\u0000'
    internal var decimalSep: Char = '\u0000'
    internal var omitSingularCount: Boolean = false
    internal var omitDualCount: Boolean = false
    internal var zeroHandling: Int = 0
    internal var decimalHandling: Int = 0
    internal var fractionHandling: Int = 0
    internal var skippedUnitMarker: String? = null
    internal var allowZero: Boolean = false
    internal var weeksAloneOnly: Boolean = false
    internal var useMilliseconds: Int = 0
    internal var scopeData: Array<ScopeData>? = null

    class ScopeData {
        internal var prefix: String? = null
        internal var requiresDigitPrefix = false
        internal var suffix: String? = null

        fun write(output: RecordWriter) {
            output.open("ScopeData")
            output.string("prefix", prefix)
            output.bool("requiresDigitPrefix", requiresDigitPrefix)
            output.string("suffix", suffix)
            output.close()
        }

        companion object {
            fun read(input: RecordReader): ScopeData? {
                if (!input.open("ScopeData")) return null
                val result = ScopeData()
                result.prefix = input.string("prefix")
                result.requiresDigitPrefix = input.bool("requiresDigitPrefix")
                result.suffix = input.string("suffix")
                return if (input.close()) result else null
            }
        }
    }

    fun write(output: RecordWriter) {
        output.open("DataRecord")
        output.namedIndex("pl", EPluralization.names, pl)
        output.stringTable("pluralName", pluralNames)
        output.namedIndexArray("gender", EGender.names, genders)
        output.stringArray("singularName", singularNames)
        output.stringArray("halfName", halfNames)
        output.stringArray("numberName", numberNames)
        output.stringArray("mediumName", mediumNames)
        output.stringArray("shortName", shortNames)
        output.stringArray("measure", measures)
        output.stringArray("rqdSuffix", rqdSuffixes)
        output.stringArray("optSuffix", optSuffixes)
        output.stringArray("halves", halves)
        output.namedIndexArray("halfPlacement", EHalfPlacement.names, halfPlacements)
        output.namedIndexArray("halfSupport", EHalfSupport.names, halfSupport)
        output.string("fifteenMinutes", fifteenMinutes)
        output.string("fiveMinutes", fiveMinutes)
        output.bool("requiresDigitSeparator", requiresDigitSeparator)
        output.string("digitPrefix", digitPrefix)
        output.string("countSep", countSep)
        output.string("shortUnitSep", shortUnitSep)
        output.stringArray("unitSep", unitSep)
        output.boolArray("unitSepRequiresDP", unitSepRequiresDP)
        output.boolArray("requiresSkipMarker", requiresSkipMarker)
        output.namedIndex("numberSystem", ENumberSystem.names, numberSystem)
        output.character("zero", zero)
        output.character("decimalSep", decimalSep)
        output.bool("omitSingularCount", omitSingularCount)
        output.bool("omitDualCount", omitDualCount)
        output.namedIndex("zeroHandling", EZeroHandling.names, zeroHandling)
        output.namedIndex("decimalHandling", EDecimalHandling.names, decimalHandling)
        output.namedIndex("fractionHandling", EFractionHandling.names, fractionHandling)
        output.string("skippedUnitMarker", skippedUnitMarker)
        output.bool("allowZero", allowZero)
        output.bool("weeksAloneOnly", weeksAloneOnly)
        output.namedIndex("useMilliseconds", EMilliSupport.names, useMilliseconds)
        scopeData?.let { scopes ->
            output.open("ScopeDataList")
            for (scope in scopes) scope.write(output)
            output.close()
        }
        output.close()
    }

    companion object {
        fun read(locale: String, input: RecordReader): DataRecord {
            check(input.open("DataRecord")) { "did not find DataRecord while reading $locale" }
            val record = DataRecord()
            record.pl = input.namedIndex("pl", EPluralization.names)
            record.pluralNames = input.stringTable("pluralName")
            record.genders = input.namedIndexArray("gender", EGender.names)
            record.singularNames = input.stringArray("singularName")
            record.halfNames = input.stringArray("halfName")
            record.numberNames = input.stringArray("numberName")
            record.mediumNames = input.stringArray("mediumName")
            record.shortNames = input.stringArray("shortName")
            record.measures = input.stringArray("measure")
            record.rqdSuffixes = input.stringArray("rqdSuffix")
            record.optSuffixes = input.stringArray("optSuffix")
            record.halves = input.stringArray("halves")
            record.halfPlacements = input.namedIndexArray("halfPlacement", EHalfPlacement.names)
            record.halfSupport = input.namedIndexArray("halfSupport", EHalfSupport.names)
            record.fifteenMinutes = input.string("fifteenMinutes")
            record.fiveMinutes = input.string("fiveMinutes")
            record.requiresDigitSeparator = input.bool("requiresDigitSeparator")
            record.digitPrefix = input.string("digitPrefix")
            record.countSep = input.string("countSep")
            record.shortUnitSep = input.string("shortUnitSep")
            record.unitSep = input.stringArray("unitSep")
            record.unitSepRequiresDP = input.boolArray("unitSepRequiresDP")
            record.requiresSkipMarker = input.boolArray("requiresSkipMarker")
            record.numberSystem = input.namedIndex("numberSystem", ENumberSystem.names)
            record.zero = input.character("zero")
            record.decimalSep = input.character("decimalSep")
            record.omitSingularCount = input.bool("omitSingularCount")
            record.omitDualCount = input.bool("omitDualCount")
            record.zeroHandling = input.namedIndex("zeroHandling", EZeroHandling.names)
            record.decimalHandling = input.namedIndex("decimalHandling", EDecimalHandling.names)
            record.fractionHandling = input.namedIndex("fractionHandling", EFractionHandling.names)
            record.skippedUnitMarker = input.string("skippedUnitMarker")
            record.allowZero = input.bool("allowZero")
            record.weeksAloneOnly = input.bool("weeksAloneOnly")
            record.useMilliseconds = input.namedIndex("useMilliseconds", EMilliSupport.names)
            if (input.open("ScopeDataList")) {
                val scopes = mutableListOf<ScopeData>()
                while (true) scopes.add(ScopeData.read(input) ?: break)
                if (input.close()) record.scopeData = scopes.toTypedArray()
            }
            check(input.close()) { "null data read while reading $locale" }
            return record
        }
    }

    object ETimeLimit {
        const val NOLIMIT = 0
        const val LT = 1
        const val MT = 2
        val names = arrayOf("NOLIMIT", "LT", "MT")
    }

    object ETimeDirection {
        const val NODIRECTION = 0
        const val PAST = 1
        const val FUTURE = 2
        val names = arrayOf("NODIRECTION", "PAST", "FUTURE")
    }

    object EUnitVariant {
        const val PLURALIZED = 0
        const val MEDIUM = 1
        const val SHORT = 2
        val names = arrayOf("PLURALIZED", "MEDIUM", "SHORT")
    }

    object ECountVariant {
        const val INTEGER = 0
        const val INTEGER_CUSTOM = 1
        const val HALF_FRACTION = 2
        const val DECIMAL1 = 3
        const val DECIMAL2 = 4
        const val DECIMAL3 = 5
        val names = arrayOf("INTEGER", "INTEGER_CUSTOM", "HALF_FRACTION", "DECIMAL1", "DECIMAL2", "DECIMAL3")
    }

    object EPluralization {
        const val NONE = 0
        const val PLURAL = 1
        const val DUAL = 2
        const val PAUCAL = 3
        const val HEBREW = 4
        const val ARABIC = 5
        val names = arrayOf("NONE", "PLURAL", "DUAL", "PAUCAL", "HEBREW", "ARABIC")
    }

    object EHalfPlacement {
        const val PREFIX = 0
        const val AFTER_FIRST = 1
        const val LAST = 2
        val names = arrayOf("PREFIX", "AFTER_FIRST", "LAST")
    }

    object ENumberSystem {
        const val DEFAULT = 0
        const val CHINESE_TRADITIONAL = 1
        const val CHINESE_SIMPLIFIED = 2
        const val KOREAN = 3
        val names = arrayOf("DEFAULT", "CHINESE_TRADITIONAL", "CHINESE_SIMPLIFIED", "KOREAN")
    }

    object EZeroHandling {
        const val ZPLURAL = 0
        const val ZSINGULAR = 1
        val names = arrayOf("ZPLURAL", "ZSINGULAR")
    }

    object EDecimalHandling {
        const val DPLURAL = 0
        const val DSINGULAR = 1
        const val DSINGULAR_SUBONE = 2
        const val DPAUCAL = 3
        val names = arrayOf("DPLURAL", "DSINGULAR", "DSINGULAR_SUBONE", "DPAUCAL")
    }

    object EFractionHandling {
        const val FPLURAL = 0
        const val FSINGULAR_PLURAL = 1
        const val FSINGULAR_PLURAL_ANDAHALF = 2
        const val FPAUCAL = 3
        val names = arrayOf("FPLURAL", "FSINGULAR_PLURAL", "FSINGULAR_PLURAL_ANDAHALF", "FPAUCAL")
    }

    object EHalfSupport {
        const val YES = 0
        const val NO = 1
        const val ONE_PLUS = 2
        val names = arrayOf("YES", "NO", "ONE_PLUS")
    }

    object EMilliSupport {
        const val YES = 0
        const val NO = 1
        const val WITH_SECONDS = 2
        val names = arrayOf("YES", "NO", "WITH_SECONDS")
    }

    object ESeparatorVariant {
        const val NONE = 0
        const val SHORT = 1
        const val FULL = 2
        val names = arrayOf("NONE", "SHORT", "FULL")
    }

    object EGender {
        const val M = 0
        const val F = 1
        const val N = 2
        val names = arrayOf("M", "F", "N")
    }
}
