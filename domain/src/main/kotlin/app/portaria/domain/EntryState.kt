package app.portaria.domain

object EntryStateResolver {
    /**
     * Returns the active entry record for a ticket, or null if not currently entered.
     * An entry is active when there is an ENTRY/MANUAL_ENTRY that is not marked
     * DUPLICATE_LATE and no MANUAL_UNDO at or after that entry's timestamp.
     */
    fun activeEntry(records: List<ScanRecord>, ticketId: String): ScanRecord? {
        val relevant = records.filter { it.ticketId == ticketId }
        val entries = relevant.filter { isEntry(it) && it.syncStatus != SyncStatus.CONFLICT_DUPLICATE_LATE }
        val lastEntry = entries.maxWithOrNull(compareBy<ScanRecord> { it.timestamp }.thenBy { it.id }) ?: return null
        val lastUndo = relevant.filter { it.type == ScanRecordType.MANUAL_UNDO }
            .maxWithOrNull(compareBy<ScanRecord> { it.timestamp }.thenBy { it.id })
        if (lastUndo != null && compareBy<ScanRecord> { it.timestamp }.thenBy { it.id }.compare(lastUndo, lastEntry) >= 0) {
            return null
        }
        return lastEntry
    }

    fun isEntered(records: List<ScanRecord>, ticketId: String): Boolean = activeEntry(records, ticketId) != null

    private fun isEntry(record: ScanRecord): Boolean =
        record.type == ScanRecordType.ENTRY || record.type == ScanRecordType.MANUAL_ENTRY
}
