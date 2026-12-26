// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2011-2016, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import io.github.heapy.icu4k.impl.timezone.TimeZoneGenericNamesCore
import io.github.heapy.icu4k.text.TimeZoneFormat.TimeType
import io.github.heapy.icu4k.text.TimeZoneFormatOwners
import io.github.heapy.icu4k.text.TimeZoneNames
import io.github.heapy.icu4k.util.Freezable
import io.github.heapy.icu4k.util.ICUSerializable
import io.github.heapy.icu4k.util.TimeZone
import io.github.heapy.icu4k.util.ULocale

/** Generic location and metazone names shared by formatting and prefix searches. */
open class TimeZoneGenericNames private constructor(
    private val locale: ULocale?,
    private val names: TimeZoneNames?,
    @kotlin.jvm.Transient internal val core: TimeZoneGenericNamesCore<TimeZone>,
) : Freezable<TimeZoneGenericNames>, ICUSerializable {
    constructor(locale: ULocale?, tznames: TimeZoneNames?) :
        this(locale, tznames, TimeZoneFormatOwners.newGeneric(locale, tznames))

    init {
        core.locationNameOverride = ::getGenericLocationName
    }

    enum class GenericNameType {
        LOCATION, LONG, SHORT;
        fun isFallbackTypeOf(type: GenericNameType?): Boolean {
            val other = type!!
            return this == LOCATION && other != LOCATION
        }
    }

    enum class Pattern(internal val key: String, internal val defaultValue: String) {
        REGION_FORMAT("regionFormat", "({0})"),
        FALLBACK_FORMAT("fallbackFormat", "{1} ({0})")
    }

    class GenericMatchInfo internal constructor(private val match: TimeZoneGenericNamesCore.GenericMatchInfo) {
        fun nameType(): GenericNameType? = match.nameType()
        fun tzID(): String? = match.tzID()
        fun timeType(): TimeType? = match.timeType()
        fun matchLength(): Int = match.matchLength()
    }

    open fun getDisplayName(zone: TimeZone?, type: GenericNameType?, date: Long): String? =
        core.getDisplayName(zone, type, date)
    open fun getGenericLocationName(canonicalTzID: String?): String? = core.getGenericLocationName(canonicalTzID)
    open fun setFormatPattern(type: Pattern?, pattern: String?): TimeZoneGenericNames = apply {
        if (isFrozen()) throw UnsupportedOperationException("Attempt to modify frozen object")
        core.setFormatPattern(type, pattern)
    }
    open fun findBestMatch(text: String?, start: Int, genericTypes: Set<GenericNameType>?): GenericMatchInfo? =
        core.findBestMatch(text, start, genericTypes)?.let(::GenericMatchInfo)
    open fun find(text: String?, start: Int, genericTypes: Set<GenericNameType>?): Collection<GenericMatchInfo>? =
        core.find(text, start, genericTypes)?.map(::GenericMatchInfo)
    override fun isFrozen(): Boolean = core.isFrozen()
    override fun freeze(): TimeZoneGenericNames = apply { core.freeze() }
    override fun cloneAsThawed(): TimeZoneGenericNames = TimeZoneGenericNames(locale, names, core.cloneAsThawed())

    private fun readResolve(): Any = TimeZoneGenericNames(locale, names)

    companion object {
        private const val serialVersionUID = 2729910342063468417L
        private val cache = object : SoftCache<String, TimeZoneGenericNames, ULocale>() {
            override fun createInstance(key: String, data: ULocale) = TimeZoneGenericNames(data, null).freeze()
        }

        fun getInstance(locale: ULocale?): TimeZoneGenericNames = cache.getInstance(locale!!.getBaseName(), locale)!!
    }
}
