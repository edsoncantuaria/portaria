package app.portaria.domain

import java.time.Duration
import java.time.Instant

class ScanService(
    private val validator: TicketValidator = TicketValidator(),
    private val clock: Clock,
    private val idGenerator: IdGenerator,
    private val debounceWindow: Duration = Duration.ofSeconds(3),
) {
    private val lastScanByRaw = mutableMapOf<String, Instant>()

    /**
     * Returns null when the scan is ignored by debounce (same QR within window).
     */
    fun scan(
        rawQr: String,
        key: ByteArray,
        config: EventConfig,
        canceledTicketIds: Set<String>,
        existingEntries: List<ScanRecord>,
        gateId: String,
        operator: String,
    ): ScanResult? {
        val now = clock.now()
        val last = lastScanByRaw[rawQr]
        if (last != null && Duration.between(last, now) < debounceWindow) {
            return null
        }
        lastScanByRaw[rawQr] = now

        val validation = validator.validate(rawQr, key, config, canceledTicketIds, now)
        return when (validation) {
            is ValidationResult.Invalid -> {
                val record = ScanRecord(
                    id = idGenerator.nextId(),
                    ticketId = validation.payload?.ticketId,
                    eventId = config.eventId,
                    gateId = gateId,
                    operator = operator,
                    timestamp = now,
                    type = ScanRecordType.INVALID_ATTEMPT,
                    outcome = ReadOutcome.INVALID,
                    reason = validation.reason,
                )
                ScanResult(
                    decision = ScanDecision(
                        outcome = ReadOutcome.INVALID,
                        reason = validation.reason,
                        ticketId = validation.payload?.ticketId,
                        ticketType = validation.payload?.type,
                    ),
                    record = record,
                )
            }

            is ValidationResult.Valid -> {
                val ticketId = validation.payload.ticketId
                val previousEntry = EntryStateResolver.activeEntry(existingEntries, ticketId)
                if (previousEntry != null) {
                    val attempt = ScanRecord(
                        id = idGenerator.nextId(),
                        ticketId = ticketId,
                        eventId = config.eventId,
                        gateId = gateId,
                        operator = operator,
                        timestamp = now,
                        type = ScanRecordType.DUPLICATE_ATTEMPT,
                        outcome = ReadOutcome.ALREADY_USED,
                        reason = ValidationReason.JA_USADO,
                        note = "first=${previousEntry.timestamp};gate=${previousEntry.gateId}",
                    )
                    ScanResult(
                        decision = ScanDecision(
                            outcome = ReadOutcome.ALREADY_USED,
                            reason = ValidationReason.JA_USADO,
                            ticketId = ticketId,
                            ticketType = validation.payload.type,
                            firstReadAt = previousEntry.timestamp,
                            firstReadGate = previousEntry.gateId,
                        ),
                        record = attempt,
                    )
                } else {
                    val entry = ScanRecord(
                        id = idGenerator.nextId(),
                        ticketId = ticketId,
                        eventId = config.eventId,
                        gateId = gateId,
                        operator = operator,
                        timestamp = now,
                        type = ScanRecordType.ENTRY,
                        outcome = ReadOutcome.VALID,
                        reason = ValidationReason.OK,
                    )
                    ScanResult(
                        decision = ScanDecision(
                            outcome = ReadOutcome.VALID,
                            reason = ValidationReason.OK,
                            ticketId = ticketId,
                            ticketType = validation.payload.type,
                            firstReadAt = now,
                            firstReadGate = gateId,
                        ),
                        record = entry,
                    )
                }
            }
        }
    }

    fun resetDebounce() {
        lastScanByRaw.clear()
    }
}

data class ScanResult(
    val decision: ScanDecision,
    val record: ScanRecord,
)

fun interface Clock {
    fun now(): Instant
}

fun interface IdGenerator {
    fun nextId(): String
}
