package app.portaria.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class ScanServiceTest {
    private val codec = TicketCodec()
    private val key = "demo-key-portaria-2026".toByteArray(Charsets.UTF_8)
    private val config = EventConfig(
        eventId = "EVT-DEMO-2026",
        name = "Demo",
        windowStart = Instant.parse("2026-12-01T18:00:00Z"),
        windowEnd = Instant.parse("2026-12-02T05:00:00Z"),
    )

    private fun token(ticketId: String = "TKT-0001", type: TicketType = TicketType.VIP): String =
        codec.encode(codec.createSigned(config.eventId, ticketId, type, key))

    @Test
    fun `first valid scan records entry`() {
        val clock = MutableClock(Instant.parse("2026-12-01T20:00:00Z"))
        val ids = SequenceIdGenerator("r")
        val service = ScanService(clock = clock, idGenerator = ids)

        val result = service.scan(token(), key, config, emptySet(), emptyList(), "GATE-A", "op1")

        assertNotNull(result)
        result!!
        assertEquals(ReadOutcome.VALID, result.decision.outcome)
        assertEquals(ValidationReason.OK, result.decision.reason)
        assertEquals("TKT-0001", result.decision.ticketId)
        assertEquals(TicketType.VIP, result.decision.ticketType)
        assertEquals(ScanRecordType.ENTRY, result.record.type)
        assertEquals("GATE-A", result.record.gateId)
        assertEquals("op1", result.record.operator)
        assertEquals(clock.now(), result.record.timestamp)
        assertEquals(clock.now(), result.decision.firstReadAt)
        assertEquals("GATE-A", result.decision.firstReadGate)
    }

    @Test
    fun `second scan of same ticket is already used and records attempt only`() {
        val clock = MutableClock(Instant.parse("2026-12-01T20:00:00Z"))
        val ids = SequenceIdGenerator("r")
        val service = ScanService(clock = clock, idGenerator = ids)
        val qr = token()

        val first = service.scan(qr, key, config, emptySet(), emptyList(), "GATE-A", "op1")!!
        clock.advanceSeconds(10)
        val second = service.scan(qr, key, config, emptySet(), listOf(first.record), "GATE-B", "op2")

        assertNotNull(second)
        second!!
        assertEquals(ReadOutcome.ALREADY_USED, second.decision.outcome)
        assertEquals(ValidationReason.JA_USADO, second.decision.reason)
        assertEquals(ScanRecordType.DUPLICATE_ATTEMPT, second.record.type)
        assertEquals("GATE-B", second.record.gateId)
        assertEquals("op2", second.record.operator)
        // shows first read info
        assertEquals(first.record.timestamp, second.decision.firstReadAt)
        assertEquals("GATE-A", second.decision.firstReadGate)
        // no new entry record
        assertTrue(second.record.type != ScanRecordType.ENTRY)
    }

    @Test
    fun `invalid scan records attempt`() {
        val clock = MutableClock(Instant.parse("2026-12-01T20:00:00Z"))
        val ids = SequenceIdGenerator("r")
        val service = ScanService(clock = clock, idGenerator = ids)

        val result = service.scan("garbage", key, config, emptySet(), emptyList(), "GATE-A", "op1")

        assertNotNull(result)
        result!!
        assertEquals(ReadOutcome.INVALID, result.decision.outcome)
        assertEquals(ValidationReason.FORMATO_INVALIDO, result.decision.reason)
        assertEquals(ScanRecordType.INVALID_ATTEMPT, result.record.type)
        assertNull(result.record.ticketId)
    }

    @Test
    fun `same qr within 3 seconds is debounced with no attempt`() {
        val clock = MutableClock(Instant.parse("2026-12-01T20:00:00Z"))
        val ids = SequenceIdGenerator("r")
        val service = ScanService(clock = clock, idGenerator = ids)
        val qr = token()

        val first = service.scan(qr, key, config, emptySet(), emptyList(), "GATE-A", "op1")
        clock.advanceSeconds(2)
        val second = service.scan(qr, key, config, emptySet(), listOf(first!!.record), "GATE-A", "op1")

        assertNull(second)
    }

    @Test
    fun `same qr after 3 seconds is not debounced`() {
        val clock = MutableClock(Instant.parse("2026-12-01T20:00:00Z"))
        val ids = SequenceIdGenerator("r")
        val service = ScanService(clock = clock, idGenerator = ids)
        val qr = token()

        val first = service.scan(qr, key, config, emptySet(), emptyList(), "GATE-A", "op1")!!
        clock.advanceSeconds(3)
        val second = service.scan(qr, key, config, emptySet(), listOf(first.record), "GATE-A", "op1")

        assertNotNull(second)
        assertEquals(ReadOutcome.ALREADY_USED, second!!.decision.outcome)
    }

    @Test
    fun `different qr within 3 seconds is not debounced`() {
        val clock = MutableClock(Instant.parse("2026-12-01T20:00:00Z"))
        val ids = SequenceIdGenerator("r")
        val service = ScanService(clock = clock, idGenerator = ids)

        val first = service.scan(token("TKT-0001"), key, config, emptySet(), emptyList(), "GATE-A", "op1")
        clock.advanceSeconds(1)
        val second = service.scan(token("TKT-0002"), key, config, emptySet(), listOf(first!!.record), "GATE-A", "op1")

        assertNotNull(second)
        assertEquals(ReadOutcome.VALID, second!!.decision.outcome)
    }

    @Test
    fun `canceled ticket scan is invalid`() {
        val clock = MutableClock(Instant.parse("2026-12-01T20:00:00Z"))
        val service = ScanService(clock = clock, idGenerator = SequenceIdGenerator("r"))
        val result = service.scan(token("TKT-0001"), key, config, setOf("TKT-0001"), emptyList(), "GATE-A", "op1")
        assertEquals(ReadOutcome.INVALID, result!!.decision.outcome)
        assertEquals(ValidationReason.CANCELADO, result.decision.reason)
    }
}

class MutableClock(private var current: Instant) : Clock {
    override fun now(): Instant = current
    fun advanceSeconds(seconds: Long) {
        current = current.plusSeconds(seconds)
    }
    fun set(value: Instant) {
        current = value
    }
}

class SequenceIdGenerator(private val prefix: String) : IdGenerator {
    private var n = 0
    override fun nextId(): String {
        n += 1
        return "$prefix-$n"
    }
}
