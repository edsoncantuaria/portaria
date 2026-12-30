package app.portaria.data

import app.portaria.domain.EventCounters
import app.portaria.domain.Guest
import app.portaria.domain.ImportedGuest
import app.portaria.domain.ManualActionResult
import app.portaria.domain.ScanRecord
import app.portaria.domain.ScanResult
import app.portaria.domain.SyncState
import app.portaria.domain.TicketType
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/** Evento como a UI enxerga (demo ou criado no aparelho). */
data class EventInfo(
    val eventId: String,
    val name: String,
    val venue: String,
    val startsAt: Instant,
    val closed: Boolean,
    val quotaVip: Int,
    val quotaPista: Int,
    val quotaStaff: Int,
    val quotaMeia: Int,
) {
    fun quotaFor(type: TicketType): Int = when (type) {
        TicketType.VIP -> quotaVip
        TicketType.PISTA -> quotaPista
        TicketType.STAFF -> quotaStaff
        TicketType.MEIA -> quotaMeia
    }
}

interface AppGateway {
    val settingsFlow: Flow<SessionSettings>
    fun observePendingCount(): Flow<Int>
    fun observeGuests(eventId: String): Flow<List<Guest>>
    fun observeRecords(eventId: String): Flow<List<ScanRecord>>
    fun observeCounters(eventId: String): Flow<EventCounters>
    fun observeEvents(): Flow<List<EventInfo>>

    suspend fun login(pin: String): DemoLoginResult
    suspend fun logout()
    /** Garante chave/config do evento ativo após reabrir o app logado. */
    suspend fun restoreSession()
    suspend fun switchEvent(eventId: String): Boolean
    suspend fun createEvent(
        name: String,
        venue: String,
        startsAt: Instant,
        quotas: Map<TicketType, Int>,
        guests: List<ImportedGuest>,
    ): EventInfo
    /** Adds CSV rows to the active event, skipping guests already listed. Returns how many were added. */
    suspend fun importGuests(guests: List<ImportedGuest>): Int
    suspend fun setEventClosed(eventId: String, closed: Boolean)

    suspend fun scan(rawQr: String, gateId: String, operator: String): ScanResult?
    suspend fun manualCheckIn(ticketId: String, reason: String, gateId: String, operator: String): ManualActionResult
    suspend fun undoEntry(ticketId: String, reason: String, supervisorPin: String, expectedSupervisorPin: String, gateId: String, operator: String): ManualActionResult
    /** Walk-in: cadastra na porta e já registra a entrada. Devolve o convidado criado. */
    suspend fun addWalkIn(name: String, type: TicketType, gateId: String, operator: String): Guest?
    /** Código PTR1 assinado do ingresso, para conferir/copiar no detalhe. */
    suspend fun ticketCode(guest: Guest): String?

    suspend fun syncNow(): SyncState
    suspend fun exportGuestsCsv(eventId: String): String
    suspend fun exportAuditCsv(eventId: String): String

    suspend fun setOperator(name: String)
    suspend fun setGate(gateId: String)
    suspend fun setSound(enabled: Boolean)
    suspend fun setVibration(enabled: Boolean)
    suspend fun setLargeFont(enabled: Boolean)
    suspend fun setLanguage(value: String)
    suspend fun setDarkTheme(dark: Boolean)
    suspend fun setExpressMode(enabled: Boolean)
    /** Troca o PIN da equipe; exige o PIN atual válido. */
    suspend fun changeTeamPin(currentPin: String, newPin: String): Boolean
    /** Supervisor restaura o PIN da equipe para o padrão demo. */
    suspend fun resetTeamPin(supervisorPin: String, expectedSupervisorPin: String): Boolean
}
