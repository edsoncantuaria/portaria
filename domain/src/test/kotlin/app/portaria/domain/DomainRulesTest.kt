package app.portaria.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class ManualActionsTest {
    private val clock = MutableClock(Instant.parse("2026-12-01T20:00:00Z"))
    private val ids = SequenceIdGenerator("m")
    private val actions = ManualActions(clock, ids)

    private fun entryRecord(ticketId: String) = ScanRecord(
        id = "e1",
        ticketId = ticketId,
        eventId = "EVT-DEMO-2026",
        gateId = "GATE-A",
        operator = "op1",
        timestamp = Instant.parse("2026-12-01T19:00:00Z"),
        type = ScanRecordType.ENTRY,
        outcome = ReadOutcome.VALID,
        reason = ValidationReason.OK,
    )

    @Test
    fun `manual check-in requires reason`() {
        val result = actions.manualCheckIn("TKT-1", "  ", "EVT-DEMO-2026", "GATE-A", "op1", emptyList())
        assertTrue(result is ManualActionResult.Rejected)
        assertEquals("reason_required", (result as ManualActionResult.Rejected).errorCode)
    }

    @Test
    fun `manual check-in creates audited entry`() {
        val result = actions.manualCheckIn("TKT-1", "nome na lista", "EVT-DEMO-2026", "GATE-A", "op1", emptyList())
        val accepted = result as ManualActionResult.Accepted
        assertEquals(ScanRecordType.MANUAL_ENTRY, accepted.record.type)
        assertEquals("nome na lista", accepted.record.note)
        assertEquals("op1", accepted.record.operator)
        assertEquals("GATE-A", accepted.record.gateId)
    }

    @Test
    fun `manual check-in rejects when already entered`() {
        val result = actions.manualCheckIn("TKT-1", "motivo", "EVT-DEMO-2026", "GATE-A", "op1", listOf(entryRecord("TKT-1")))
        assertEquals("already_entered", (result as ManualActionResult.Rejected).errorCode)
    }

    @Test
    fun `undo requires reason`() {
        val result = actions.undoEntry("TKT-1", "", "1234", "1234", "EVT-DEMO-2026", "GATE-A", "op1", listOf(entryRecord("TKT-1")))
        assertEquals("reason_required", (result as ManualActionResult.Rejected).errorCode)
    }

    @Test
    fun `undo requires supervisor pin`() {
        val result = actions.undoEntry("TKT-1", "erro", "0000", "1234", "EVT-DEMO-2026", "GATE-A", "op1", listOf(entryRecord("TKT-1")))
        assertEquals("supervisor_pin_invalid", (result as ManualActionResult.Rejected).errorCode)
    }

    @Test
    fun `undo fails when not entered`() {
        val result = actions.undoEntry("TKT-1", "erro", "1234", "1234", "EVT-DEMO-2026", "GATE-A", "op1", emptyList())
        assertEquals("not_entered", (result as ManualActionResult.Rejected).errorCode)
    }

    @Test
    fun `undo creates audited record and frees ticket`() {
        val existing = listOf(entryRecord("TKT-1"))
        val result = actions.undoEntry("TKT-1", "leitura errada", "1234", "1234", "EVT-DEMO-2026", "GATE-A", "op2", existing)
        val accepted = result as ManualActionResult.Accepted
        assertEquals(ScanRecordType.MANUAL_UNDO, accepted.record.type)
        assertTrue(accepted.record.note!!.contains("leitura errada"))
        assertFalse(EntryStateResolver.isEntered(existing + accepted.record, "TKT-1"))
    }
}

class EntryStateResolverTest {
    @Test
    fun `entry after undo makes ticket entered again`() {
        val entry1 = ScanRecord("e1", "TKT-1", "EVT-DEMO-2026", "GATE-A", "op1", Instant.parse("2026-12-01T19:00:00Z"), ScanRecordType.ENTRY, ReadOutcome.VALID, ValidationReason.OK)
        val undo = ScanRecord("e2", "TKT-1", "EVT-DEMO-2026", "GATE-A", "op2", Instant.parse("2026-12-01T19:05:00Z"), ScanRecordType.MANUAL_UNDO, ReadOutcome.INVALID, ValidationReason.OK)
        val entry2 = ScanRecord("e3", "TKT-1", "EVT-DEMO-2026", "GATE-A", "op1", Instant.parse("2026-12-01T19:10:00Z"), ScanRecordType.ENTRY, ReadOutcome.VALID, ValidationReason.OK)
        val active = EntryStateResolver.activeEntry(listOf(entry1, undo, entry2), "TKT-1")
        assertEquals("e3", active?.id)
    }
}

