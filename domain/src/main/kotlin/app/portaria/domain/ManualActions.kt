package app.portaria.domain

class ManualActions(
    private val clock: Clock,
    private val idGenerator: IdGenerator,
) {
    fun manualCheckIn(
        ticketId: String,
        reason: String,
        eventId: String,
        gateId: String,
        operator: String,
        existingRecords: List<ScanRecord>,
    ): ManualActionResult {
        val cleanReason = reason.trim()
        if (cleanReason.isEmpty()) {
            return ManualActionResult.Rejected("reason_required")
        }
        if (EntryStateResolver.isEntered(existingRecords, ticketId)) {
            return ManualActionResult.Rejected("already_entered")
        }
        val now = clock.now()
        val record = ScanRecord(
            id = idGenerator.nextId(),
            ticketId = ticketId,
            eventId = eventId,
            gateId = gateId,
            operator = operator,
            timestamp = now,
            type = ScanRecordType.MANUAL_ENTRY,
            outcome = ReadOutcome.VALID,
            reason = ValidationReason.OK,
            note = cleanReason,
        )
        return ManualActionResult.Accepted(record)
    }

    fun undoEntry(
        ticketId: String,
        reason: String,
        supervisorPin: String,
        expectedSupervisorPin: String,
        eventId: String,
        gateId: String,
        operator: String,
        existingRecords: List<ScanRecord>,
    ): ManualActionResult {
        val cleanReason = reason.trim()
        if (cleanReason.isEmpty()) {
            return ManualActionResult.Rejected("reason_required")
        }
        if (supervisorPin.isBlank() || supervisorPin != expectedSupervisorPin) {
            return ManualActionResult.Rejected("supervisor_pin_invalid")
        }
        val active = EntryStateResolver.activeEntry(existingRecords, ticketId)
            ?: return ManualActionResult.Rejected("not_entered")
        val now = clock.now()
        val record = ScanRecord(
            id = idGenerator.nextId(),
            ticketId = ticketId,
            eventId = eventId,
            gateId = gateId,
            operator = operator,
            timestamp = now,
            type = ScanRecordType.MANUAL_UNDO,
            outcome = ReadOutcome.INVALID,
            reason = ValidationReason.OK,
            note = "undo:${active.id}:$cleanReason",
        )
        return ManualActionResult.Accepted(record)
    }
}

sealed interface ManualActionResult {
    data class Accepted(val record: ScanRecord) : ManualActionResult
    data class Rejected(val errorCode: String) : ManualActionResult
}
