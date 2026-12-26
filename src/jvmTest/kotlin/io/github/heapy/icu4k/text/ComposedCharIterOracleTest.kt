// SPDX-License-Identifier: Unicode-3.0
@file:Suppress("DEPRECATION")

package io.github.heapy.icu4k.text

import com.ibm.icu.text.ComposedCharIter as Icu
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ComposedCharIterOracleTest {
    @Test
    fun compareCompleteBmpTraversalsIncludingExhaustion() {
        for (compat in listOf(false, true)) {
            val ref = Icu(compat, 0)
            val actual = ComposedCharIter(compat, 0)
            while (ref.hasNext()) {
                assertEquals(ref.hasNext(), actual.hasNext())
                assertEquals(ref.decomposition(), actual.decomposition())
                assertEquals(ref.next(), actual.next())
                assertEquals(ref.decomposition(), actual.decomposition())
            }
            assertFalse(actual.hasNext())
            assertEquals(ref.next(), actual.next())
            assertEquals(ref.decomposition(), actual.decomposition())
            assertEquals(ref.next(), actual.next())
        }
    }
}
