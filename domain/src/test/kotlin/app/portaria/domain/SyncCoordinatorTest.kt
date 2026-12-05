package app.portaria.domain

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class SyncCoordinatorTest {

    private val now = Instant.parse("2026-12-01T20:00:00Z")
    private val clock = MutableClock(now)

    private fun record(id: String, ticketId: String, ts: String, gate: String = "GATE-A") = ScanRecord(
        id = id,
        ticketId = ticketId,
        eventId = "EVT-DEMO-2026",
        gateId = gate,
        operator = "op1",
        timestamp = Instant.parse(ts),
        type = ScanRecordType.ENTRY,
        outcome = ReadOutcome.VALID,
        reason = ValidationReason.OK,
    )

    @Test
    fun `repeated sync does not duplicate accepted records`() = runTest {
        val transport = FakeTransport()
        val coordinator = SyncCoordinator(transport, clock)
        val pending = listOf(record("r1", "TKT-0001", "2026-12-01T20:00:00Z"))

        val first = coordinator.sync(pending)
        val second = coordinator.sync(pending)

        assertEquals(1, first.uploaded.size)
        assertEquals(0, first.remaining.size)
        assertEquals(1, second.uploaded.size)
        assertEquals(0, second.remaining.size)
        // transport saw same id twice but server is idempotent
        assertEquals(2, transport.uploadedIds.count { it == "r1" })
        assertEquals(1, transport.uniqueAcceptedCount("r1"))
    }

    @Test
    fun `failed batch keeps remaining and applies backoff`() = runTest {
        val transport = FakeTransport(failOnBatch = 2)
        val coordinator = SyncCoordinator(transport, clock, batchSize = 2, baseBackoff = Duration.ofSeconds(5), maxBackoff = Duration.ofMinutes(5))
        val pending = listOf(
            record("r1", "TKT-0001", "2026-12-01T20:00:00Z"),
            record("r2", "TKT-0002", "2026-12-01T20:00:01Z"),
            record("r3", "TKT-0003", "2026-12-01T20:00:02Z"),
        )

        val outcome = coordinator.sync(pending)

        assertEquals(2, outcome.uploaded.size)
        assertEquals(1, outcome.remaining.size)
        assertEquals("r3", outcome.remaining.single().id)
        assertEquals(1, outcome.state.consecutiveFailures)
        assertTrue(outcome.state.lastError != null)
        assertEquals(Duration.ofSeconds(5), coordinator.backoffFor(1))
        assertEquals(Duration.ofSeconds(10), coordinator.backoffFor(2))
        assertEquals(Duration.ofSeconds(20), coordinator.backoffFor(3))
    }

    @Test
    fun `backoff is capped`() {
        val coordinator = SyncCoordinator(FakeTransport(), clock, baseBackoff = Duration.ofSeconds(5), maxBackoff = Duration.ofMinutes(1))
        assertEquals(Duration.ofMinutes(1), coordinator.backoffFor(10))
    }

    @Test
    fun `clock skew is reported`() = runTest {
        val serverNow = Instant.parse("2026-12-01T19:50:00Z")
        val transport = FakeTransport(serverNow = serverNow)
        val coordinator = SyncCoordinator(transport, clock)
        val pending = listOf(record("r1", "TKT-0001", "2026-12-01T20:00:00Z"))

        val outcome = coordinator.sync(pending)

        assertEquals(Duration.ofMinutes(10), outcome.state.clockSkew)
    }

    @Test
    fun `conflict response marks record as duplicate late`() = runTest {
        val transport = FakeTransport(conflictIds = setOf("r2"))
        val coordinator = SyncCoordinator(transport, clock)
        val pending = listOf(
            record("r1", "TKT-0001", "2026-12-01T20:00:00Z", "GATE-A"),
            record("r2", "TKT-0001", "2026-12-01T20:00:10Z", "GATE-B"),
        )

        val outcome = coordinator.sync(pending)

        val conflict = outcome.uploaded.first { it.id == "r2" }
        assertEquals(SyncStatus.CONFLICT_DUPLICATE_LATE, conflict.syncStatus)
    }
}

private class FakeTransport(
    private val failOnBatch: Int = -1,
    private val serverNow: Instant = Instant.parse("2026-12-01T20:00:00Z"),
    private val conflictIds: Set<String> = emptySet(),
) : SyncTransport {
    private var batchCount = 0
    val uploadedIds = mutableListOf<String>()
    private val acceptedIds = mutableSetOf<String>()

    override suspend fun upload(records: List<ScanRecord>, deviceNow: Instant): SyncUploadResponse {
        batchCount += 1
        if (batchCount == failOnBatch) {
            throw RuntimeException("network failure")
        }
        val conflicts = records.filter { it.id in conflictIds }.map {
            it.copy(syncStatus = SyncStatus.CONFLICT_DUPLICATE_LATE, note = "duplicate_late")
        }
        val accepted = records.map { it.id }.toSet()
        uploadedIds += records.map { it.id }
        acceptedIds += accepted
        return SyncUploadResponse(
            acceptedIds = accepted,
            serverNow = serverNow,
            conflicts = conflicts,
        )
    }

    fun uniqueAcceptedCount(id: String): Int = if (id in acceptedIds) 1 else 0
}
