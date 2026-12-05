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
