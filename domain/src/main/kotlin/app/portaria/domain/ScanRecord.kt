package app.portaria.domain

import java.time.Instant

enum class ScanRecordType {
    ENTRY,
    DUPLICATE_ATTEMPT,
    INVALID_ATTEMPT,
    MANUAL_ENTRY,
    MANUAL_UNDO,
}

enum class SyncStatus {
    PENDING,
    SENT,
    CONFLICT_DUPLICATE_LATE,
}

/**
 * Immutable record of a scan/action. This is the unit of audit and sync.
 */
data class ScanRecord(
    val id: String,
    val ticketId: String?,
    val eventId: String,
    val gateId: String,
    val operator: String,
    val timestamp: Instant,
    val type: ScanRecordType,
    val outcome: ReadOutcome,
    val reason: ValidationReason,
    val note: String? = null,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
)
