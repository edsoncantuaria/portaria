package app.portaria.domain

import java.time.Instant

enum class TicketType {
    VIP,
    PISTA,
    STAFF,
    MEIA;

    companion object {
        fun fromRaw(raw: String): TicketType? = entries.firstOrNull { it.name == raw.uppercase() }
    }
}

enum class ValidationReason {
    OK,
    FORMATO_INVALIDO,
    ASSINATURA_INVALIDA,
    EVENTO_ERRADO,
    TIPO_DESCONHECIDO,
    CANCELADO,
    FORA_DA_JANELA,
    JA_USADO,
}

enum class ReadOutcome {
    VALID,
    ALREADY_USED,
    INVALID,
}

data class TicketPayload(
    val eventId: String,
    val ticketId: String,
    val type: TicketType,
    val signature: ByteArray,
) {
    val message: String get() = messageFor(eventId, ticketId, type)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TicketPayload) return false
        return eventId == other.eventId &&
            ticketId == other.ticketId &&
            type == other.type &&
            signature.contentEquals(other.signature)
    }

    override fun hashCode(): Int {
        var result = eventId.hashCode()
        result = 31 * result + ticketId.hashCode()
        result = 31 * result + type.hashCode()
        result = 31 * result + signature.contentHashCode()
        return result
    }

    companion object {
        fun messageFor(eventId: String, ticketId: String, type: TicketType): String =
            "PTR1.$eventId.$ticketId.${type.name}"
    }
}

data class ScanDecision(
    val outcome: ReadOutcome,
    val reason: ValidationReason,
    val ticketId: String? = null,
    val guestName: String? = null,
    val ticketType: TicketType? = null,
    val firstReadAt: Instant? = null,
    val firstReadGate: String? = null,
    val messageDetail: String? = null,
)

data class Guest(
    val ticketId: String,
    val name: String,
    val email: String,
    val type: TicketType,
    val canceled: Boolean = false,
)

enum class EntryState {
    ABSENT,
    ENTERED,
    DUPLICATE_LATE,
    CANCELED,
}

enum class AuditAction {
    SCAN_VALID,
    SCAN_DUPLICATE,
    SCAN_INVALID,
    SCAN_ATTEMPT,
    MANUAL_CHECKIN,
    UNDO_ENTRY,
    SYNC,
}

data class AuditRecord(
    val id: String,
    val action: AuditAction,
    val ticketId: String?,
    val operator: String,
    val gateId: String,
    val timestamp: Instant,
    val reason: String? = null,
    val details: String? = null,
)
