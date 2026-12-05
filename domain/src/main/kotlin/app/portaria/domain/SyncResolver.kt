package app.portaria.domain

import java.time.Duration
import java.time.Instant

data class SyncBatch(
    val records: List<ScanRecord>,
    val batchId: String,
)

data class SyncResult(
    val accepted: List<ScanRecord>,
    val conflicts: List<ScanRecord>,
    val clockSkew: Duration?,
)

object SyncResolver {
    /**
     * Resolves conflicts among entry records for the same ticket.
     * Winner: smallest (timestamp, gateId, id). Others become DUPLICATE_LATE.
     * Non-entry records are returned unchanged.
     * Idempotent: reapplying produces the same result.
     */
    fun resolve(records: List<ScanRecord>): List<ScanRecord> {
        val (entries, others) = records.partition { isCompetingEntry(it) }
        val byTicket = entries.groupBy { it.ticketId }
        val resolvedEntries = byTicket.values.flatMap { group -> resolveGroup(group) }
        return (others + resolvedEntries).sortedWith(recordOrder())
    }

    fun detectClockSkew(
        deviceNow: Instant,
        serverNow: Instant,
        threshold: Duration = Duration.ofMinutes(5),
    ): Duration? {
        val skew = Duration.between(serverNow, deviceNow)
        return if (skew.abs() > threshold) skew else null
    }

    private fun resolveGroup(group: List<ScanRecord>): List<ScanRecord> {
        if (group.size <= 1) return group
        val sorted = group.sortedWith(compareBy<ScanRecord> { it.timestamp }.thenBy { it.gateId }.thenBy { it.id })
        val winner = sorted.first()
        return sorted.map { record ->
            if (record.id == winner.id) {
                record.copy(syncStatus = SyncStatus.SENT)
            } else {
                val marker = "duplicate_late:winner=${winner.id};winner_gate=${winner.gateId};winner_ts=${winner.timestamp}"
                val baseNote = record.note
                    ?.split("|")
                    ?.filter { it.isNotBlank() && !it.startsWith("duplicate_late:winner=") }
                    ?.joinToString("|")
                    ?.takeIf { it.isNotBlank() }
                record.copy(
                    syncStatus = SyncStatus.CONFLICT_DUPLICATE_LATE,
                    note = mergeNote(baseNote, marker),
                )
            }
        }
    }

    private fun isCompetingEntry(record: ScanRecord): Boolean =
        (record.type == ScanRecordType.ENTRY || record.type == ScanRecordType.MANUAL_ENTRY) &&
            record.ticketId != null

    private fun mergeNote(existing: String?, extra: String): String =
        if (existing.isNullOrBlank()) extra else "$existing|$extra"

    private fun recordOrder(): Comparator<ScanRecord> =
        compareBy<ScanRecord> { it.timestamp }.thenBy { it.gateId }.thenBy { it.id }
}
