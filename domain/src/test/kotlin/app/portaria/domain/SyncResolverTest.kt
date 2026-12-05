package app.portaria.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class SyncResolverTest {

    private fun entry(
        id: String,
        ticketId: String,
        gateId: String,
        ts: String,
        status: SyncStatus = SyncStatus.PENDING,
    ) = ScanRecord(
        id = id,
        ticketId = ticketId,
        eventId = "EVT-DEMO-2026",
        gateId = gateId,
        operator = "op-$gateId",
        timestamp = Instant.parse(ts),
        type = ScanRecordType.ENTRY,
        outcome = ReadOutcome.VALID,
        reason = ValidationReason.OK,
        syncStatus = status,
    )

    @Test
    fun `conflict between two gates keeps earlier timestamp as entry and marks other duplicate late`() {
        val gateA = entry("r1", "TKT-0001", "GATE-A", "2026-12-01T20:00:05Z")
        val gateB = entry("r2", "TKT-0001", "GATE-B", "2026-12-01T20:00:10Z")

        val resolved = SyncResolver.resolve(listOf(gateB, gateA))

        val winner = resolved.first { it.id == "r1" }
        val loser = resolved.first { it.id == "r2" }
        assertEquals(SyncStatus.SENT, winner.syncStatus)
        assertEquals(SyncStatus.CONFLICT_DUPLICATE_LATE, loser.syncStatus)
        assertTrue(loser.note!!.contains("duplicate_late"))
        assertTrue(loser.note!!.contains("winner=r1"))
    }

    @Test
    fun `conflict tie breaks by gate id`() {
        val gateB = entry("r2", "TKT-0001", "GATE-B", "2026-12-01T20:00:05Z")
        val gateA = entry("r1", "TKT-0001", "GATE-A", "2026-12-01T20:00:05Z")

        val resolved = SyncResolver.resolve(listOf(gateB, gateA))

        val winner = resolved.first { it.id == "r1" }
        val loser = resolved.first { it.id == "r2" }
        assertEquals(SyncStatus.SENT, winner.syncStatus)
        assertEquals(SyncStatus.CONFLICT_DUPLICATE_LATE, loser.syncStatus)
    }

    @Test
    fun `resolution is idempotent`() {
        val gateA = entry("r1", "TKT-0001", "GATE-A", "2026-12-01T20:00:05Z")
        val gateB = entry("r2", "TKT-0001", "GATE-B", "2026-12-01T20:00:10Z")

        val once = SyncResolver.resolve(listOf(gateA, gateB))
        val twice = SyncResolver.resolve(once)

        assertEquals(once, twice)
    }

    @Test
    fun `non conflicting records are preserved`() {
        val a = entry("r1", "TKT-0001", "GATE-A", "2026-12-01T20:00:05Z")
        val b = entry("r2", "TKT-0002", "GATE-B", "2026-12-01T20:00:06Z")

        val resolved = SyncResolver.resolve(listOf(a, b))

        assertEquals(2, resolved.size)
        assertTrue(resolved.none { it.syncStatus == SyncStatus.CONFLICT_DUPLICATE_LATE })
    }

    @Test
    fun `attempt records are not turned into conflicts`() {
        val entry = entry("r1", "TKT-0001", "GATE-A", "2026-12-01T20:00:05Z")
        val attempt = entry.copy(id = "r2", type = ScanRecordType.DUPLICATE_ATTEMPT, outcome = ReadOutcome.ALREADY_USED)

        val resolved = SyncResolver.resolve(listOf(entry, attempt))

        assertEquals(2, resolved.size)
        assertEquals(SyncStatus.PENDING, resolved.first { it.id == "r2" }.syncStatus)
    }

    @Test
    fun `clock skew detected when over threshold`() {
        val device = Instant.parse("2026-12-01T20:10:00Z")
        val server = Instant.parse("2026-12-01T20:00:00Z")
        val skew = SyncResolver.detectClockSkew(device, server)
        assertEquals(Duration.ofMinutes(10), skew)
    }

    @Test
    fun `clock skew ignored when within threshold`() {
        val device = Instant.parse("2026-12-01T20:01:00Z")
        val server = Instant.parse("2026-12-01T20:00:00Z")
        val skew = SyncResolver.detectClockSkew(device, server)
        assertNull(skew)
    }
}
