// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1999-2014, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.lang

import io.github.heapy.icu4k.text.UTF16

/** Iterate script runs with paired punctuation inheriting the script of its opening character. */
@Deprecated("Legacy ICU script-run iterator")
class UScriptRun() {
    private var text = CharArray(0)
    private var start = 0
    private var limit = 0
    private var runStart = 0
    private var runLimit = 0
    private var script = UScript.INVALID_CODE

    // Keep the 32-entry ring per iterator so interleaved traversals cannot overwrite each other's pairs.
    private val pairs = IntArray(DEPTH)
    private val scripts = IntArray(DEPTH)
    private var top = -1
    private var depth = 0

    constructor(text: String?) : this() { reset(text) }
    constructor(text: String?, start: Int, count: Int) : this() { reset(text, start, count) }
    constructor(chars: CharArray?) : this() { reset(chars) }
    constructor(chars: CharArray?, start: Int, count: Int) : this() { reset(chars, start, count) }

    fun reset() {
        runStart = start
        runLimit = start
        script = UScript.INVALID_CODE
        depth = 0
        top = -1
    }

    fun reset(start: Int, count: Int) {
        require(start >= 0 && count >= 0 && start <= text.size - count)
        this.start = start
        limit = start + count
        reset()
    }

    fun reset(chars: CharArray?, start: Int, count: Int) {
        text = chars ?: CharArray(0)
        reset(start, count)
    }

    fun reset(chars: CharArray?) = reset(chars, 0, chars?.size ?: 0)
    fun reset(str: String?, start: Int, count: Int) = reset(str?.toCharArray(), start, count)
    fun reset(str: String?) = reset(str, 0, str?.length ?: 0)

    fun getScriptStart(): Int = runStart
    fun getScriptLimit(): Int = runLimit
    fun getScriptCode(): Int = script

    private fun pop() {
        if (depth == 0) return
        depth--
        top = if (depth == 0) -1 else (top - 1) and MASK
    }

    fun next(): Boolean {
        if (runLimit >= limit) return false
        script = UScript.COMMON
        runStart = runLimit
        var pending = 0
        while (runLimit < limit) {
            val cp = UTF16.charAt(text, start, limit, runLimit - start)
            var candidate = UScript.getScript(cp)
            val pair = if (cp in 0x28..0x301b) PAIRED.indexOf(cp.toChar()) else -1
            if (pair >= 0) {
                if (pair and 1 == 0) {
                    top = (top + 1) and MASK
                    pairs[top] = pair
                    scripts[top] = script
                    depth = minOf(depth + 1, DEPTH)
                    pending = minOf(pending + 1, DEPTH)
                } else {
                    while (depth > 0 && pairs[top] != pair - 1) {
                        pop()
                        if (pending > 0) pending--
                    }
                    if (depth > 0) candidate = scripts[top]
                }
            }

            if (script > UScript.INHERITED && candidate > UScript.INHERITED && script != candidate) break
            if (script <= UScript.INHERITED && candidate > UScript.INHERITED) {
                script = candidate
                repeat(pending) { scripts[(top - it) and MASK] = script }
                pending = 0
            }
            if (pair >= 0 && pair and 1 != 0) {
                pop()
                if (pending > 0) pending--
            }
            runLimit += UTF16.getCharCount(cp)
        }
        return true
    }

    private companion object {
        const val DEPTH = 32
        const val MASK = DEPTH - 1
        const val PAIRED = "()<>[]{}«»‘’“”‹›〈〉《》「」『』【】〔〕〖〗〘〙〚〛"
    }
}
