// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2007-2015, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

import io.github.heapy.icu4k.impl.timezone.TimeZoneFactory
import kotlin.concurrent.Volatile

/** An iCalendar VTIMEZONE backed by ICU rules or a parsed component. */
class VTimeZone internal constructor(
    id: String,
    private val tz: BasicTimeZone,
    private val vtzlines: List<String>?,
    private val olsonzid: String?,
    private var tzurl: String?,
    private var lastmod: Date?,
) : BasicTimeZone(id) {
    @kotlin.jvm.Transient @Volatile private var frozen = false

    override fun getOffset(era: Int, year: Int, month: Int, day: Int, dayOfWeek: Int, milliseconds: Int): Int =
        tz.getOffset(era, year, month, day, dayOfWeek, milliseconds)

    override fun getOffset(date: Long, local: Boolean, offsets: IntArray?) = tz.getOffset(date, local, offsets)
    override fun getOffsetFromLocal(
        date: Long, nonExistingTimeOpt: LocalOption?, duplicatedTimeOpt: LocalOption?, offsets: IntArray?,
    ) = tz.getOffsetFromLocal(date, nonExistingTimeOpt, duplicatedTimeOpt, offsets)
    override fun getRawOffset(): Int = tz.getRawOffset()
    override fun inDaylightTime(date: Date?): Boolean = tz.inDaylightTime(date)
    override fun useDaylightTime(): Boolean = tz.useDaylightTime()
    override fun observesDaylightTime(): Boolean = tz.observesDaylightTime()
    override fun hasSameRules(other: TimeZone?): Boolean =
        this === other || tz.hasSameRules(if (other is VTimeZone) other.tz else other)
    override fun getNextTransition(base: Long, inclusive: Boolean) = tz.getNextTransition(base, inclusive)
    override fun getPreviousTransition(base: Long, inclusive: Boolean) = tz.getPreviousTransition(base, inclusive)
    override fun getTimeZoneRules(): Array<TimeZoneRule?> = tz.getTimeZoneRules()!!
    override fun getTimeZoneRules(start: Long): Array<TimeZoneRule?> = tz.getTimeZoneRules(start)!!
    override fun hasEquivalentTransitions(other: TimeZone?, start: Long, end: Long): Boolean =
        this === other || tz.hasEquivalentTransitions(other, start, end)

    override fun setRawOffset(offsetMillis: Int) {
        checkMutable()
        tz.setRawOffset(offsetMillis)
    }

    fun getTZURL(): String? = tzurl
    fun setTZURL(url: String?) {
        checkMutable()
        tzurl = url
    }

    fun getLastModified(): Date? = lastmod
    fun setLastModified(date: Date?) {
        checkMutable()
        lastmod = date
    }

    override fun isFrozen(): Boolean = frozen
    override fun freeze(): VTimeZone {
        frozen = true
        return this
    }

    private fun checkMutable() {
        if (frozen) throw UnsupportedOperationException("Attempt to modify a frozen VTimeZone instance.")
    }

    public override fun clone(): VTimeZone = if (frozen) this else cloneAsThawed()
    override fun cloneAsThawed(): VTimeZone =
        VTimeZone(getID()!!, tz.cloneAsThawed() as BasicTimeZone, vtzlines, olsonzid, tzurl, lastmod)

    /** Preserve original properties when writing an imported component. */
    fun write(writer: Appendable) {
        val output = VTimeZoneWriter(writer)
        if (vtzlines == null) output.write(tz, olsonzid, "", tzurl, lastmod)
        else output.replay(vtzlines, tzurl, lastmod)
    }

    /** Export the part of this zone's history starting at [start] epoch milliseconds. */
    fun write(writer: Appendable, start: Long) =
        writeRules(writer, getTimeZoneRules(start), "/Partial@$start")

    /** Export a pair of local annual rules near [time] or a single constant offset. */
    fun writeSimple(writer: Appendable, time: Long) =
        writeRules(writer, tz.getSimpleTimeZoneRulesNear(time), "/Simple@$time")

    private fun writeRules(writer: Appendable, rules: Array<TimeZoneRule?>, suffix: String) {
        val selected = RuleBasedTimeZone(tz.getID(), rules.first() as InitialTimeZoneRule)
        for (i in 1 until rules.size) selected.addTransitionRule(rules[i])
        VTimeZoneWriter(writer).write(selected, olsonzid, suffix, tzurl, lastmod)
    }

    companion object {
        private const val serialVersionUID = -6851467294127795902L

        fun create(tzid: String): VTimeZone? {
            val frozen = TimeZoneFactory.runtime.getFrozenICUTimeZone(tzid, true) ?: return null
            val tz = frozen.cloneAsThawed() as BasicTimeZone
            return VTimeZone(tzid, tz, null, tz.getID(), null, null)
        }

        /** Parse the first VTIMEZONE in an iCalendar document. */
        fun parse(text: CharSequence): VTimeZone? = create(text.lineSequence())

        /** Consume physical lines through END:VTIMEZONE, leaving any subsequent components unread. */
        fun create(lines: Sequence<String>): VTimeZone? = VTimeZoneParser().parse(lines)
    }
}
