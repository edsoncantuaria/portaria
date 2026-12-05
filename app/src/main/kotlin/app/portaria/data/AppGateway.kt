package app.portaria.data

import app.portaria.domain.EventCounters
import app.portaria.domain.Guest
import app.portaria.domain.ManualActionResult
import app.portaria.domain.ScanRecord
import app.portaria.domain.ScanResult
import app.portaria.domain.SyncState
import kotlinx.coroutines.flow.Flow

interface AppGateway {
    val settingsFlow: Flow<SessionSettings>
    fun observePendingCount(): Flow<Int>
    fun observeGuests(eventId: String): Flow<List<Guest>>
    fun observeRecords(eventId: String): Flow<List<ScanRecord>>
    fun observeCounters(eventId: String): Flow<EventCounters>
    suspend fun login(pin: String): DemoLoginResult
    suspend fun scan(rawQr: String, gateId: String, operator: String): ScanResult?
    suspend fun manualCheckIn(ticketId: String, reason: String, gateId: String, operator: String): ManualActionResult
    suspend fun undoEntry(ticketId: String, reason: String, supervisorPin: String, expectedSupervisorPin: String, gateId: String, operator: String): ManualActionResult
    suspend fun syncNow(): SyncState
    suspend fun exportGuestsCsv(eventId: String): String
    suspend fun setOperator(name: String)
    suspend fun setGate(gateId: String)
    suspend fun setSound(enabled: Boolean)
    suspend fun setVibration(enabled: Boolean)
    suspend fun setLargeFont(enabled: Boolean)
    suspend fun setLanguage(value: String)
}
