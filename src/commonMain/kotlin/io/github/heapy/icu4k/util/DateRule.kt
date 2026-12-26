// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2010, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

/** A recurring event, queried by instant or by calendar day. */
interface DateRule {
    fun firstAfter(start: Date): Date?
    fun firstBetween(start: Date, end: Date?): Date?
    fun isOn(date: Date): Boolean
    fun isBetween(start: Date, end: Date?): Boolean = firstBetween(start, end) != null
}
