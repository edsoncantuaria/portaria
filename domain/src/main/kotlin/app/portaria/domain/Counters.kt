package app.portaria.domain

data class EventCounters(
    val totalGuests: Int,
    val entered: Int,
    val byType: Map<TicketType, TypeCounter>,
    val byGate: Map<String, Int>,
    val duplicateLate: Int,
)

data class TypeCounter(
    val total: Int,
    val entered: Int,
)

object CounterCalculator {
    fun calculate(guests: List<Guest>, records: List<ScanRecord>): EventCounters {
        val activeEntries = guests.mapNotNull { guest ->
            EntryStateResolver.activeEntry(records, guest.ticketId)?.let { guest to it }
        }
        val enteredByType = activeEntries.groupBy { it.first.type }
        val byType = TicketType.entries.associateWith { type ->
            val total = guests.count { it.type == type }
            val entered = enteredByType[type]?.size ?: 0
            TypeCounter(total = total, entered = entered)
        }.filterValues { it.total > 0 || it.entered > 0 }

        val byGate = activeEntries.groupBy { it.second.gateId }.mapValues { it.value.size }.toSortedMap()

        val duplicateLate = records.count {
            (it.type == ScanRecordType.ENTRY || it.type == ScanRecordType.MANUAL_ENTRY) &&
                it.syncStatus == SyncStatus.CONFLICT_DUPLICATE_LATE
        }

        return EventCounters(
            totalGuests = guests.size,
            entered = activeEntries.size,
            byType = byType,
            byGate = byGate,
            duplicateLate = duplicateLate,
        )
    }
}
