package app.portaria.domain

import java.time.Instant

class TicketValidator(
    private val codec: TicketCodec = TicketCodec(),
) {
    fun validate(
        raw: String,
        key: ByteArray,
        config: EventConfig,
        canceledTicketIds: Set<String>,
        now: Instant,
    ): ValidationResult {
        val payload = try {
            codec.decode(raw)
        } catch (e: TicketFormatException) {
            return ValidationResult.Invalid(ValidationReason.FORMATO_INVALIDO, payload = null)
        }

        // Event is checked before signature so a ticket from another event is
        // reported clearly (the payload carries eventId in plain text). Signature
        // is still verified for same-event tickets.
        if (payload.eventId != config.eventId) {
            return ValidationResult.Invalid(ValidationReason.EVENTO_ERRADO, payload = payload)
        }

        if (!codec.verifySignature(payload, key)) {
            return ValidationResult.Invalid(ValidationReason.ASSINATURA_INVALIDA, payload = payload)
        }

        if (payload.type !in config.allowedTypes) {
            return ValidationResult.Invalid(ValidationReason.TIPO_DESCONHECIDO, payload = payload)
        }

        if (payload.ticketId in canceledTicketIds) {
            return ValidationResult.Invalid(ValidationReason.CANCELADO, payload = payload)
        }

        if (now.isBefore(config.windowStart) || now.isAfter(config.windowEnd)) {
            return ValidationResult.Invalid(ValidationReason.FORA_DA_JANELA, payload = payload)
        }

        return ValidationResult.Valid(payload)
    }
}

sealed interface ValidationResult {
    val payload: TicketPayload?

    data class Valid(override val payload: TicketPayload) : ValidationResult
    data class Invalid(
        val reason: ValidationReason,
        override val payload: TicketPayload?,
    ) : ValidationResult
}
