package app.portaria.data

import app.portaria.domain.AuditAction
import app.portaria.domain.Guest
import app.portaria.domain.ScanRecord
import app.portaria.domain.ScanRecordType
import app.portaria.domain.SyncStatus
import app.portaria.domain.TicketType
import app.portaria.domain.ValidationReason
import app.portaria.domain.ReadOutcome
import java.time.Instant

fun GuestEntity.toDomain(): Guest = Guest(
    ticketId = ticketId,
    name = name,
    email = email,
    type = TicketType.valueOf(type),
    canceled = canceled,
)

fun Guest.toEntity(eventId: String): GuestEntity = GuestEntity(
    ticketId = ticketId,
    eventId = eventId,
    name = name,
    email = email,
    type = type.name,
    canceled = canceled,
)

fun ScanRecordEntity.toDomain(): ScanRecord = ScanRecord(
    id = id,
    ticketId = ticketId,
    eventId = eventId,
    gateId = gateId,
    operator = operator,
    timestamp = Instant.ofEpochMilli(timestampEpochMs),
    type = ScanRecordType.valueOf(type),
    outcome = ReadOutcome.valueOf(outcome),
    reason = ValidationReason.valueOf(reason),
    note = note,
    syncStatus = SyncStatus.valueOf(syncStatus),
)

fun ScanRecord.toEntity(): ScanRecordEntity = ScanRecordEntity(
    id = id,
    ticketId = ticketId,
    eventId = eventId,
    gateId = gateId,
    operator = operator,
    timestampEpochMs = timestamp.toEpochMilli(),
    type = type.name,
    outcome = outcome.name,
    reason = reason.name,
    note = note,
    syncStatus = syncStatus.name,
)
