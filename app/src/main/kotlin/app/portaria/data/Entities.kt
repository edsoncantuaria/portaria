package app.portaria.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "guests")
data class GuestEntity(
    @PrimaryKey val ticketId: String,
    val eventId: String,
    val name: String,
    val email: String,
    val type: String,
    val canceled: Boolean,
)

@Entity(
    tableName = "scan_records",
    indices = [
        Index(value = ["ticketId"]),
        Index(value = ["syncStatus"]),
        Index(value = ["timestampEpochMs"]),
    ],
)
data class ScanRecordEntity(
    @PrimaryKey val id: String,
    val ticketId: String?,
    val eventId: String,
    val gateId: String,
    val operator: String,
    val timestampEpochMs: Long,
    val type: String,
    val outcome: String,
    val reason: String,
    val note: String?,
    val syncStatus: String,
)

/**
 * Evento conhecido pelo aparelho: o demo baixado no login ou um evento
 * criado localmente (Novo evento). A chave HMAC do evento fica só no
 * banco privado do app, como a chave baixada no login de um evento real.
 */
@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey val eventId: String,
    val name: String,
    val venue: String,
    val startsAtEpochMs: Long,
    val windowStartEpochMs: Long,
    val windowEndEpochMs: Long,
    val keyHex: String,
    val closed: Boolean,
    val quotaVip: Int,
    val quotaPista: Int,
    val quotaStaff: Int,
    val quotaMeia: Int,
    val createdAtEpochMs: Long,
)
