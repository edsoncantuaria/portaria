package app.portaria.domain

object CsvExport {
    fun guestsCsv(guests: List<Guest>, records: List<ScanRecord>): String {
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
        return buildCsv(header, rows)
    }

    fun auditCsv(records: List<ScanRecord>): String {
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
        return buildCsv(header, rows)
    }

    private fun buildCsv(header: List<String>, rows: List<List<String>>): String {
        val sb = StringBuilder()
        sb.appendLine(header.joinToString(",") { escape(it) })
        for (row in rows) {
            sb.appendLine(row.joinToString(",") { escape(it) })
        }
        return sb.toString()
    }

    private fun escape(value: String): String {
        val needsQuote = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        if (!needsQuote) return value
        return "\"" + value.replace("\"", "\"\"") + "\""
    }
}
