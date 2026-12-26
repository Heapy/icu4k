package io.github.heapy.icu4k.charset

import java.nio.CharBuffer
import kotlin.test.Test

class CharsetUtf7OracleTest {
    private fun oracle(imap: Boolean) = StreamingCodecOracle(
        if (imap) "IMAP-mailbox-name" else "UTF-7",
        { CharsetUtf7Decoder(imap) }, { CharsetUtf7Encoder(imap) },
    )

    @Test fun directAndShiftedTransitionsMatchSource() {
        for (imap in listOf(false, true)) {
            val prefix = if (imap) "&" else "+"
            val texts = listOf(
                "", "A", "A+&B", "£+", "£&", "££A", "£££A", "££££-", "1€!€?", "台北/日本語",
                "😀\t\n\r", "\u0000\\~\u007f", "®≢Α.", "x\uffff,y", "😀£AB", "a" + 0xd800.toChar(),
                0xdc00.toChar().toString() + "!", "Я /\u3000/京 ", "+-&-",
            )
            val inputs = listOf(
                "", "-", "--", "-+", "!", "A", "A-", "AA-", "AAA", "AAA-", "AAB-", "AAAA-", "ABCDEFGH",
                "ABCDEFGH-", "ABCDEF-", "AOk!", "AOk-A", "AEI-", "AH4-", "AAo-", "AOk-AOk-", "////-", ",,8-",
                "AAoAJA-","A\u0000", "A~", "A\\", "AAAAAAA=", "2D3eAA-", "ZeVnLIqe-", "U,BTFw-", "A\tB",
            ).map { (prefix + it).encodeToByteArray() } + texts.map { it.encodeToByteArray() }
            oracle(imap).compareStreams(texts, inputs)
        }
    }

    @Test fun allUtf16UnitsAndEveryShiftedOctetMatchSource() {
        val text = CharArray(65536) { it.toChar() }.concatToString()
        for (imap in listOf(false, true)) {
            val codec = oracle(imap)
            codec.encode(text, text.length, 5 * text.length, CharsetCodingErrorAction.REPORT)
            val bytes = codec.reference.newEncoder().encode(CharBuffer.wrap(text))
            val encoded = ByteArray(bytes.remaining()).also { bytes.get(it) }
            codec.decode(encoded, encoded.size, text.length + 4, CharsetCodingErrorAction.REPORT)
            val shift = if (imap) "&" else "+"
            for (counter in 0..8) {
                val prefix = (shift + "ABCDEFGH".take(counter)).encodeToByteArray()
                for (b in 0..255) {
                    val input = prefix + b.toByte() + '-'.code.toByte()
                    codec.decode(input, input.size, 16, CharsetCodingErrorAction.REPORT)
                    codec.decode(input, prefix.size, 4, CharsetCodingErrorAction.REPLACE)
                }
            }
        }
    }
}
