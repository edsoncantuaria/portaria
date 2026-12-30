package app.portaria.data

import app.portaria.domain.Clock
import app.portaria.domain.CounterCalculator
import app.portaria.domain.CsvExport
import app.portaria.domain.CsvImport
import app.portaria.domain.CsvIssuer
import app.portaria.domain.EntryStateResolver
import app.portaria.domain.EventConfig
import app.portaria.domain.EventCounters
import app.portaria.domain.Guest
import app.portaria.domain.IdGenerator
import app.portaria.domain.ImportedGuest
import app.portaria.domain.ManualActionResult
import app.portaria.domain.ManualActions
import app.portaria.domain.ScanRecord
import app.portaria.domain.ScanResult
import app.portaria.domain.ScanService
import app.portaria.domain.SyncCoordinator
import app.portaria.domain.SyncState
import app.portaria.domain.TicketCodec
import app.portaria.domain.TicketType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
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
    private val eventDao = db.eventDao()
    private val ids = IdGenerator { UUID.randomUUID().toString() }
    private val scanService = ScanService(clock = clock, idGenerator = ids)
    private val manualActions = ManualActions(clock = clock, idGenerator = ids)
    private val syncCoordinator = SyncCoordinator(remote, clock)
    private val codec = TicketCodec()

    @Volatile private var eventKey: ByteArray? = null
    @Volatile private var eventConfig: EventConfig? = null

    fun hasKey(): Boolean = eventKey != null
    fun currentConfig(): EventConfig? = eventConfig

    override suspend fun login(pin: String): DemoLoginResult {
        val current = settings.flow.first()
        val pinOk = if (current.teamPinHash.isBlank()) {
            pin == SimulatedRemote.DEMO_PIN
        } else {
            hashPin(pin) == current.teamPinHash
        }
        if (!pinOk) return DemoLoginResult.InvalidPin

        // PIN válido: baixa o evento demo (chave + lista) e registra o
        // evento no aparelho. Se já havia um evento local ativo, ele é
        // mantido como ativo; o demo entra na lista de Meus eventos.
        val result = remote.login(SimulatedRemote.DEMO_PIN)
        if (result is DemoLoginResult.Success) {
            val demo = result.event
            guestDao.upsertAll(demo.guests.map { it.toEntity(demo.config.eventId) })
            val existing = eventDao.getById(demo.config.eventId)
            eventDao.upsert(
                EventEntity(
                    eventId = demo.config.eventId,
                    name = demo.config.name,
                    venue = SimulatedRemote.EVENT_VENUE,
                    startsAtEpochMs = demo.config.windowStart.toEpochMilli(),
                    windowStartEpochMs = demo.config.windowStart.toEpochMilli(),
                    windowEndEpochMs = demo.config.windowEnd.toEpochMilli(),
                    keyHex = result.eventKey.toHex(),
                    closed = existing?.closed ?: false,
                    quotaVip = 40,
                    quotaPista = 160,
                    quotaStaff = 40,
                    quotaMeia = 0,
                    createdAtEpochMs = existing?.createdAtEpochMs ?: Instant.now().toEpochMilli(),
                )
            )
            val activeId = current.eventId
            val active = eventDao.getById(activeId)
            if (active == null || activeId == demo.config.eventId) {
                activate(demo.config.eventId)
            } else {
                activate(activeId)
            }
            settings.setLoggedIn(true)
        }
        return result
    }

    override suspend fun logout() {
        settings.clearSession()
    }

    override suspend fun restoreSession() {
        if (eventKey != null && eventConfig != null) return
        val current = settings.flow.first()
        if (!current.loggedIn) return
        if (!activate(current.eventId)) {
            // Evento ativo sumiu (banco limpo): volta para o demo no
            // próximo login em vez de operar sem chave.
            settings.setLoggedIn(false)
        }
    }

    private suspend fun activate(eventId: String): Boolean {
        val entity = eventDao.getById(eventId) ?: return false
        eventKey = entity.keyHex.hexToBytes()
        eventConfig = EventConfig(
            eventId = entity.eventId,
            name = entity.name,
            windowStart = Instant.ofEpochMilli(entity.windowStartEpochMs),
            windowEnd = Instant.ofEpochMilli(entity.windowEndEpochMs),
        )
        settings.setEvent(eventId)
        scanService.resetDebounce()
        return true
    }

    override suspend fun switchEvent(eventId: String): Boolean = activate(eventId)

    override suspend fun createEvent(
        name: String,
        venue: String,
        startsAt: Instant,
        quotas: Map<TicketType, Int>,
        guests: List<ImportedGuest>,
    ): EventInfo {
        val eventId = "EVT-" + UUID.randomUUID().toString().take(8).uppercase()
        val key = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val entity = EventEntity(
            eventId = eventId,
            name = name.trim(),
            venue = venue.trim(),
            startsAtEpochMs = startsAt.toEpochMilli(),
            // Porta abre 4h antes e fecha 12h depois do início.
            windowStartEpochMs = startsAt.minusSeconds(4 * 3600).toEpochMilli(),
            windowEndEpochMs = startsAt.plusSeconds(12 * 3600).toEpochMilli(),
            keyHex = key.toHex(),
            closed = false,
            quotaVip = quotas[TicketType.VIP] ?: 0,
            quotaPista = quotas[TicketType.PISTA] ?: 0,
            quotaStaff = quotas[TicketType.STAFF] ?: 0,
            quotaMeia = quotas[TicketType.MEIA] ?: 0,
            createdAtEpochMs = Instant.now().toEpochMilli(),
        )
        eventDao.upsert(entity)
        addToList(eventId, guests, firstNumber = 1)
        activate(eventId)
        return entity.toInfo()
    }

    override suspend fun importGuests(guests: List<ImportedGuest>): Int {
        val config = eventConfig ?: return 0
        if (eventDao.getById(config.eventId)?.closed != false) return 0
        val existing = guestDao.listByEvent(config.eventId).map { it.toDomain() }
        val fresh = CsvImport.newOnly(guests, existing)
        addToList(config.eventId, fresh, firstNumber = existing.count { it.ticketId.startsWith("TKT-") } + 1)
        return fresh.size
    }

    private suspend fun addToList(eventId: String, guests: List<ImportedGuest>, firstNumber: Int) {
        guestDao.upsertAll(
            guests.mapIndexed { index, guest ->
                Guest(
                    ticketId = "TKT-" + (firstNumber + index).toString().padStart(4, '0') + "-" + eventId.takeLast(4),
                    name = guest.name,
                    email = guest.email,
                    type = guest.type,
                ).toEntity(eventId)
            }
        )
    }

    override suspend fun setEventClosed(eventId: String, closed: Boolean) {
        eventDao.setClosed(eventId, closed)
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

    override fun observeEvents(): Flow<List<EventInfo>> =
        eventDao.observeAll().map { list -> list.map { it.toInfo() } }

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

    override suspend fun addWalkIn(name: String, type: TicketType, gateId: String, operator: String): Guest? {
        val config = eventConfig ?: return null
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return null
        val existing = guestDao.listByEvent(config.eventId)
        val walkIns = existing.count { it.ticketId.startsWith("WALK-") }
        val guest = Guest(
            ticketId = "WALK-" + (walkIns + 1).toString().padStart(4, '0') + "-" + config.eventId.takeLast(4),
            name = cleanName,
            email = "",
            type = type,
        )
        guestDao.upsert(guest.toEntity(config.eventId))
        val records = recordDao.listByEvent(config.eventId).map { it.toDomain() }
        val result = manualActions.manualCheckIn(guest.ticketId, "walk-in", config.eventId, gateId, operator, records)
        if (result is ManualActionResult.Accepted) recordDao.insert(result.record.toEntity())
        return guest
    }

    override suspend fun ticketCode(guest: Guest): String? {
        val key = eventKey ?: return null
        val config = eventConfig ?: return null
        return codec.encode(codec.createSigned(config.eventId, guest.ticketId, guest.type, key))
    }

    override suspend fun syncNow(): SyncState {
        val pending = recordDao.pending(200).map { it.toDomain() }
        val outcome = syncCoordinator.sync(pending)
        for (record in outcome.uploaded) {
            recordDao.updateSyncStatus(record.id, record.syncStatus.name, record.note)
        }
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
        return CsvExport.guestsCsv(issuerFor(eventId), guests, records)
    }

    override suspend fun exportAuditCsv(eventId: String): String {
        val records = recordDao.listByEvent(eventId).map { it.toDomain() }
        return CsvExport.auditCsv(issuerFor(eventId), records)
    }

    private suspend fun issuerFor(eventId: String) = CsvIssuer(
        eventId = eventId,
        eventName = eventDao.getById(eventId)?.name.orEmpty(),
        gateId = settings.flow.first().gateId,
        issuedAt = clock.now(),
    )

    fun resolveState(guest: Guest, records: List<ScanRecord>) = EntryStateResolver.activeEntry(records, guest.ticketId)

    override suspend fun setOperator(name: String) = settings.setOperator(name)
    override suspend fun setGate(gateId: String) = settings.setGate(gateId)
    override suspend fun setSound(enabled: Boolean) = settings.setSound(enabled)
    override suspend fun setVibration(enabled: Boolean) = settings.setVibration(enabled)
    override suspend fun setLargeFont(enabled: Boolean) = settings.setLargeFont(enabled)
    override suspend fun setLanguage(value: String) = settings.setLanguage(value)
    override suspend fun setDarkTheme(dark: Boolean) = settings.setDarkTheme(dark)
    override suspend fun setExpressMode(enabled: Boolean) = settings.setExpressMode(enabled)

    override suspend fun changeTeamPin(currentPin: String, newPin: String): Boolean {
        if (newPin.length != 4 || !newPin.all { it.isDigit() }) return false
        val current = settings.flow.first()
        val currentOk = if (current.teamPinHash.isBlank()) {
            currentPin == SimulatedRemote.DEMO_PIN
        } else {
            hashPin(currentPin) == current.teamPinHash
        }
        if (!currentOk) return false
        settings.setTeamPinHash(hashPin(newPin))
        return true
    }

    override suspend fun resetTeamPin(supervisorPin: String, expectedSupervisorPin: String): Boolean {
        if (supervisorPin.isBlank() || supervisorPin != expectedSupervisorPin) return false
        settings.setTeamPinHash("")
        return true
    }

    companion object {
        fun hashPin(pin: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            return digest.digest("portaria-team-pin-v1:$pin".toByteArray(Charsets.UTF_8)).toHex()
        }
    }
}

private fun EventEntity.toInfo(): EventInfo = EventInfo(
    eventId = eventId,
    name = name,
    venue = venue,
    startsAt = Instant.ofEpochMilli(startsAtEpochMs),
    closed = closed,
    quotaVip = quotaVip,
    quotaPista = quotaPista,
    quotaStaff = quotaStaff,
    quotaMeia = quotaMeia,
)

private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

private fun String.hexToBytes(): ByteArray =
    chunked(2).map { it.toInt(16).toByte() }.toByteArray()
