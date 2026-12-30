package app.portaria.domain

import java.time.Instant

/** Who exported the file, written at the top of every CSV. */
data class CsvIssuer(
    val eventId: String,
    val eventName: String,
    val gateId: String,
    val issuedAt: Instant,
)

object CsvExport {
    fun guestsCsv(issuer: CsvIssuer, guests: List<Guest>, records: List<ScanRecord>): String {
        val header = listOf("ticket_id", "name", "email", "type", "state", "entered_at", "gate", "operator")
        val rows = guests.sortedBy { it.name.lowercase() }.map { guest ->
            val entry = EntryStateResolver.activeEntry(records, guest.ticketId)
            val state = when {
                guest.canceled -> EntryState.CANCELED.name
                entry?.syncStatus == SyncStatus.CONFLICT_DUPLICATE_LATE -> EntryState.DUPLICATE_LATE.name
                entry != null -> EntryState.ENTERED.name
                else -> EntryState.ABSENT.name
            }
            listOf(
                guest.ticketId,
                guest.name,
                guest.email,
                guest.type.name,
                state,
                entry?.timestamp?.toString() ?: "",
                entry?.gateId ?: "",
                entry?.operator ?: "",
            )
        }
        return buildCsv(issuer, header, rows)
    }

    fun auditCsv(issuer: CsvIssuer, records: List<ScanRecord>): String {
        val header = listOf("id", "timestamp", "action", "ticket_id", "gate", "operator", "outcome", "reason", "sync_status", "note")
        val rows = records.sortedWith(compareBy<ScanRecord> { it.timestamp }.thenBy { it.id }).map { r ->
            listOf(
                r.id,
                r.timestamp.toString(),
                r.type.name,
                r.ticketId ?: "",
                r.gateId,
                r.operator,
                r.outcome.name,
                r.reason.name,
                r.syncStatus.name,
                r.note ?: "",
            )
        }
        return buildCsv(issuer, header, rows)
    }

    private fun buildCsv(issuer: CsvIssuer, header: List<String>, rows: List<List<String>>): String {
        val preamble = lines(
            listOf(
                listOf("# issuer", "Barix"),
                listOf("# event", issuer.eventName, issuer.eventId),
                listOf("# gate", issuer.gateId),
                listOf("# issued_at", issuer.issuedAt.toString()),
            )
        )
        val table = lines(listOf(header) + rows)
        return preamble + AuditHash.LINE_PREFIX + AuditHash.code(preamble + table) + "\n" + table
    }

    private fun lines(rows: List<List<String>>): String =
        rows.joinToString("") { row -> row.joinToString(",") { escape(it) } + "\n" }

    /** Spreadsheets run a cell starting with these as a formula. */
    private val formulaTriggers = charArrayOf('=', '+', '-', '@', '\t', '\r')

    private fun neutralize(value: String): String {
        val first = value.trimStart(' ').firstOrNull()
        return if (first != null && first in formulaTriggers) "'$value" else value
    }

    private fun escape(raw: String): String {
        val value = neutralize(raw)
        val needsQuote = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        if (!needsQuote) return value
        return "\"" + value.replace("\"", "\"\"") + "\""
    }
}
