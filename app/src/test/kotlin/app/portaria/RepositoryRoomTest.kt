package app.portaria

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.portaria.data.DemoLoginResult
import app.portaria.data.PortariaDatabase
import app.portaria.data.PortariaRepository
import app.portaria.data.SettingsStore
import app.portaria.data.SimulatedRemote
import app.portaria.domain.ManualActionResult
import app.portaria.domain.ReadOutcome
import app.portaria.domain.SyncStatus
import app.portaria.domain.ValidationReason
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RepositoryRoomTest {

    private lateinit var db: PortariaDatabase
    private lateinit var repo: PortariaRepository
    private lateinit var remote: SimulatedRemote

    private var currentNow = java.time.Instant.now()

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PortariaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        remote = SimulatedRemote(latencyMs = 0, failureRate = 0f)
        repo = PortariaRepository(
            db = db,
            remote = remote,
            settings = SettingsStore(context),
            clock = app.portaria.domain.Clock { currentNow },
        )
    }

    private fun advanceSeconds(seconds: Long) {
        currentNow = currentNow.plusSeconds(seconds)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun login(pin: String = SimulatedRemote.DEMO_PIN): ByteArray {
        val result = runBlocking { repo.login(pin) }
        val success = result as DemoLoginResult.Success
        return success.eventKey
    }

    private fun validQr(ticketId: String, type: String = "VIP", eventId: String = SimulatedRemote.EVENT_ID): String {
        val key = SimulatedRemote.deriveDemoKey(SimulatedRemote.DEMO_PIN)
        val msg = "PTR1.$eventId.$ticketId.$type"
        val mac = javax.crypto.Mac.getInstance("HmacSHA256")
        mac.init(javax.crypto.spec.SecretKeySpec(key, "HmacSHA256"))
        val sig = mac.doFinal(msg.toByteArray(Charsets.UTF_8)).copyOf(10)
        val encoded = app.portaria.domain.Base32Url.encode(sig)
        return "$msg.$encoded"
    }

    @Test
    fun importAddsOnlyNewGuestsToTheActiveEvent() = runBlocking {
        login()
        val before = repo.observeGuests(SimulatedRemote.EVENT_ID).first().size
        val rows = listOf(
            app.portaria.domain.ImportedGuest("Zoe Import", "zoe@example.test", app.portaria.domain.TicketType.VIP),
        )

        assertEquals(1, repo.importGuests(rows))
        assertEquals(0, repo.importGuests(rows))
        assertEquals(before + 1, repo.observeGuests(SimulatedRemote.EVENT_ID).first().size)

        repo.setEventClosed(SimulatedRemote.EVENT_ID, true)
        val more = listOf(rows.first().copy(name = "Yan Import", email = "yan@example.test"))
        assertEquals(0, repo.importGuests(more))
    }

    @Test
    fun loginSeedsGuests() = runBlocking {
        login()
        val guests = repo.observeGuests(SimulatedRemote.EVENT_ID).first()
        assertEquals(240, guests.size)
    }

    @Test
    fun scanValidCreatesPendingRecord() = runBlocking {
        login()
        val result = repo.scan(validQr("TKT-0001"), "GATE-A", "julia")
        assertNotNull(result)
        assertEquals(ReadOutcome.VALID, result!!.decision.outcome)
        val records = repo.observeRecords(SimulatedRemote.EVENT_ID).first()
        assertEquals(1, records.size)
        assertEquals(SyncStatus.PENDING, records[0].syncStatus)
    }

    @Test
    fun scanDuplicateCreatesAttemptRecord() = runBlocking {
        login()
        val qr = validQr("TKT-0001")
        repo.scan(qr, "GATE-A", "julia")
        advanceSeconds(4)
        val second = repo.scan(qr, "GATE-B", "marcos")
        assertNotNull(second)
        assertEquals(ReadOutcome.ALREADY_USED, second!!.decision.outcome)
        val records = repo.observeRecords(SimulatedRemote.EVENT_ID).first()
        assertEquals(2, records.size)
    }

    @Test
    fun pendingCountReflectsQueue() = runBlocking {
        login()
        repo.scan(validQr("TKT-0001"), "GATE-A", "julia")
        repo.scan(validQr("TKT-0002"), "GATE-A", "julia")
        val pending = repo.observePendingCount().first()
        assertEquals(2, pending)
    }

    @Test
    fun syncNowClearsPendingWhenRemoteAccepts() = runBlocking {
        login()
        repo.scan(validQr("TKT-0001"), "GATE-A", "julia")
        repo.syncNow()
        val pending = repo.observePendingCount().first()
        assertEquals(0, pending)
        val records = repo.observeRecords(SimulatedRemote.EVENT_ID).first()
        assertTrue(records.all { it.syncStatus == SyncStatus.SENT })
    }

    @Test
    fun syncNowKeepsPendingWhenRemoteFails() = runBlocking {
        login()
        repo.scan(validQr("TKT-0001"), "GATE-A", "julia")
        remote.forcedFailure = true
        repo.syncNow()
        val pending = repo.observePendingCount().first()
        assertEquals(1, pending)
    }

    @Test
    fun syncNowRecoversAfterFailure() = runBlocking {
        login()
        repo.scan(validQr("TKT-0001"), "GATE-A", "julia")
        remote.forcedFailure = true
        repo.syncNow()
        assertEquals(1, repo.observePendingCount().first())
        remote.forcedFailure = false
        repo.syncNow()
        assertEquals(0, repo.observePendingCount().first())
    }

    @Test
    fun manualCheckInRequiresReasonAndCreatesRecord() = runBlocking {
        login()
        val rejected = repo.manualCheckIn("TKT-0001", "", "GATE-A", "julia")
        assertTrue(rejected is ManualActionResult.Rejected)

        val accepted = repo.manualCheckIn("TKT-0001", "QR ilegível", "GATE-A", "julia")
        assertTrue(accepted is ManualActionResult.Accepted)
        val records = repo.observeRecords(SimulatedRemote.EVENT_ID).first()
        assertEquals(1, records.size)
    }

    @Test
    fun undoRequiresSupervisorPin() = runBlocking {
        login()
        repo.scan(validQr("TKT-0001"), "GATE-A", "julia")
        val rejected = repo.undoEntry("TKT-0001", "erro", "0000", SimulatedRemote.DEMO_SUPERVISOR_PIN, "GATE-A", "julia")
        assertTrue(rejected is ManualActionResult.Rejected)

        val accepted = repo.undoEntry("TKT-0001", "erro", SimulatedRemote.DEMO_SUPERVISOR_PIN, SimulatedRemote.DEMO_SUPERVISOR_PIN, "GATE-A", "julia")
        assertTrue(accepted is ManualActionResult.Accepted)
    }

    @Test
    fun exportCsvContainsGuests() = runBlocking {
        login()
        val csv = repo.exportGuestsCsv(SimulatedRemote.EVENT_ID)
        assertTrue(csv.contains("TKT-0001"))
        assertTrue(csv.contains("name"))
        assertTrue(csv.contains("ticket_id"))
    }

    @Test
    fun countersReflectEntries() = runBlocking {
        login()
        repo.scan(validQr("TKT-0001", "VIP"), "GATE-A", "julia")
        repo.scan(validQr("TKT-0002", "PISTA"), "GATE-A", "julia")
        val counters = repo.observeCounters(SimulatedRemote.EVENT_ID).first()
        assertEquals(240, counters.totalGuests)
        assertEquals(2, counters.entered)
    }
}
