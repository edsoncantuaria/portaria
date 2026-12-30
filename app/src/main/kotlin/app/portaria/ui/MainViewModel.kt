package app.portaria.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.portaria.data.AppGateway
import app.portaria.data.DemoLoginResult
import app.portaria.data.EventInfo
import app.portaria.data.SessionSettings
import app.portaria.domain.EntryStateResolver
import app.portaria.domain.EventCounters
import app.portaria.domain.Guest
import app.portaria.domain.ImportedGuest
import app.portaria.domain.ManualActionResult
import app.portaria.domain.ReadOutcome
import app.portaria.domain.ScanDecision
import app.portaria.domain.ScanRecord
import app.portaria.domain.ScanRecordType
import app.portaria.domain.SyncStatus
import app.portaria.domain.TicketType
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant

data class ScanUiState(
    val lastDecision: ScanDecision? = null,
    val lastGuestName: String? = null,
    val showResult: Boolean = false,
    // Expresso: válido vira flash compacto no topo, sem carimbo cheio.
    val expressFlash: Boolean = false,
)

data class GuestListItem(
    val guest: Guest,
    val entered: Boolean,
    val duplicateLate: Boolean,
    val lastEntryGate: String? = null,
    val lastEntryTime: String? = null,
)

/** Linha da fita de recentes abaixo do viewfinder. */
data class RecentEntry(
    val recordId: String,
    val guestName: String,
    val ticketType: TicketType?,
    val outcome: ReadOutcome,
    val timestamp: Instant,
    val gateId: String,
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class MainViewModel(private val repo: AppGateway) : ViewModel() {

    val settings: StateFlow<SessionSettings> = repo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, SessionSettings())

    val pendingCount: StateFlow<Int> = repo.observePendingCount()
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val guests: StateFlow<List<Guest>> = repo.settingsFlow
        .flatMapLatest { repo.observeGuests(it.eventId) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val records: StateFlow<List<ScanRecord>> = repo.settingsFlow
        .flatMapLatest { repo.observeRecords(it.eventId) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val counters: StateFlow<EventCounters?> = repo.settingsFlow
        .flatMapLatest { repo.observeCounters(it.eventId) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val events: StateFlow<List<EventInfo>> = repo.observeEvents()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val activeEvent: StateFlow<EventInfo?> = combine(events, settings) { list, s ->
        list.firstOrNull { it.eventId == s.eventId }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val guestItems: StateFlow<List<GuestListItem>> = combine(guests, records) { g, r ->
        g.map { guest ->
            val active = EntryStateResolver.activeEntry(r, guest.ticketId)
            val duplicateLate = r.any {
                it.ticketId == guest.ticketId &&
                    it.syncStatus == SyncStatus.CONFLICT_DUPLICATE_LATE &&
                    (it.type == ScanRecordType.ENTRY || it.type == ScanRecordType.MANUAL_ENTRY)
            }
            GuestListItem(
                guest = guest,
                entered = active != null,
                duplicateLate = duplicateLate,
                lastEntryGate = active?.gateId,
                lastEntryTime = active?.timestamp?.toString(),
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Últimas leituras da porta, mais recente primeiro (fita de recentes). */
    val recentEntries: StateFlow<List<RecentEntry>> = combine(guests, records) { g, r ->
        val byTicket = g.associateBy { it.ticketId }
        r.filter { it.type != ScanRecordType.MANUAL_UNDO }
            .sortedWith(compareByDescending<ScanRecord> { it.timestamp }.thenByDescending { it.id })
            .take(6)
            .map { record ->
                val guest = record.ticketId?.let { byTicket[it] }
                RecentEntry(
                    recordId = record.id,
                    guestName = guest?.name ?: record.ticketId.orEmpty(),
                    ticketType = guest?.type,
                    outcome = record.outcome,
                    timestamp = record.timestamp,
                    gateId = record.gateId,
                )
            }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _scanState = MutableStateFlow(ScanUiState())
    val scanState: StateFlow<ScanUiState> = _scanState

    private var hideJob: Job? = null

    init {
        viewModelScope.launch { repo.restoreSession() }
    }

    fun login(pin: String, operator: String, gateId: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = repo.login(pin)
            if (result is DemoLoginResult.Success) {
                repo.setOperator(operator.trim())
                repo.setGate(gateId)
                onResult(true)
            } else {
                onResult(false)
            }
        }
    }

    fun logout() {
        viewModelScope.launch { repo.logout() }
    }

    fun onQrScanned(raw: String) {
        val s = settings.value
        if (!s.loggedIn) return
        if (activeEvent.value?.closed == true) return
        viewModelScope.launch {
            val result = repo.scan(raw, s.gateId, s.operatorName.ifBlank { "operador" }) ?: return@launch
            val guestName = result.decision.guestName
                ?: guests.value.firstOrNull { it.ticketId == result.decision.ticketId }?.name
            // Expresso só encurta o caminho do válido; já usado e
            // inválido sempre param a fila com o carimbo cheio.
            val express = s.expressMode && result.decision.outcome == ReadOutcome.VALID
            _scanState.value = ScanUiState(
                lastDecision = result.decision.copy(guestName = guestName),
                lastGuestName = guestName,
                showResult = true,
                expressFlash = express,
            )
            hideJob?.cancel()
            hideJob = viewModelScope.launch {
                delay(if (express) 1100 else 2500)
                dismissResult()
            }
        }
    }

    fun dismissResult() {
        hideJob?.cancel()
        _scanState.value = _scanState.value.copy(showResult = false, expressFlash = false)
    }

    fun manualCheckIn(ticketId: String, reason: String, onDone: (ManualActionResult) -> Unit) {
        val s = settings.value
        viewModelScope.launch {
            onDone(repo.manualCheckIn(ticketId, reason, s.gateId, s.operatorName.ifBlank { "operador" }))
        }
    }

    fun undoEntry(ticketId: String, reason: String, supervisorPin: String, onDone: (ManualActionResult) -> Unit) {
        val s = settings.value
        viewModelScope.launch {
            onDone(repo.undoEntry(ticketId, reason, supervisorPin, s.supervisorPin, s.gateId, s.operatorName.ifBlank { "operador" }))
        }
    }

    fun addWalkIn(name: String, type: TicketType, onDone: (Guest?) -> Unit) {
        val s = settings.value
        viewModelScope.launch {
            onDone(repo.addWalkIn(name, type, s.gateId, s.operatorName.ifBlank { "operador" }))
        }
    }

    fun ticketCode(guest: Guest, onDone: (String?) -> Unit) {
        viewModelScope.launch { onDone(repo.ticketCode(guest)) }
    }

    fun switchEvent(eventId: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch { onDone(repo.switchEvent(eventId)) }
    }

    fun createEvent(
        name: String,
        venue: String,
        startsAt: Instant,
        quotas: Map<TicketType, Int>,
        guests: List<ImportedGuest>,
        onDone: (EventInfo) -> Unit,
    ) {
        viewModelScope.launch {
            onDone(repo.createEvent(name, venue, startsAt, quotas, guests))
        }
    }

    fun importGuests(guests: List<ImportedGuest>, onDone: (Int) -> Unit) {
        viewModelScope.launch { onDone(repo.importGuests(guests)) }
    }

    fun setEventClosed(eventId: String, closed: Boolean) {
        viewModelScope.launch { repo.setEventClosed(eventId, closed) }
    }

    fun syncNow() {
        viewModelScope.launch { repo.syncNow() }
    }

    fun setSound(enabled: Boolean) = viewModelScope.launch { repo.setSound(enabled) }
    fun setVibration(enabled: Boolean) = viewModelScope.launch { repo.setVibration(enabled) }
    fun setLargeFont(enabled: Boolean) = viewModelScope.launch { repo.setLargeFont(enabled) }
    fun setLanguage(value: String) = viewModelScope.launch { repo.setLanguage(value) }
    fun setDarkTheme(dark: Boolean) = viewModelScope.launch { repo.setDarkTheme(dark) }
    fun setExpressMode(enabled: Boolean) = viewModelScope.launch { repo.setExpressMode(enabled) }
    fun setGate(gateId: String) = viewModelScope.launch { repo.setGate(gateId) }

    fun changeTeamPin(currentPin: String, newPin: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch { onDone(repo.changeTeamPin(currentPin, newPin)) }
    }

    fun resetTeamPin(supervisorPin: String, onDone: (Boolean) -> Unit) {
        val s = settings.value
        viewModelScope.launch { onDone(repo.resetTeamPin(supervisorPin, s.supervisorPin)) }
    }

    suspend fun exportCsv(): String = repo.exportGuestsCsv(settings.value.eventId)

    suspend fun exportAuditCsv(): String = repo.exportAuditCsv(settings.value.eventId)

    companion object {
        fun factory(repo: AppGateway): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = MainViewModel(repo) as T
        }
    }
}
