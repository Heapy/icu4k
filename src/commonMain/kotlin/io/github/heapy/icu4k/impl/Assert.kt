// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2005-2006, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

object Assert {
    fun fail(e: Exception): Nothing = fail(e.toString())
    fun fail(msg: String?): Nothing = throw IllegalStateException("failure '$msg'")
    fun assrt(value: Boolean) = check(value) { "assert failed" }
    fun assrt(msg: String?, value: Boolean) = check(value) { "assert '$msg' failed" }
}
