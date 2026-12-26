package io.github.heapy.icu4k.charset

import kotlin.test.*

internal val mbcsEncoderCases = listOf("", "0000", "00410042", "00a500e90100", "001b000a0085", "4e005b57", "e000f8ff", "d800", "dc00", "d800dc00", "d8000041", "d83dde00", "dbffdfff", "ffff")
private val allUnits by lazy { CharArray(65536) { it.toChar() } }
private val allUnitsHex by lazy { allUnits.joinToString("") { it.code.toString(16).padStart(4, '0') } }

private fun mbcsEncoderRun(name: String, data: MBCSConverterData, hex: String, split: Int, cap: Int, mode: Int, seed: Int, backend: Int, fallback: Boolean, nio: Boolean, local: Boolean, bulk: Boolean): String {
    val encoder = CharsetMBCSEncoder(data).also {
        it.setFallbackUsed(fallback)
        encoderApplyConfiguration(it, mode, seed) { original ->
            var depth = 0
            CharsetEncoderCallback { e, context, source, target, offsets, buffer, length, cp, error ->
                if (depth >= 8) error else {
                    depth++
                    try { original.call(e, context, source, target, offsets, buffer, length, cp, error) } finally { depth-- }
                }
            }
        }
    }
    return encoderRuntimeRun(name, encoder, hex, split, cap, mode, seed, backend, nio, local, maxCalls = 64, prepared = if (bulk) allUnits else null) {
        listOf(data.subChar1.toInt(), data.subCharLength, data.subChar.contentHashCode(), data.sharedData.staticData.subChar.contentHashCode())
    }
}
class CharsetMBCSEncoderTest {
    private fun group(group: Int, part: Int = 0, parts: Int = 1) {
        var index = 0
        for (row in mbcsEncoderGoldenRows) {
            val f = row.split('|'); if (f[1].toInt() != group) continue
            if (index++ % parts != part) continue
            val name = f[0]; val data = MBCSConverterData.load(name)
            var hash = 1; var count = 0
            fun add(hex: String, split: Int, cap: Int, mode: Int, fallback: Boolean, seed: Int = 0, backend: Int = 0, nio: Boolean = false, local: Boolean = false) {
                val owner = if (mode in listOf(8, 9)) MBCSConverterData.load(name) else data
                hash = 31 * hash + mbcsEncoderRun(name, owner, hex, split, cap, mode, seed, backend, fallback, nio, local, group == 6).hashCode(); count++
            }
            for (fallback in listOf(false, true)) when (group) {
                0 -> for (hex in mbcsEncoderCases) for (split in listOf(1, 3)) for (cap in listOf(1, 3)) for (mode in listOf(0, 1, 2, 4)) add(hex, split, cap, mode, fallback)
                1, 2 -> for (hex in listOf("", "0041d800dc00", "4e005b57", "d8000041")) for (split in listOf(1, 3)) for (cap in listOf(1, 3)) for (mode in listOf(0, 1, 4)) add(hex, split, cap, mode, fallback, nio = group == 1, local = group == 2)
                3 -> for (hex in listOf("", "0041d800dc00", "0100")) for (seed in 1..5) for (cap in listOf(1, 3)) for (mode in listOf(0, 1, 4)) add(hex, 1, cap, mode, fallback, seed = seed)
                5 -> for (hex in mbcsEncoderExtensionInputs(data)) for (mode in listOf(0, 1, 4)) add(hex, if (mode == 4) 3 else 1, if (mode == 0) 1 else 3, mode, fallback, local = mode == 1)
                6 -> for (mode in listOf(1, 2)) add(allUnitsHex, 65536, 524288, mode, fallback)
                7 -> {
                    if (data.sharedData.mbcs.outputType.toInt() == 12) {
                        val original = data.options
                        for (bits in listOf(0x1000, 0x2000, 0x4000, 0x7000)) {
                            data.options = original or bits
                            for (hex in listOf("00414e005b570042", "4e005b57", "d800dc00")) for (cap in listOf(1, 2, 3)) add(hex, 3, cap, 1, fallback)
                        }
                        data.options = original
                    }
                    if ("gb18030" in name) for (cp in mbcsEncoderGBBoundaries) for (delta in -1..1) {
                        val c = cp + delta
                        if (c !in 0..0x10ffff) continue
                        for (split in listOf(1, 3)) for (cap in listOf(1, 2, 3)) add(mbcsEncoderHexCP(c), split, cap, 1, fallback)
                    }
                }
                8 -> {
                    val encoder = CharsetMBCSEncoder(data).apply { setFallbackUsed(fallback) }
                    val value = IntArray(1)
                    fun query(cp: Int) {
                        value[0] = 123
                        hash = 31 * hash + encoder.fromUChar32(cp, value, fallback); hash = 31 * hash + value[0]; count++
                    }
                    for (cp in 0..65535) query(cp)
                    for (cp in intArrayOf(0x10000, 0x1f600, 0xe0000, 0xf0000, 0xffffd, 0x100000, 0x10fffd, 0x10ffff)) query(cp)
                }
                4 -> for (hex in listOf("0041dfff0042", "4e000100")) for (backend in listOf(2, 4, 5, 7)) for (mode in listOf(8, 9, 6, 12, 13, 14, 15, 17)) add(hex, 1, 3, mode, fallback, backend = backend)
            }
            assertEquals(f[2].toInt(), count, row); assertEquals(f[3].toInt(), hash, row)
        }
        assertEquals(380, index, "converter configurations for group $group")
    }
    @Test fun everyExtensionStreamPartOne() = group(5, 0, 4)
    @Test fun everyExtensionStreamPartTwo() = group(5, 1, 4)
    @Test fun everyExtensionStreamPartThree() = group(5, 2, 4)
    @Test fun everyExtensionStreamPartFour() = group(5, 3, 4)
    // Keep individual Mocha cases bounded without sampling converters or changing trace order.
    @Test fun allUtf16UnitsPartOne() = group(6, 0, 8)
    @Test fun allUtf16UnitsPartTwo() = group(6, 1, 8)
    @Test fun allUtf16UnitsPartThree() = group(6, 2, 8)
    @Test fun allUtf16UnitsPartFour() = group(6, 3, 8)
    @Test fun allUtf16UnitsPartFive() = group(6, 4, 8)
    @Test fun allUtf16UnitsPartSix() = group(6, 5, 8)
    @Test fun allUtf16UnitsPartSeven() = group(6, 6, 8)
    @Test fun allUtf16UnitsPartEight() = group(6, 7, 8)
    @Test fun gb18030AndShiftOptionBoundariesMatchSource() = group(7)
    @Test fun everyBmpSimpleLookupMatchesSource() = group(8)
    @Test fun streamingSourceGoldensPartOne() = group(0, 0, 4)
    @Test fun streamingSourceGoldensPartTwo() = group(0, 1, 4)
    @Test fun streamingSourceGoldensPartThree() = group(0, 2, 4)
    @Test fun streamingSourceGoldensPartFour() = group(0, 3, 4)
    @Test fun nioSourceGoldens() = group(1)
    @Test fun independentChunkSourceGoldens() = group(2)
    @Test fun pendingReplaySourceGoldensPartOne() = group(3, 0, 4)
    @Test fun pendingReplaySourceGoldensPartTwo() = group(3, 1, 4)
    @Test fun pendingReplaySourceGoldensPartThree() = group(3, 2, 4)
    @Test fun pendingReplaySourceGoldensPartFour() = group(3, 3, 4)
    @Test fun callbacksAndBuffersSourceGoldens() = group(4)
}

internal fun mbcsEncoderHexCP(cp: Int): String = if (cp <= 65535) cp.toString(16).padStart(4, '0') else
    ((cp ushr 10) + 0xd7c0).toString(16).padStart(4, '0') + ((cp and 1023) + 0xdc00).toString(16).padStart(4, '0')
internal fun mbcsEncoderExtensionInputs(data: MBCSConverterData): List<String> = data.sharedData.mbcs.extIndexes?.let {
    fromUnicodeExtensionInputs(it).map { (cp, tail) -> mbcsEncoderHexCP(cp) + tail.joinToString("") { unit -> unit.code.toString(16).padStart(4, '0') } }
} ?: emptyList()
internal val mbcsEncoderGBBoundaries = listOf(0x10000,0x10ffff,0x9fa6,0xd7ff,0x452,0x1e3e,0x1e40,0x200f,0xe865,0xf92b,0x2643,0x2e80,0xfa2a,0xfe2f,0x3ce1,0x4055,0x361b,0x3917,0x49b8,0x4c76,0x4160,0x4336,0x478e,0x4946,0x44d7,0x464b,0xffe6,0xffff)
