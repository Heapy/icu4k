// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2006-2014, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.util.BinaryBuffer

/** Error handlers called with the failing input and the live stream cursors. */
object CharsetCallback {
    fun interface Decoder {
        fun call(
            decoder: CharsetDecoderICU, context: Any?, source: BinaryBuffer, target: CharsetCharBuffer,
            offsets: CharsetIntBuffer?, buffer: CharArray, length: Int, error: CharsetCoderResult,
        ): CharsetCoderResult
    }

    fun interface Encoder {
        fun call(
            encoder: CharsetEncoderICU, context: Any?, source: CharsetCharBuffer, target: BinaryBuffer,
            offsets: CharsetIntBuffer?, buffer: CharArray, length: Int, codePoint: Int, error: CharsetCoderResult,
        ): CharsetCoderResult
    }

    private fun from(callback: CharsetEncoderCallback) = Encoder { encoder, ctx, src, dst, offsets, chars, len, cp, error ->
        callback.call(encoder.runtime, ctx, src, dst, offsets, chars, len, cp, error)
    }

    private fun to(callback: CharsetDecoderCallback) = Decoder { decoder, ctx, src, dst, offsets, bytes, len, error ->
        callback.call(decoder.runtime, ctx, src, dst, offsets, bytes, len, error)
    }

    val FROM_U_CALLBACK_STOP = from(CharsetEncoderCallbacks.STOP)
    val FROM_U_CALLBACK_SKIP = from(CharsetEncoderCallbacks.SKIP)
    val FROM_U_CALLBACK_SUBSTITUTE = from(CharsetEncoderCallbacks.SUBSTITUTE)
    val FROM_U_CALLBACK_ESCAPE = from(CharsetEncoderCallbacks.ESCAPE)
    val TO_U_CALLBACK_STOP = to(CharsetDecoderCallbacks.STOP)
    val TO_U_CALLBACK_SKIP = to(CharsetDecoderCallbacks.SKIP)
    val TO_U_CALLBACK_SUBSTITUTE = to(CharsetDecoderCallbacks.SUBSTITUTE)
    val TO_U_CALLBACK_ESCAPE = to(CharsetDecoderCallbacks.ESCAPE)
}
