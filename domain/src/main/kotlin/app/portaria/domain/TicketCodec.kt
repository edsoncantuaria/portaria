package app.portaria.domain

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

class TicketCodec {

    fun encode(payload: TicketPayload): String {
        requireValidField("eventId", payload.eventId)
        requireValidField("ticketId", payload.ticketId)
        return payload.message + "." + Base32Url.encode(payload.signature)
    }

    fun decode(raw: String): TicketPayload {
        val parts = raw.split(".")
        if (parts.size != 5) {
            throw TicketFormatException("Expected 5 dot-separated parts")
        }
        val (prefix, eventId, ticketId, typeRaw, sigRaw) = parts
        if (prefix != PREFIX) {
            throw TicketFormatException("Invalid prefix")
        }
        requireValidField("eventId", eventId)
        requireValidField("ticketId", ticketId)
        val type = TicketType.fromRaw(typeRaw) ?: throw TicketFormatException("Unknown ticket type")
        val signature = try {
            Base32Url.decode(sigRaw)
        } catch (e: IllegalArgumentException) {
            throw TicketFormatException("Invalid signature encoding", e)
        }
        if (signature.size != SIGNATURE_BYTES) {
            throw TicketFormatException("Invalid signature length")
        }
        return TicketPayload(eventId = eventId, ticketId = ticketId, type = type, signature = signature)
    }

    fun sign(eventId: String, ticketId: String, type: TicketType, key: ByteArray): ByteArray {
        require(key.isNotEmpty()) { "Event key must not be empty" }
        requireValidField("eventId", eventId)
        requireValidField("ticketId", ticketId)
        val message = TicketPayload.messageFor(eventId, ticketId, type)
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        val full = mac.doFinal(message.toByteArray(Charsets.UTF_8))
        return full.copyOfRange(0, SIGNATURE_BYTES)
    }

    fun createSigned(eventId: String, ticketId: String, type: TicketType, key: ByteArray): TicketPayload {
        val signature = sign(eventId, ticketId, type, key)
        return TicketPayload(eventId, ticketId, type, signature)
    }

    fun verifySignature(payload: TicketPayload, key: ByteArray): Boolean {
        val expected = sign(payload.eventId, payload.ticketId, payload.type, key)
        return constantTimeEquals(expected, payload.signature)
    }

    private fun requireValidField(name: String, value: String) {
        if (value.isEmpty()) throw TicketFormatException("Field $name is empty")
        if (value.contains('.')) throw TicketFormatException("Field $name contains '.'")
        if (value.any { it.isWhitespace() }) throw TicketFormatException("Field $name contains whitespace")
    }

    companion object {
        const val PREFIX = "PTR1"
        const val SIGNATURE_BYTES = 10 // 80 bits

        fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean {
            if (a.size != b.size) return false
            var diff = 0
            for (i in a.indices) {
                diff = diff or (a[i].toInt() xor b[i].toInt())
            }
            return diff == 0
        }
    }
}

class TicketFormatException(message: String, cause: Throwable? = null) : IllegalArgumentException(message, cause)
