package app.portaria.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class TicketValidatorTest {
    private val codec = TicketCodec()
    private val validator = TicketValidator(codec)
    private val key = "demo-key-portaria-2026".toByteArray(Charsets.UTF_8)
    private val config = EventConfig(
        eventId = "EVT-DEMO-2026",
        name = "Demo",
        windowStart = Instant.parse("2026-12-01T18:00:00Z"),
        windowEnd = Instant.parse("2026-12-02T05:00:00Z"),
    )
    private val now = Instant.parse("2026-12-01T20:00:00Z")

    private fun validToken(
        eventId: String = config.eventId,
        ticketId: String = "TKT-0001",
        type: TicketType = TicketType.VIP,
        k: ByteArray = key,
    ): String = codec.encode(codec.createSigned(eventId, ticketId, type, k))

    @Test
    fun `valid ticket passes`() {
        val result = validator.validate(validToken(), key, config, emptySet(), now)
        assertTrue(result is ValidationResult.Valid)
        assertEquals("TKT-0001", result.payload?.ticketId)
    }

    @Test
    fun `invalid format is rejected`() {
        val result = validator.validate("garbage", key, config, emptySet(), now)
        val invalid = result as ValidationResult.Invalid
        assertEquals(ValidationReason.FORMATO_INVALIDO, invalid.reason)
        assertNull(invalid.payload)
    }

    @Test
    fun `wrong event is rejected`() {
        val token = validToken(eventId = "OTHER-EVENT")
        val result = validator.validate(token, key, config, emptySet(), now)
        val invalid = result as ValidationResult.Invalid
        assertEquals(ValidationReason.EVENTO_ERRADO, invalid.reason)
        assertEquals("OTHER-EVENT", invalid.payload?.eventId)
    }

    @Test
    fun `invalid signature is rejected`() {
        val payload = codec.decode(validToken())
        val bad = payload.signature.copyOf().also { it[0] = (it[0].toInt() xor 0x01).toByte() }
        val token = codec.encode(payload.copy(signature = bad))
        val result = validator.validate(token, key, config, emptySet(), now)
        val invalid = result as ValidationResult.Invalid
        assertEquals(ValidationReason.ASSINATURA_INVALIDA, invalid.reason)
    }

    @Test
    fun `wrong key is rejected as invalid signature`() {
        val token = validToken(k = "wrong-key".toByteArray(Charsets.UTF_8))
        val result = validator.validate(token, key, config, emptySet(), now)
        val invalid = result as ValidationResult.Invalid
        assertEquals(ValidationReason.ASSINATURA_INVALIDA, invalid.reason)
    }

    @Test
    fun `canceled ticket is rejected`() {
        val result = validator.validate(validToken(), key, config, setOf("TKT-0001"), now)
        val invalid = result as ValidationResult.Invalid
        assertEquals(ValidationReason.CANCELADO, invalid.reason)
    }

    @Test
    fun `before window is rejected`() {
        val before = Instant.parse("2026-12-01T17:59:59Z")
        val result = validator.validate(validToken(), key, config, emptySet(), before)
        val invalid = result as ValidationResult.Invalid
        assertEquals(ValidationReason.FORA_DA_JANELA, invalid.reason)
    }

    @Test
    fun `after window is rejected`() {
        val after = Instant.parse("2026-12-02T05:00:01Z")
        val result = validator.validate(validToken(), key, config, emptySet(), after)
        val invalid = result as ValidationResult.Invalid
        assertEquals(ValidationReason.FORA_DA_JANELA, invalid.reason)
    }

    @Test
    fun `window start is accepted`() {
        val result = validator.validate(validToken(), key, config, emptySet(), config.windowStart)
        assertTrue(result is ValidationResult.Valid)
    }

    @Test
    fun `window end is accepted`() {
        val result = validator.validate(validToken(), key, config, emptySet(), config.windowEnd)
        assertTrue(result is ValidationResult.Valid)
    }

    @Test
    fun `unknown type for event is rejected`() {
        val restricted = config.copy(allowedTypes = setOf(TicketType.PISTA))
        val token = validToken(type = TicketType.VIP)
        val result = validator.validate(token, key, restricted, emptySet(), now)
        val invalid = result as ValidationResult.Invalid
        assertEquals(ValidationReason.TIPO_DESCONHECIDO, invalid.reason)
    }

    @Test
    fun `tampered ticket id is rejected as signature invalid`() {
        val payload = codec.decode(validToken())
        val tampered = codec.encode(payload.copy(ticketId = "TKT-9999"))
        val result = validator.validate(tampered, key, config, emptySet(), now)
        val invalid = result as ValidationResult.Invalid
        assertEquals(ValidationReason.ASSINATURA_INVALIDA, invalid.reason)
    }
}
