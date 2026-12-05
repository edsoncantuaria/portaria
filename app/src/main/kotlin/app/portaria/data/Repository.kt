package app.portaria.data

import app.portaria.domain.Clock
import app.portaria.domain.CounterCalculator
import app.portaria.domain.CsvExport
import app.portaria.domain.EntryStateResolver
import app.portaria.domain.EventConfig
import app.portaria.domain.EventCounters
import app.portaria.domain.Guest
import app.portaria.domain.IdGenerator
import app.portaria.domain.ManualActionResult
import app.portaria.domain.ManualActions
import app.portaria.domain.ScanRecord
import app.portaria.domain.ScanResult
import app.portaria.domain.ScanService
import app.portaria.domain.SyncCoordinator
import app.portaria.domain.SyncState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.util.UUID

class PortariaRepository(
    private val db: PortariaDatabase,
    private val remote: SimulatedRemote,
    val settings: SettingsStore,
    private val clock: Clock = Clock { Instant.now() },
) : AppGateway {
    private val guestDao = db.guestDao()
    private val recordDao = db.scanRecordDao()
    private val ids = IdGenerator { UUID.randomUUID().toString() }
    private val scanService = ScanService(clock = clock, idGenerator = ids)
    private val manualActions = ManualActions(clock = clock, idGenerator = ids)
    private val syncCoordinator = SyncCoordinator(remote, clock)

    @Volatile private var eventKey: ByteArray? = null
    @Volatile private var eventConfig: EventConfig? = null

    fun hasKey(): Boolean = eventKey != null
    fun currentConfig(): EventConfig? = eventConfig

    override suspend fun login(pin: String): DemoLoginResult {
        val result = remote.login(pin)
        if (result is DemoLoginResult.Success) {
            eventKey = result.eventKey
            eventConfig = result.event.config
            guestDao.upsertAll(result.event.guests.map { it.toEntity(result.event.config.eventId) })
            settings.setEvent(result.event.config.eventId)
            settings.setLoggedIn(true)
        }
        return result
    }

    override val settingsFlow: Flow<SessionSettings> = settings.flow

    override fun observeGuests(eventId: String): Flow<List<Guest>> =
        guestDao.observeByEvent(eventId).map { list -> list.map { it.toDomain() } }

    override fun observeRecords(eventId: String): Flow<List<ScanRecord>> =
        recordDao.observeByEvent(eventId).map { list -> list.map { it.toDomain() } }

    fun observeRecordsByTicket(ticketId: String): Flow<List<ScanRecord>> =
        recordDao.observeByTicket(ticketId).map { list -> list.map { it.toDomain() } }

    override fun observePendingCount(): Flow<Int> = recordDao.observePendingCount()

    override fun observeCounters(eventId: String): Flow<EventCounters> = combine(observeGuests(eventId), observeRecords(eventId)) { guests, records ->
        CounterCalculator.calculate(guests, records)
    }

    suspend fun getGuest(ticketId: String): Guest? = guestDao.getByTicket(ticketId)?.toDomain()

    override suspend fun scan(rawQr: String, gateId: String, operator: String): ScanResult? {
        val key = eventKey ?: return null
        val config = eventConfig ?: return null
        val guests = guestDao.listByEvent(config.eventId).map { it.toDomain() }
        val records = recordDao.listByEvent(config.eventId).map { it.toDomain() }
        val canceled = guests.filter { it.canceled }.map { it.ticketId }.toSet()
        val result = scanService.scan(rawQr, key, config, canceled, records, gateId, operator) ?: return null
        recordDao.insert(result.record.toEntity())
        val guest = guests.firstOrNull { it.ticketId == result.decision.ticketId }
        return if (guest != null) {
            result.copy(decision = result.decision.copy(guestName = guest.name))
        } else result
    }

    override suspend fun manualCheckIn(ticketId: String, reason: String, gateId: String, operator: String): ManualActionResult {
        val config = eventConfig ?: return ManualActionResult.Rejected("no_session")
        val records = recordDao.listByEvent(config.eventId).map { it.toDomain() }
        val result = manualActions.manualCheckIn(ticketId, reason, config.eventId, gateId, operator, records)
        if (result is ManualActionResult.Accepted) recordDao.insert(result.record.toEntity())
        return result
    }

    override suspend fun undoEntry(ticketId: String, reason: String, supervisorPin: String, expectedSupervisorPin: String, gateId: String, operator: String): ManualActionResult {
        val config = eventConfig ?: return ManualActionResult.Rejected("no_session")
        val records = recordDao.listByEvent(config.eventId).map { it.toDomain() }
        val result = manualActions.undoEntry(ticketId, reason, supervisorPin, expectedSupervisorPin, config.eventId, gateId, operator, records)
        if (result is ManualActionResult.Accepted) recordDao.insert(result.record.toEntity())
        return result
    }

    override suspend fun syncNow(): SyncState {
        val pending = recordDao.pending(200).map { it.toDomain() }
        val outcome = syncCoordinator.sync(pending)
        db.runInTransaction {
            // applySyncResult is suspend in DAO but runInTransaction needs blocking; use simple loop
        }
        for (record in outcome.uploaded) {
            recordDao.updateSyncStatus(record.id, record.syncStatus.name, record.note)
        }
        // apply remote conflicts/records
        for (record in outcome.remoteRecords) {
            val existing = recordDao.listByTicket(record.ticketId ?: continue)
            val local = existing.firstOrNull { it.id == record.id }
            if (local != null) {
                recordDao.updateSyncStatus(record.id, record.syncStatus.name, record.note)
            } else {
                recordDao.insert(record.toEntity())
            }
        }
        settings.setSyncResult(
            epochMs = Instant.now().toEpochMilli(),
            error = outcome.state.lastError,
            skewMinutes = outcome.state.clockSkew?.toMinutes() ?: 0L,
        )
        return outcome.state
    }

    override suspend fun exportGuestsCsv(eventId: String): String {
        val guests = guestDao.listByEvent(eventId).map { it.toDomain() }
        val records = recordDao.listByEvent(eventId).map { it.toDomain() }
        return CsvExport.guestsCsv(guests, records)
    }

    fun resolveState(guest: Guest, records: List<ScanRecord>) = EntryStateResolver.activeEntry(records, guest.ticketId)

    override suspend fun setOperator(name: String) = settings.setOperator(name)
    override suspend fun setGate(gateId: String) = settings.setGate(gateId)
    override suspend fun setSound(enabled: Boolean) = settings.setSound(enabled)
    override suspend fun setVibration(enabled: Boolean) = settings.setVibration(enabled)
    override suspend fun setLargeFont(enabled: Boolean) = settings.setLargeFont(enabled)
    override suspend fun setLanguage(value: String) = settings.setLanguage(value)
}
