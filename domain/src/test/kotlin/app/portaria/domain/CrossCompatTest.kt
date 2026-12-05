package app.portaria.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CrossCompatTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val codec = TicketCodec()

    @Serializable
    data class Vector(
        val eventId: String,
        val ticketId: String,
        val type: String,
        val message: String,
        val signatureBase32: String,
        val token: String,
    )

    @Test
    fun `fixed vector from tools is decoded and signature bytes match`() {
        val vectorFile = listOf(
            File("../tools/vector.json"),
            File("tools/vector.json"),
            File("../../tools/vector.json"),
        ).firstOrNull { it.exists() } ?: error("tools/vector.json not found")

        val vector = json.decodeFromString(Vector.serializer(), vectorFile.readText())
        val payload = codec.decode(vector.token)

        assertEquals(vector.eventId, payload.eventId)
        assertEquals(vector.ticketId, payload.ticketId)
        assertEquals(vector.type, payload.type.name)
        assertEquals(vector.message, payload.message)
        assertEquals(vector.signatureBase32, Base32Url.encode(payload.signature))
        assertEquals(vector.token, codec.encode(payload))
    }

    @Test
    fun `domain generated token matches kotlin verification and is deterministic`() {
        val key = "demo-key-portaria-2026".toByteArray(Charsets.UTF_8)
        val payload = codec.createSigned("EVT-DEMO-2026", "TKT-0001", TicketType.VIP, key)
        val token = codec.encode(payload)
        assertEquals("PTR1.EVT-DEMO-2026.TKT-0001.VIP.GCI4VSIS3K3FRNVE", token)
        assertTrue(codec.verifySignature(codec.decode(token), key))
    }
}
