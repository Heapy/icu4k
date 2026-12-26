// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2003-2016, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import io.github.heapy.icu4k.impl.timezone.ZoneMetaCore
import io.github.heapy.icu4k.util.Output
import io.github.heapy.icu4k.util.SimpleTimeZone
import io.github.heapy.icu4k.util.TimeZone
import io.github.heapy.icu4k.util.UResourceBundle

/** CLDR identifiers and cached immutable time-zone prototypes. */
object ZoneMeta {
    private val lock = createAvailabilityLock()
    private val systemZones = mutableMapOf<String?, OlsonTimeZone?>()
    private val customZones = mutableMapOf<Int, SimpleTimeZone>()

    fun getAvailableIDs(type: TimeZone.SystemTimeZoneType?, region: String?, rawOffset: Int?): Set<String> =
        ZoneMetaCore.getAvailableIDs(type?.let { ZoneMetaCore.SystemTimeZoneType.valueOf(it.name) }, region, rawOffset)
    fun countEquivalentIDs(id: String?): Int = ZoneMetaCore.countEquivalentIDs(id)
    fun getEquivalentID(id: String?, index: Int): String = ZoneMetaCore.getEquivalentID(id, index)
    fun getCanonicalCLDRID(zone: TimeZone?): String? =
        if (zone is OlsonTimeZone) zone.getCanonicalID() else getCanonicalCLDRID(zone!!.getID())
    fun getCanonicalCLDRID(id: String?): String? = ZoneMetaCore.getCanonicalCLDRID(id)
    fun getIanaID(id: String?): String? = ZoneMetaCore.getIanaID(id)
    fun getRegion(id: String?): String? = ZoneMetaCore.getRegion(id)
    fun getCanonicalCountry(id: String?): String? = ZoneMetaCore.getCanonicalCountry(id)
    fun getCanonicalCountry(id: String?, isPrimary: Output<Boolean>?): String? =
        ZoneMetaCore.getCanonicalCountry(id, isPrimary)
    fun openOlsonResource(top: UResourceBundle?, id: String?): UResourceBundle? =
        ZoneMetaCore.openOlsonResource(top, id)

    fun getSystemTimeZone(id: String?): OlsonTimeZone? = lock.withLock {
        if (systemZones.containsKey(id)) systemZones[id]
        else ZoneMetaCore.getSystemTimeZoneCore(id)?.let { OlsonTimeZone(it).apply { freeze() } }
            .also { systemZones[id] = it }
    }

    fun getCustomTimeZone(id: String?): SimpleTimeZone? {
        val prototype = ZoneMetaCore.getCustomTimeZoneCore(id) ?: return null
        // Different sub-minute offsets can all display as "GMT".
        return lock.withLock {
            customZones.getOrPut(prototype.getRawOffset()) { SimpleTimeZone(prototype).apply { freeze() } }
        }
    }

    fun getCustomTimeZone(offset: Int): SimpleTimeZone = SimpleTimeZone(offset, ZoneMetaCore.customIDForOffset(offset))
    fun getCustomID(id: String?): String? = ZoneMetaCore.getCustomID(id)
    fun getShortID(zone: TimeZone?): String? = getCanonicalCLDRID(zone)?.let { ZoneMetaCore.getShortID(it) }
    fun getShortID(id: String?): String? = ZoneMetaCore.getShortID(id)
}
