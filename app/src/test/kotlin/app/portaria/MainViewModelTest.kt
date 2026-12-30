package app.portaria

import app.cash.turbine.test
import app.portaria.data.AppGateway
import app.portaria.data.DemoLoginResult
import app.portaria.data.SessionSettings
import app.portaria.data.SimulatedRemote
import app.portaria.domain.EventCounters
import app.portaria.domain.Guest
import app.portaria.domain.ManualActionResult
import app.portaria.domain.ReadOutcome
import app.portaria.domain.ScanDecision
import app.portaria.domain.ScanRecord
import app.portaria.domain.ScanRecordType
import app.portaria.domain.ScanResult
import app.portaria.domain.SyncState
import app.portaria.domain.SyncStatus
import app.portaria.domain.TicketType
import app.portaria.domain.ValidationReason
import app.portaria.ui.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val now: Instant = Instant.parse("2026-03-14T21:42:00Z")

    private fun guest(id: String = "TCK-0001", name: String = "Ana Souza", type: TicketType = TicketType.VIP, canceled: Boolean = false) =
        Guest(ticketId = id, name = name, email = "$id@example.test", type = type, canceled = canceled)

    private fun record(
        id: String,
        ticketId: String = "TCK-0001",
        type: ScanRecordType = ScanRecordType.ENTRY,
        outcome: ReadOutcome = ReadOutcome.VALID,
        reason: ValidationReason = ValidationReason.OK,
        syncStatus: SyncStatus = SyncStatus.SENT,
        gate: String = "GATE-A",
    ) = ScanRecord(
        id = id,
        ticketId = ticketId,
        eventId = "EVT-DEMO-2026",
        gateId = gate,
        operator = "operador",
        timestamp = now,
        type = type,
        outcome = outcome,
        reason = reason,
        note = null,
        syncStatus = syncStatus,
    )

    private class FakeGateway : AppGateway {
        val settingsState = MutableStateFlow(SessionSettings())
        val pendingState = MutableStateFlow(0)
        val guestsState = MutableStateFlow<List<Guest>>(emptyList())
        val recordsState = MutableStateFlow<List<ScanRecord>>(emptyList())

        var loginResult: DemoLoginResult = DemoLoginResult.InvalidPin
        var scanResult: ScanResult? = null
        var lastScanRaw: String? = null
        var manualResult: ManualActionResult = ManualActionResult.Accepted(
            ScanRecord("manual-1", "TCK-0001", "EVT-DEMO-2026", "GATE-A", "operador", Instant.parse("2026-03-14T21:42:00Z"), ScanRecordType.MANUAL_ENTRY, ReadOutcome.VALID, ValidationReason.OK, null, SyncStatus.PENDING)
        )
        var undoResult: ManualActionResult = ManualActionResult.Accepted(
            ScanRecord("undo-1", "TCK-0001", "EVT-DEMO-2026", "GATE-A", "operador", Instant.parse("2026-03-14T21:42:00Z"), ScanRecordType.MANUAL_UNDO, ReadOutcome.VALID, ValidationReason.OK, null, SyncStatus.PENDING)
        )
        var syncState: SyncState = SyncState(pendingCount = 0)
        var syncCalls = 0
        var exportedCsv: String = "csv"

        override val settingsFlow: Flow<SessionSettings> = settingsState
        override fun observePendingCount(): Flow<Int> = pendingState
        override fun observeGuests(eventId: String): Flow<List<Guest>> = guestsState
        override fun observeRecords(eventId: String): Flow<List<ScanRecord>> = recordsState
        override fun observeCounters(eventId: String): Flow<EventCounters> =
            kotlinx.coroutines.flow.combine(guestsState, recordsState) { g, r ->
                app.portaria.domain.CounterCalculator.calculate(g, r)
            }

        override suspend fun login(pin: String): DemoLoginResult = loginResult
        override suspend fun scan(rawQr: String, gateId: String, operator: String): ScanResult? {
            lastScanRaw = rawQr
            return scanResult
        }
        override suspend fun manualCheckIn(ticketId: String, reason: String, gateId: String, operator: String): ManualActionResult = manualResult
        override suspend fun undoEntry(ticketId: String, reason: String, supervisorPin: String, expectedSupervisorPin: String, gateId: String, operator: String): ManualActionResult = undoResult
        override suspend fun syncNow(): SyncState { syncCalls++; return syncState }
        override suspend fun exportGuestsCsv(eventId: String): String = exportedCsv
        override suspend fun setOperator(name: String) { settingsState.value = settingsState.value.copy(operatorName = name) }
        override suspend fun setGate(gateId: String) { settingsState.value = settingsState.value.copy(gateId = gateId) }
        override suspend fun setSound(enabled: Boolean) { settingsState.value = settingsState.value.copy(soundEnabled = enabled) }
        override suspend fun setVibration(enabled: Boolean) { settingsState.value = settingsState.value.copy(vibrationEnabled = enabled) }
        override suspend fun setLargeFont(enabled: Boolean) { settingsState.value = settingsState.value.copy(largeFont = enabled) }
        override suspend fun setLanguage(value: String) { settingsState.value = settingsState.value.copy(language = value) }
        override fun observeEvents(): Flow<List<app.portaria.data.EventInfo>> =
            MutableStateFlow(emptyList())
        override suspend fun logout() { settingsState.value = settingsState.value.copy(loggedIn = false) }
        override suspend fun restoreSession() {}
        override suspend fun switchEvent(eventId: String): Boolean {
            settingsState.value = settingsState.value.copy(eventId = eventId)
            return true
        }
        override suspend fun createEvent(
            name: String,
            venue: String,
            startsAt: Instant,
            quotas: Map<app.portaria.domain.TicketType, Int>,
            guests: List<app.portaria.domain.ImportedGuest>,
        ): app.portaria.data.EventInfo = app.portaria.data.EventInfo(
            eventId = "EVT-TEST", name = name, venue = venue, startsAt = startsAt,
            closed = false, quotaVip = 0, quotaPista = 0, quotaStaff = 0, quotaMeia = 0,
        )
        override suspend fun setEventClosed(eventId: String, closed: Boolean) {}
        override suspend fun importGuests(guests: List<app.portaria.domain.ImportedGuest>): Int = guests.size
        override suspend fun addWalkIn(
            name: String,
            type: app.portaria.domain.TicketType,
            gateId: String,
            operator: String,
        ): Guest? = Guest("WALK-0001", name, "", type)
        override suspend fun ticketCode(guest: Guest): String? = "PTR1.EVT-DEMO-2026." + guest.ticketId
        override suspend fun exportAuditCsv(eventId: String): String = exportedCsv
        override suspend fun setDarkTheme(dark: Boolean) { settingsState.value = settingsState.value.copy(darkTheme = dark) }
        override suspend fun setExpressMode(enabled: Boolean) { settingsState.value = settingsState.value.copy(expressMode = enabled) }
        override suspend fun changeTeamPin(currentPin: String, newPin: String): Boolean = true
        override suspend fun resetTeamPin(supervisorPin: String, expectedSupervisorPin: String): Boolean = true
    }

    @Test
    fun loginSuccessUpdatesSettingsAndReportsTrue() = runTest(dispatcher) {
        val fake = FakeGateway()
        fake.loginResult = DemoLoginResult.Success(
            event = SimulatedRemote(SimulatedRemote.DEMO_PIN.let { 0 }).demoEvent(),
            eventKey = ByteArray(32) { 1 },
        )
        val vm = MainViewModel(fake)
        advanceUntilIdle()

        var reported: Boolean? = null
        vm.login("2468", "Julia", "GATE-B") { reported = it }
        advanceUntilIdle()

        assertEquals(true, reported)
        assertEquals("Julia", fake.settingsState.value.operatorName)
        assertEquals("GATE-B", fake.settingsState.value.gateId)
    }

    @Test
    fun loginFailureReportsFalse() = runTest(dispatcher) {
        val fake = FakeGateway()
        fake.loginResult = DemoLoginResult.InvalidPin
        val vm = MainViewModel(fake)
        advanceUntilIdle()

        var reported: Boolean? = null
        vm.login("0000", "Julia", "GATE-A") { reported = it }
        advanceUntilIdle()

        assertEquals(false, reported)
        assertEquals("", fake.settingsState.value.operatorName)
    }

    @Test
    fun scanValidShowsResultAndHidesAfterDelay() = runTest(dispatcher) {
        val fake = FakeGateway()
        fake.settingsState.value = SessionSettings(loggedIn = true, operatorName = "julia", gateId = "GATE-A")
        fake.guestsState.value = listOf(guest("TCK-0001", "Ana Souza", TicketType.VIP))
        fake.scanResult = ScanResult(
            decision = ScanDecision(ReadOutcome.VALID, ValidationReason.OK, "TCK-0001", "Ana Souza", TicketType.VIP),
            record = record("r1", "TCK-0001", ScanRecordType.ENTRY, ReadOutcome.VALID, ValidationReason.OK, SyncStatus.PENDING),
        )
        val vm = MainViewModel(fake)
        advanceUntilIdle()

        vm.scanState.test {
            assertEquals(false, awaitItem().showResult)
            vm.onQrScanned("PTR1.EVT.TCK-0001.VIP.sig")
            advanceUntilIdle()
            val shown = awaitItem()
            assertTrue(shown.showResult)
            assertEquals(ReadOutcome.VALID, shown.lastDecision?.outcome)
            assertEquals("Ana Souza", shown.lastDecision?.guestName)
            advanceTimeBy(2600)
            val hidden = awaitItem()
            assertFalse(hidden.showResult)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun scanAlreadyUsedShowsFirstReadInfo() = runTest(dispatcher) {
        val fake = FakeGateway()
        fake.settingsState.value = SessionSettings(loggedIn = true, operatorName = "julia", gateId = "GATE-A")
        fake.scanResult = ScanResult(
            decision = ScanDecision(ReadOutcome.ALREADY_USED, ValidationReason.JA_USADO, "TCK-0001", "Ana Souza", TicketType.VIP, firstReadAt = now, firstReadGate = "GATE-B"),
            record = record("r2", "TCK-0001", ScanRecordType.DUPLICATE_ATTEMPT, ReadOutcome.ALREADY_USED, ValidationReason.JA_USADO, SyncStatus.PENDING),
        )
        val vm = MainViewModel(fake)
        advanceUntilIdle()

        vm.scanState.test {
            awaitItem() // initial
            vm.onQrScanned("qr")
            val state = awaitItem()
            assertTrue(state.showResult)
            assertEquals(ReadOutcome.ALREADY_USED, state.lastDecision?.outcome)
            assertEquals("GATE-B", state.lastDecision?.firstReadGate)
            assertEquals(now, state.lastDecision?.firstReadAt)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun scanInvalidShowsReason() = runTest(dispatcher) {
        val fake = FakeGateway()
        fake.settingsState.value = SessionSettings(loggedIn = true, operatorName = "julia", gateId = "GATE-A")
        fake.scanResult = ScanResult(
            decision = ScanDecision(ReadOutcome.INVALID, ValidationReason.ASSINATURA_INVALIDA, "TCK-FAKE", null, null),
            record = record("r3", "TCK-FAKE", ScanRecordType.INVALID_ATTEMPT, ReadOutcome.INVALID, ValidationReason.ASSINATURA_INVALIDA, SyncStatus.PENDING),
        )
        val vm = MainViewModel(fake)
        advanceUntilIdle()

        vm.scanState.test {
            awaitItem() // initial
            vm.onQrScanned("tampered")
            val state = awaitItem()
            assertTrue(state.showResult)
            assertEquals(ReadOutcome.INVALID, state.lastDecision?.outcome)
            assertEquals(ValidationReason.ASSINATURA_INVALIDA, state.lastDecision?.reason)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun scanInvalidCoversEachReason() = runTest(dispatcher) {
        val reasons = listOf(
            ValidationReason.FORMATO_INVALIDO,
            ValidationReason.ASSINATURA_INVALIDA,
            ValidationReason.EVENTO_ERRADO,
            ValidationReason.TIPO_DESCONHECIDO,
            ValidationReason.CANCELADO,
            ValidationReason.FORA_DA_JANELA,
        )
        for (reason in reasons) {
            val fake = FakeGateway()
            fake.settingsState.value = SessionSettings(loggedIn = true, operatorName = "julia", gateId = "GATE-A")
            fake.scanResult = ScanResult(
                decision = ScanDecision(ReadOutcome.INVALID, reason, "TCK-X", null, null),
                record = record("r-$reason", "TCK-X", ScanRecordType.INVALID_ATTEMPT, ReadOutcome.INVALID, reason, SyncStatus.PENDING),
            )
            val vm = MainViewModel(fake)
            advanceUntilIdle()
            vm.onQrScanned("bad-$reason")
            advanceUntilIdle()
            assertEquals("reason $reason", reason, vm.scanState.value.lastDecision?.reason)
            assertEquals(ReadOutcome.INVALID, vm.scanState.value.lastDecision?.outcome)
        }
    }

    @Test
    fun debounceReturnsNullDoesNotUpdateState() = runTest(dispatcher) {
        val fake = FakeGateway()
        fake.settingsState.value = SessionSettings(loggedIn = true, operatorName = "julia", gateId = "GATE-A")
        fake.scanResult = null
        val vm = MainViewModel(fake)
        advanceUntilIdle()

        vm.onQrScanned("same-qr")
        advanceUntilIdle()

        assertFalse(vm.scanState.value.showResult)
        assertNull(vm.scanState.value.lastDecision)
    }

    @Test
    fun scanIgnoredWhenNotLoggedIn() = runTest(dispatcher) {
        val fake = FakeGateway()
        fake.settingsState.value = SessionSettings(loggedIn = false)
        fake.scanResult = ScanResult(
            decision = ScanDecision(ReadOutcome.VALID, ValidationReason.OK, "TCK-1", "Ana", TicketType.VIP),
            record = record("r1"),
        )
        val vm = MainViewModel(fake)
        advanceUntilIdle()

        vm.onQrScanned("qr")
        advanceUntilIdle()

        assertNull(fake.lastScanRaw)
        assertFalse(vm.scanState.value.showResult)
    }

    @Test
    fun dismissResultHidesOverlay() = runTest(dispatcher) {
        val fake = FakeGateway()
        fake.settingsState.value = SessionSettings(loggedIn = true, operatorName = "julia", gateId = "GATE-A")
        fake.scanResult = ScanResult(
            decision = ScanDecision(ReadOutcome.VALID, ValidationReason.OK, "TCK-0001", "Ana Souza", TicketType.VIP),
            record = record("r1"),
        )
        val vm = MainViewModel(fake)
        advanceUntilIdle()
        vm.scanState.test {
            awaitItem() // initial
            vm.onQrScanned("qr")
            val shown = awaitItem()
            assertTrue(shown.showResult)
            vm.dismissResult()
            val hidden = awaitItem()
            assertFalse(hidden.showResult)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun pendingCountReflectsOfflineQueue() = runTest(dispatcher) {
        val fake = FakeGateway()
        val vm = MainViewModel(fake)
        vm.pendingCount.test {
            assertEquals(0, awaitItem())
            fake.pendingState.value = 7
            assertEquals(7, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun syncNowCallsRepository() = runTest(dispatcher) {
        val fake = FakeGateway()
        fake.syncState = SyncState(pendingCount = 0, lastSyncAt = now, clockSkew = null, lastError = null)
        val vm = MainViewModel(fake)
        advanceUntilIdle()

        vm.syncNow()
        advanceUntilIdle()

        assertEquals(1, fake.syncCalls)
    }

    @Test
    fun syncFailureStateExposedViaSettings() = runTest(dispatcher) {
        val fake = FakeGateway()
        fake.settingsState.value = SessionSettings(loggedIn = true, lastSyncError = "timeout", lastSyncEpochMs = now.toEpochMilli(), clockSkewMinutes = 4)
        val vm = MainViewModel(fake)
        advanceUntilIdle()

        vm.settings.test {
            val s = awaitItem()
            assertEquals("timeout", s.lastSyncError)
            assertEquals(4L, s.clockSkewMinutes)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun guestItemsMarkDuplicateLateAndEntered() = runTest(dispatcher) {
        val fake = FakeGateway()
        fake.settingsState.value = SessionSettings(loggedIn = true, eventId = "EVT-DEMO-2026")
        fake.guestsState.value = listOf(
            guest("TCK-1", "Ana Souza", TicketType.VIP),
            guest("TCK-2", "Bruno Lima", TicketType.PISTA),
        )
        fake.recordsState.value = listOf(
            record("r1", "TCK-1", ScanRecordType.ENTRY, ReadOutcome.VALID, ValidationReason.OK, SyncStatus.SENT, "GATE-A"),
            record("r2", "TCK-2", ScanRecordType.ENTRY, ReadOutcome.VALID, ValidationReason.OK, SyncStatus.CONFLICT_DUPLICATE_LATE, "GATE-B"),
        )
        val vm = MainViewModel(fake)
        advanceUntilIdle()

        vm.guestItems.test {
            val items = awaitItem()
            val ana = items.first { it.guest.ticketId == "TCK-1" }
            val bruno = items.first { it.guest.ticketId == "TCK-2" }
            assertTrue(ana.entered)
            assertFalse(ana.duplicateLate)
            assertTrue(bruno.duplicateLate)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun settingsTogglesUpdateStore() = runTest(dispatcher) {
        val fake = FakeGateway()
        val vm = MainViewModel(fake)
        advanceUntilIdle()

        vm.setSound(false)
        vm.setVibration(false)
        vm.setLargeFont(true)
        vm.setLanguage("en")
        advanceUntilIdle()

        val s = fake.settingsState.value
        assertFalse(s.soundEnabled)
        assertFalse(s.vibrationEnabled)
        assertTrue(s.largeFont)
        assertEquals("en", s.language)
    }

    @Test
    fun manualCheckInDelegatesToRepository() = runTest(dispatcher) {
        val fake = FakeGateway()
        fake.settingsState.value = SessionSettings(loggedIn = true, operatorName = "julia", gateId = "GATE-A")
        fake.manualResult = ManualActionResult.Accepted(record("m1", type = ScanRecordType.MANUAL_ENTRY))
        val vm = MainViewModel(fake)
        advanceUntilIdle()

        var result: ManualActionResult? = null
        vm.manualCheckIn("TCK-1", "fila travou") { result = it }
        advanceUntilIdle()

        assertTrue(result is ManualActionResult.Accepted)
    }

    @Test
    fun undoEntryDelegatesToRepository() = runTest(dispatcher) {
        val fake = FakeGateway()
        fake.settingsState.value = SessionSettings(loggedIn = true, operatorName = "julia", gateId = "GATE-A", supervisorPin = "1357")
        fake.undoResult = ManualActionResult.Rejected("bad_pin")
        val vm = MainViewModel(fake)
        advanceUntilIdle()

        var result: ManualActionResult? = null
        vm.undoEntry("TCK-1", "erro", "0000") { result = it }
        advanceUntilIdle()

        val rejected = result as ManualActionResult.Rejected
        assertEquals("bad_pin", rejected.errorCode)
    }

    @Test
    fun scanFillsGuestNameFromListWhenDecisionHasNoName() = runTest(dispatcher) {
        val fake = FakeGateway()
        fake.settingsState.value = SessionSettings(loggedIn = true, operatorName = "julia", gateId = "GATE-A")
        fake.guestsState.value = listOf(guest("TCK-0001", "Ana Souza", TicketType.VIP))
        fake.scanResult = ScanResult(
            decision = ScanDecision(ReadOutcome.INVALID, ValidationReason.CANCELADO, "TCK-0001", null, TicketType.VIP),
            record = record("r1", "TCK-0001", ScanRecordType.INVALID_ATTEMPT, ReadOutcome.INVALID, ValidationReason.CANCELADO, SyncStatus.PENDING),
        )
        val vm = MainViewModel(fake)
        advanceUntilIdle()

        vm.onQrScanned("qr")
        advanceUntilIdle()

        assertEquals("Ana Souza", vm.scanState.value.lastDecision?.guestName)
    }

    @Test
    fun countersExposeEnteredAndTotal() = runTest(dispatcher) {
        val fake = FakeGateway()
        fake.settingsState.value = SessionSettings(loggedIn = true, eventId = "EVT-DEMO-2026")
        fake.guestsState.value = listOf(guest("TCK-1"), guest("TCK-2"))
        fake.recordsState.value = listOf(record("r1", "TCK-1", ScanRecordType.ENTRY, ReadOutcome.VALID, ValidationReason.OK, SyncStatus.SENT))
        val vm = MainViewModel(fake)
        advanceUntilIdle()

        vm.counters.test {
            val c = awaitItem()
            assertEquals(2, c?.totalGuests)
            assertEquals(1, c?.entered)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun exportCsvDelegatesToRepository() = runTest(dispatcher) {
        val fake = FakeGateway()
        fake.settingsState.value = SessionSettings(loggedIn = true, eventId = "EVT-DEMO-2026")
        fake.exportedCsv = "ticketId,name\nTCK-0001,Ana"
        val vm = MainViewModel(fake)
        advanceUntilIdle()

        val csv = vm.exportCsv()
        assertTrue(csv.contains("TCK-0001"))
    }

    @Test
    fun dismissThenNewScanShowsAgain() = runTest(dispatcher) {
        val fake = FakeGateway()
        fake.settingsState.value = SessionSettings(loggedIn = true, operatorName = "julia", gateId = "GATE-A")
        fake.scanResult = ScanResult(
            decision = ScanDecision(ReadOutcome.VALID, ValidationReason.OK, "TCK-0001", "Ana Souza", TicketType.VIP),
            record = record("r1"),
        )
        val vm = MainViewModel(fake)
        advanceUntilIdle()
        vm.scanState.test {
            awaitItem() // initial
            vm.onQrScanned("qr1")
            assertTrue(awaitItem().showResult)
            vm.dismissResult()
            assertFalse(awaitItem().showResult)
            vm.onQrScanned("qr2")
            assertTrue(awaitItem().showResult)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
