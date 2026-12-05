package app.portaria.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.portaria.data.DemoLoginResult
import app.portaria.data.PortariaRepository
import app.portaria.data.SessionSettings
import app.portaria.domain.EntryStateResolver
import app.portaria.domain.EventCounters
import app.portaria.domain.Guest
import app.portaria.domain.ManualActionResult
import app.portaria.domain.ScanDecision
import app.portaria.domain.ScanRecord
import app.portaria.domain.ScanRecordType
import app.portaria.domain.SyncStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ScanUiState(
    val lastDecision: ScanDecision? = null,
    val lastGuestName: String? = null,
    val showResult: Boolean = false,
)

data class GuestListItem(
    val guest: Guest,
    val entered: Boolean,
    val duplicateLate: Boolean,
    val lastEntryGate: String? = null,
    val lastEntryTime: String? = null,
)

class MainViewModel(private val repo: PortariaRepository) : ViewModel() {

    val settings: StateFlow<SessionSettings> = repo.settings.flow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SessionSettings())

    val pendingCount: StateFlow<Int> = repo.observePendingCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val guests: StateFlow<List<Guest>> = repo.settings.flow
        .flatMapLatest { repo.observeGuests(it.eventId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val records: StateFlow<List<ScanRecord>> = repo.settings.flow
        .flatMapLatest { repo.observeRecords(it.eventId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val counters: StateFlow<EventCounters?> = repo.settings.flow
        .flatMapLatest { repo.observeCounters(it.eventId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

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
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _scanState = MutableStateFlow(ScanUiState())
    val scanState: StateFlow<ScanUiState> = _scanState

    private var hideJob: Job? = null

    fun login(pin: String, operator: String, gateId: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = repo.login(pin)
            if (result is DemoLoginResult.Success) {
                repo.settings.setOperator(operator.trim())
                repo.settings.setGate(gateId)
                onResult(true)
            } else {
                onResult(false)
            }
        }
    }

    fun onQrScanned(raw: String) {
        val s = settings.value
        if (!s.loggedIn) return
        viewModelScope.launch {
            val result = repo.scan(raw, s.gateId, s.operatorName.ifBlank { "operador" }) ?: return@launch
            val guestName = result.decision.guestName
                ?: guests.value.firstOrNull { it.ticketId == result.decision.ticketId }?.name
            _scanState.value = ScanUiState(
                lastDecision = result.decision.copy(guestName = guestName),
                lastGuestName = guestName,
                showResult = true,
            )
            hideJob?.cancel()
            hideJob = viewModelScope.launch {
                delay(2500)
                dismissResult()
            }
        }
    }

    fun dismissResult() {
        _scanState.value = _scanState.value.copy(showResult = false)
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

    fun syncNow() {
        viewModelScope.launch { repo.syncNow() }
    }

    fun setSound(enabled: Boolean) = viewModelScope.launch { repo.settings.setSound(enabled) }
    fun setVibration(enabled: Boolean) = viewModelScope.launch { repo.settings.setVibration(enabled) }
    fun setLargeFont(enabled: Boolean) = viewModelScope.launch { repo.settings.setLargeFont(enabled) }
    fun setLanguage(value: String) = viewModelScope.launch { repo.settings.setLanguage(value) }

    suspend fun exportCsv(): String = repo.exportGuestsCsv(settings.value.eventId)

    companion object {
        fun factory(repo: PortariaRepository): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = MainViewModel(repo) as T
        }
    }
}
