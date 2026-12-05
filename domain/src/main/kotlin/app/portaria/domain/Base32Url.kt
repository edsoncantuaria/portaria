package app.portaria.domain

/**
 * RFC 4648 Base32url (alphabet A-Z 2-7), no padding.
 * Decode is case-insensitive and rejects invalid characters/padding.
 */
object Base32Url {
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
    private val DECODE_TABLE = IntArray(256) { -1 }.also { table ->
        ALPHABET.forEachIndexed { index, c ->
            table[c.code] = index
            table[c.lowercaseChar().code] = index
        }
    }

    fun encode(data: ByteArray): String {
        if (data.isEmpty()) return ""
        val out = StringBuilder((data.size * 8 + 4) / 5)
        var buffer = 0
        var bitsLeft = 0
        for (b in data) {
            buffer = (buffer shl 8) or (b.toInt() and 0xFF)
            bitsLeft += 8
            while (bitsLeft >= 5) {
                bitsLeft -= 5
                out.append(ALPHABET[(buffer shr bitsLeft) and 0x1F])
            }
        }
        if (bitsLeft > 0) {
            out.append(ALPHABET[(buffer shl (5 - bitsLeft)) and 0x1F])
        }
        return out.toString()
    }

    fun decode(encoded: String): ByteArray {
        if (encoded.isEmpty()) return ByteArray(0)
        if (encoded.any { it == '=' }) {
            throw IllegalArgumentException("Base32url padding is not accepted")
        }
        val out = ArrayList<Byte>(encoded.length * 5 / 8)
        var buffer = 0
        var bitsLeft = 0
        for (c in encoded) {
            val value = c.code.let { if (it < 256) DECODE_TABLE[it] else -1 }
            if (value < 0) {
                throw IllegalArgumentException("Invalid Base32url character: '$c'")
            }
            buffer = (buffer shl 5) or value
            bitsLeft += 5
            if (bitsLeft >= 8) {
                bitsLeft -= 8
                out.add(((buffer shr bitsLeft) and 0xFF).toByte())
            }
        }
        // Reject non-zero trailing bits (canonical check)
        if (bitsLeft > 0) {
            val mask = (1 shl bitsLeft) - 1
            if ((buffer and mask) != 0) {
                throw IllegalArgumentException("Invalid Base32url trailing bits")
            }
        }
        return out.toByteArray()
    }
}
