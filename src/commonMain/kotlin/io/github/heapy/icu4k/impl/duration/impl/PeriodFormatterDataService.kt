// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2007-2015, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.duration.impl

import io.github.heapy.icu4k.impl.createAvailabilityLock
import io.github.heapy.icu4k.impl.data.DurationResourceData
import io.github.heapy.icu4k.util.MissingResourceException

abstract class PeriodFormatterDataService {
    abstract fun get(localeName: String): PeriodFormatterData
    abstract fun getAvailableLocales(): Collection<String>
}

/** Legacy duration resources use their own locale inventory and underscore fallback. */
class ResourceBasedPeriodFormatterDataService private constructor() : PeriodFormatterDataService() {
    private val locales = DurationResourceData.read("index.txt").lineSequence().map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith('#') }.toList()
    private val lock = createAvailabilityLock()
    private val records = mutableMapOf<String, DataRecord>()
    private val cache = mutableMapOf<String, PeriodFormatterData>()

    override fun getAvailableLocales(): Collection<String> = locales.toList()

    override fun get(localeName: String): PeriodFormatterData {
        val requested = localeName.substringBefore('@')
        return lock.withLock {
            cache.getOrPut(requested) {
                var id = requested
                while (id !in locales) {
                    if ('_' in id) id = id.substringBeforeLast('_')
                    else if (id != "test") id = "test"
                    else throw MissingResourceException("Duration data not found for  $requested", "data/", requested)
                }
                val record = records.getOrPut(id) {
                    val text = DurationResourceData.read("pfd_$id.xml")
                    DataRecord.read(id, XMLRecordReader(text))
                }
                PeriodFormatterData(requested, record)
            }
        }
    }

    companion object {
        private val singleton by lazy { ResourceBasedPeriodFormatterDataService() }
        fun getInstance(): ResourceBasedPeriodFormatterDataService = singleton
    }
}
