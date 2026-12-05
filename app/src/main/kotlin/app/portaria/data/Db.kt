package app.portaria.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [GuestEntity::class, ScanRecordEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class PortariaDatabase : RoomDatabase() {
    abstract fun guestDao(): GuestDao
    abstract fun scanRecordDao(): ScanRecordDao
}
