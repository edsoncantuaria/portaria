package app.portaria.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface GuestDao {
    @Query("SELECT * FROM guests WHERE eventId = :eventId ORDER BY name COLLATE NOCASE ASC")
    fun observeByEvent(eventId: String): Flow<List<GuestEntity>>

    @Query("SELECT * FROM guests WHERE eventId = :eventId ORDER BY name COLLATE NOCASE ASC")
    suspend fun listByEvent(eventId: String): List<GuestEntity>

    @Query("SELECT * FROM guests WHERE ticketId = :ticketId LIMIT 1")
    suspend fun getByTicket(ticketId: String): GuestEntity?

    @Query("SELECT * FROM guests WHERE ticketId = :ticketId LIMIT 1")
    fun observeByTicket(ticketId: String): Flow<GuestEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(guests: List<GuestEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(guest: GuestEntity)

    @Query("SELECT COUNT(*) FROM guests WHERE eventId = :eventId")
    fun observeCount(eventId: String): Flow<Int>
}

@Dao
interface ScanRecordDao {
    @Query("SELECT * FROM scan_records WHERE eventId = :eventId ORDER BY timestampEpochMs ASC, id ASC")
    fun observeByEvent(eventId: String): Flow<List<ScanRecordEntity>>

    @Query("SELECT * FROM scan_records WHERE eventId = :eventId ORDER BY timestampEpochMs ASC, id ASC")
    suspend fun listByEvent(eventId: String): List<ScanRecordEntity>

    @Query("SELECT * FROM scan_records WHERE ticketId = :ticketId ORDER BY timestampEpochMs DESC, id DESC")
    fun observeByTicket(ticketId: String): Flow<List<ScanRecordEntity>>

    @Query("SELECT * FROM scan_records WHERE ticketId = :ticketId ORDER BY timestampEpochMs ASC, id ASC")
    suspend fun listByTicket(ticketId: String): List<ScanRecordEntity>

    @Query("SELECT * FROM scan_records WHERE syncStatus = 'PENDING' ORDER BY timestampEpochMs ASC, id ASC LIMIT :limit")
    suspend fun pending(limit: Int): List<ScanRecordEntity>

    @Query("SELECT COUNT(*) FROM scan_records WHERE syncStatus = 'PENDING'")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM scan_records WHERE syncStatus = 'PENDING'")
    suspend fun pendingCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(record: ScanRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(records: List<ScanRecordEntity>)

    @Query("UPDATE scan_records SET syncStatus = :status, note = :note WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String, note: String?)

    @Transaction
    suspend fun applySyncResult(updated: List<ScanRecordEntity>) {
        for (record in updated) {
            updateSyncStatus(record.id, record.syncStatus, record.note)
        }
    }
}

@Dao
interface EventDao {
    @Query("SELECT * FROM events ORDER BY closed ASC, startsAtEpochMs DESC")
    fun observeAll(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE eventId = :eventId LIMIT 1")
    suspend fun getById(eventId: String): EventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(event: EventEntity)

    @Query("UPDATE events SET closed = :closed WHERE eventId = :eventId")
    suspend fun setClosed(eventId: String, closed: Boolean)
}
