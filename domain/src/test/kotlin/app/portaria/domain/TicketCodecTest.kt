package app.portaria.domain

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class TicketCodecTest {
    private val codec = TicketCodec()

    // Fictional fixture key generated deterministically in test (not a real secret).
    private val fixtureKey: ByteArray = "demo-key-portaria-2026".toByteArray(Charsets.UTF_8)

    private val fixedToken = "PTR1.EVT-DEMO-2026.TKT-0001.VIP.GCI4VSIS3K3FRNVE"
    private val fixedMessage = "PTR1.EVT-DEMO-2026.TKT-0001.VIP"
    private val fixedSignatureBase32 = "GCI4VSIS3K3FRNVE"

    @Test
    fun `fixed vector decodes and verifies`() {
        val payload = codec.decode(fixedToken)
        assertEquals("EVT-DEMO-2026", payload.eventId)
        assertEquals("TKT-0001", payload.ticketId)
        assertEquals(TicketType.VIP, payload.type)
        assertEquals(fixedMessage, payload.message)
        assertEquals(fixedSignatureBase32, Base32Url.encode(payload.signature))
        assertTrue(codec.verifySignature(payload, fixtureKey))
    }

    @Test
    fun `fixed vector encodes back to same token`() {
        val payload = codec.decode(fixedToken)
        assertEquals(fixedToken, codec.encode(payload))
    }

    @Test
    fun `sign produces expected fixed signature`() {
        val sig = codec.sign("EVT-DEMO-2026", "TKT-0001", TicketType.VIP, fixtureKey)
        assertEquals(fixedSignatureBase32, Base32Url.encode(sig))
        assertEquals(10, sig.size)
    }

    @Test
    fun `roundtrip for all ticket types`() {
        for (type in TicketType.entries) {
            val payload = codec.createSigned("EVT1", "T1", type, fixtureKey)
            val token = codec.encode(payload)
            val decoded = codec.decode(token)
            assertEquals(payload.eventId, decoded.eventId)
            assertEquals(payload.ticketId, decoded.ticketId)
            assertEquals(payload.type, decoded.type)
            assertTrue(codec.verifySignature(decoded, fixtureKey))
        }
    }

    @Test
    fun `tampering eventId invalidates signature`() {
        val payload = codec.decode(fixedToken)
        val tampered = payload.copy(eventId = "EVT-OTHER")
        assertFalse(codec.verifySignature(tampered, fixtureKey))
    }

    @Test
    fun `tampering ticketId invalidates signature`() {
        val payload = codec.decode(fixedToken)
        val tampered = payload.copy(ticketId = "TKT-9999")
        assertFalse(codec.verifySignature(tampered, fixtureKey))
    }

    @Test
    fun `tampering type invalidates signature`() {
        val payload = codec.decode(fixedToken)
        val tampered = payload.copy(type = TicketType.PISTA)
        assertFalse(codec.verifySignature(tampered, fixtureKey))
    }

    @Test
    fun `tampering signature invalidates verification`() {
        val payload = codec.decode(fixedToken)
        val badSig = payload.signature.copyOf().also { it[0] = (it[0].toInt() xor 0xFF).toByte() }
        val tampered = payload.copy(signature = badSig)
        assertFalse(codec.verifySignature(tampered, fixtureKey))
    }

    @Test
    fun `wrong key invalidates signature`() {
        val payload = codec.decode(fixedToken)
        val otherKey = "other-fixture-key".toByteArray(Charsets.UTF_8)
        assertFalse(codec.verifySignature(payload, otherKey))
    }

    @Test
    fun `decode rejects wrong prefix`() {
        assertThrows(TicketFormatException::class.java) {
            codec.decode("PTR2.EVT-DEMO-2026.TKT-0001.VIP.GCI4VSIS3K3FRNVE")
        }
    }

    @Test
    fun `decode rejects wrong part count`() {
        assertThrows(TicketFormatException::class.java) { codec.decode("PTR1.only") }
        assertThrows(TicketFormatException::class.java) { codec.decode("PTR1.A.B.C.D.E") }
    }

    @Test
    fun `decode rejects unknown type`() {
        assertThrows(TicketFormatException::class.java) {
            codec.decode("PTR1.EVT-DEMO-2026.TKT-0001.ADMIN.GCI4VSIS3K3FRNVE")
        }
    }

    @Test
    fun `decode rejects bad base32 signature`() {
        assertThrows(TicketFormatException::class.java) {
            codec.decode("PTR1.EVT-DEMO-2026.TKT-0001.VIP.NOT!BASE32")
        }
    }

    @Test
    fun `decode rejects wrong signature length`() {
        val shortSig = Base32Url.encode(ByteArray(5) { 1 })
        assertThrows(TicketFormatException::class.java) {
            codec.decode("PTR1.EVT-DEMO-2026.TKT-0001.VIP.$shortSig")
        }
    }

    @Test
    fun `decode rejects empty fields`() {
        assertThrows(TicketFormatException::class.java) {
            codec.decode("PTR1..TKT-0001.VIP.GCI4VSIS3K3FRNVE")
        }
    }

    @Test
    fun `decode rejects field with dot`() {
        assertThrows(TicketFormatException::class.java) {
            codec.decode("PTR1.EVT.DEMO.TKT-0001.VIP.GCI4VSIS3K3FRNVE")
        }
    }

    @Test
    fun `constant time equals returns false for different length`() {
        assertFalse(TicketCodec.constantTimeEquals(byteArrayOf(1, 2), byteArrayOf(1)))
    }

    @Test
    fun `constant time equals returns true for equal arrays`() {
        assertTrue(TicketCodec.constantTimeEquals(byteArrayOf(1, 2, 3), byteArrayOf(1, 2, 3)))
    }

    @Test
    fun `constant time equals returns false for different content same length`() {
        assertFalse(TicketCodec.constantTimeEquals(byteArrayOf(1, 2, 3), byteArrayOf(1, 2, 4)))
    }
}