class GuestSearchTest {
    private val guests = listOf(
        Guest("TKT-1", "Ana Júlia Souza", "ana.souza@example.test", TicketType.VIP),
        Guest("TKT-2", "Bruno Costa", "bruno@example.test", TicketType.PISTA),
        Guest("TKT-3", "Caio Álvares", "caio@example.test", TicketType.MEIA),
    )

    @Test
    fun `search ignores accents and case`() {
        val result = GuestSearch.filter(guests, "julia")
        assertEquals(1, result.size)
        assertEquals("TKT-1", result.single().ticketId)
    }

    @Test
    fun `search matches email partially`() {
        val result = GuestSearch.filter(guests, "BRUNO@EXAMPLE")
        assertEquals(1, result.size)
        assertEquals("TKT-2", result.single().ticketId)
    }

    @Test
    fun `empty query returns all`() {
        assertEquals(3, GuestSearch.filter(guests, "").size)
    }
}

class CounterCalculatorTest {
    @Test
    fun `counts entries by type and gate`() {
        val guests = listOf(
            Guest("TKT-1", "Ana", "a@example.test", TicketType.VIP),
            Guest("TKT-2", "Bruno", "b@example.test", TicketType.PISTA),
            Guest("TKT-3", "Caio", "c@example.test", TicketType.PISTA),
        )
        val records = listOf(
            ScanRecord("r1", "TKT-1", "EVT-DEMO-2026", "GATE-A", "op1", Instant.parse("2026-12-01T20:00:00Z"), ScanRecordType.ENTRY, ReadOutcome.VALID, ValidationReason.OK),
            ScanRecord("r2", "TKT-2", "EVT-DEMO-2026", "GATE-B", "op2", Instant.parse("2026-12-01T20:01:00Z"), ScanRecordType.ENTRY, ReadOutcome.VALID, ValidationReason.OK),
        )
        val counters = CounterCalculator.calculate(guests, records)
        assertEquals(3, counters.totalGuests)
        assertEquals(2, counters.entered)
        assertEquals(1, counters.byType[TicketType.VIP]?.entered)
        assertEquals(1, counters.byType[TicketType.VIP]?.total)
        assertEquals(1, counters.byType[TicketType.PISTA]?.entered)
        assertEquals(2, counters.byType[TicketType.PISTA]?.total)
        assertEquals(1, counters.byGate["GATE-A"])
        assertEquals(1, counters.byGate["GATE-B"])
    }

    @Test
    fun `duplicate late is counted separately`() {
        val guests = listOf(Guest("TKT-1", "Ana", "a@example.test", TicketType.VIP))
        val records = listOf(
            ScanRecord("r1", "TKT-1", "EVT-DEMO-2026", "GATE-A", "op1", Instant.parse("2026-12-01T20:00:00Z"), ScanRecordType.ENTRY, ReadOutcome.VALID, ValidationReason.OK),
            ScanRecord("r2", "TKT-1", "EVT-DEMO-2026", "GATE-B", "op2", Instant.parse("2026-12-01T20:00:10Z"), ScanRecordType.ENTRY, ReadOutcome.VALID, ValidationReason.OK, syncStatus = SyncStatus.CONFLICT_DUPLICATE_LATE),
        )
        val counters = CounterCalculator.calculate(guests, records)
        assertEquals(1, counters.entered)
        assertEquals(1, counters.duplicateLate)
    }
}

class CsvExportTest {
    @Test
    fun `exports guests csv with header and escaping`() {
        val guests = listOf(Guest("TKT-1", "Ana, \"Júlia\"", "ana@example.test", TicketType.VIP))
        val csv = CsvExport.guestsCsv(guests, emptyList())
        assertTrue(csv.startsWith("ticket_id,name,email,type,state,entered_at,gate,operator"))
        assertTrue(csv.contains("\"Ana, \"\"Júlia\"\"\""))
        assertTrue(csv.contains("ABSENT"))
    }

    @Test
    fun `exports audit csv`() {
        val records = listOf(
            ScanRecord("r1", "TKT-1", "EVT-DEMO-2026", "GATE-A", "op1", Instant.parse("2026-12-01T20:00:00Z"), ScanRecordType.ENTRY, ReadOutcome.VALID, ValidationReason.OK)
        )
        val csv = CsvExport.auditCsv(records)
        assertTrue(csv.contains("id,timestamp,action,ticket_id,gate,operator,outcome,reason,sync_status,note"))
        assertTrue(csv.contains("r1"))
        assertTrue(csv.contains("ENTRY"))
    }
}
