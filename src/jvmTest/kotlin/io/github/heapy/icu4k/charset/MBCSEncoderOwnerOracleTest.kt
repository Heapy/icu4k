package io.github.heapy.icu4k.charset

import com.ibm.icu.charset.CharsetICU
import com.ibm.icu.charset.CharsetCallback
import io.github.heapy.icu4k.util.BinaryBuffer
import java.nio.*
import java.nio.charset.*
import kotlin.test.*

class MBCSEncoderOwnerOracleTest {
    private fun field(o: Any, name: String): java.lang.reflect.Field {
        var c: Class<*>? = o.javaClass
        while (c != null) {
            try { return c.getDeclaredField(name).apply { isAccessible = true } } catch (_: NoSuchFieldException) { c = c.superclass }
        }
        error(name)
    }
    private fun get(o: Any, name: String) = field(o, name).get(o)
    @Test fun replacementChangesReachExistingAndNewEncodersAndExistingDecoder() {
        val type = Class.forName("com.ibm.icu.charset.CharsetMBCS")
        val ctor = type.getDeclaredConstructor(String::class.java, String::class.java, Array<String>::class.java).apply { isAccessible = true }
        for (name in listOf("euc-jp-2007", "ibm-1364_P110-2007", "ibm-1371_P100-1999")) {
            val cs = ctor.newInstance(name, "x-icu4k-owner", emptyArray<String>()) as CharsetICU
            val data = MBCSConverterData.load(name)
            val e = cs.newEncoder(); val other = cs.newEncoder(); val d = cs.newDecoder()
            val p = CharsetMBCSEncoder(data); val otherP = CharsetMBCSEncoder(data); val pd = CharsetMBCSDecoder(data)
            val original = e.replacement()
            assertTrue(data.subChar1 != 0.toByte())
            fun decodeCallback(): String {
                field(d, "invalidCharLength").setInt(d, 1); pd.invalidCharLength = 1
                val source = ByteBuffer.allocate(0); val portSource = BinaryBuffer(ByteArray(0))
                val target = CharBuffer.allocate(2); val portTarget = CharsetCharBuffer(CharArray(2))
                val result = CharsetCallback.TO_U_CALLBACK_SUBSTITUTE.call(d as com.ibm.icu.charset.CharsetDecoderICU, null, source, target, null, charArrayOf('A'), 1, CoderResult.malformedForLength(1))
                val actual = CharsetDecoderCallbacks.SUBSTITUTE.call(pd, null, portSource, portTarget, null, charArrayOf('A'), 1, CharsetCoderResult.malformedForLength(1))
                assertEquals(result.toString(), actual.toString(), name)
                assertEquals(target.position(), portTarget.position, name)
                assertContentEquals(CharArray(target.position()) { target[it] }, portTarget.array.copyOf(portTarget.position), name)
                return portTarget.array.concatToString(0, portTarget.position)
            }
            assertEquals(0x1a.toChar().toString(), decodeCallback())
            e.replaceWith(byteArrayOf(42)); p.replaceWith(byteArrayOf(42))
            assertEquals(0, pd.subChar1.toInt()); assertEquals(0, otherP.subChar1.toInt()); assertEquals(0, p.subChar1.toInt())
            assertEquals("\ufffd", decodeCallback())
            assertContentEquals(original, other.replacement()); assertContentEquals(original, otherP.replacement)
            assertContentEquals(original, cs.newEncoder().replacement()); assertContentEquals(original, CharsetMBCSEncoder(data).replacement)
            val shared = get(cs, "sharedData")!!; val static = get(shared, "staticData")!!
            assertSame(get(cs, "subChar"), get(static, "subChar")); assertSame(data.subChar, data.sharedData.staticData.subChar)
            assertContentEquals(get(cs, "subChar") as ByteArray, data.subChar)
            assertEquals((get(cs, "subCharLen") as Number).toInt(), data.subCharLength)
            val sourceInvalid = get(other, "invalidUCharBuffer") as CharArray; sourceInvalid[0] = 0x100.toChar(); otherP.invalidUCharBuffer[0] = 0x100.toChar()
            val target = ByteBuffer.allocate(8); val portTarget = BinaryBuffer(ByteArray(8))
            val source = CharBuffer.allocate(0); val portSource = CharsetCharBuffer(CharArray(0))
            val result = CharsetCallback.FROM_U_CALLBACK_SUBSTITUTE.call(other as com.ibm.icu.charset.CharsetEncoderICU, null, source, target, null, charArrayOf(0x100.toChar()), 1, 0x100, CoderResult.unmappableForLength(1))
            val actual = CharsetEncoderCallbacks.SUBSTITUTE.call(otherP, null, portSource, portTarget, null, charArrayOf(0x100.toChar()), 1, 0x100, CharsetCoderResult.unmappableForLength(1))
            assertEquals(result.toString(), actual.toString()); assertEquals(target.position(), portTarget.position)
            assertContentEquals(ByteArray(target.position()) { target[it] }, portTarget.bytes.copyOf(portTarget.position), name)
            assertContentEquals(byteArrayOf(42), portTarget.bytes.copyOf(portTarget.position), name)
        }
    }
}