class Base32UrlTest {
    @Test
    fun `roundtrip bytes`() {
        val data = byteArrayOf(0, 1, 2, 3, 4, 5, 250.toByte(), 255.toByte())
        assertArrayEquals(data, Base32Url.decode(Base32Url.encode(data)))
    }

    @Test
    fun `empty roundtrip`() {
        assertEquals("", Base32Url.encode(ByteArray(0)))
        assertArrayEquals(ByteArray(0), Base32Url.decode(""))
    }

    @Test
    fun `known 10 byte vector`() {
        val bytes = byteArrayOf(0x30, 0x91.toByte(), 0xCA.toByte(), 0xC9.toByte(), 0x12, 0xDA.toByte(), 0xB6.toByte(), 0x58, 0xB6.toByte(), 0xA4.toByte())
        assertEquals("GCI4VSIS3K3FRNVE", Base32Url.encode(bytes))
        assertArrayEquals(bytes, Base32Url.decode("GCI4VSIS3K3FRNVE"))
    }

    @Test
    fun `decode is case insensitive`() {
        val bytes = byteArrayOf(0x30, 0x91.toByte(), 0xCA.toByte(), 0xC9.toByte(), 0x12, 0xDA.toByte(), 0xB6.toByte(), 0x58, 0xB6.toByte(), 0xA4.toByte())
        assertArrayEquals(bytes, Base32Url.decode("gci4vsis3k3frnve"))
    }

    @Test
    fun `decode rejects padding`() {
        assertThrows(IllegalArgumentException::class.java) { Base32Url.decode("GCI4VSIS3K3FRNVE=") }
    }

    @Test
    fun `decode rejects invalid char`() {
        assertThrows(IllegalArgumentException::class.java) { Base32Url.decode("GCI4!SIS") }
    }

    @Test
    fun `decode rejects invalid trailing bits`() {
        // "B" is 00001, single char = 5 bits, top 3 bits used, bottom 2 must be zero
        // "B" -> value 1, bitsLeft=5, output 00001000 = 0x08, trailing bits 01 != 0
        assertThrows(IllegalArgumentException::class.java) { Base32Url.decode("B") }
    }
}
