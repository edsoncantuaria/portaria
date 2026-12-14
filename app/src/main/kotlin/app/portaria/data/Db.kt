package app.portaria.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [GuestEntity::class, ScanRecordEntity::class, EventEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class PortariaDatabase : RoomDatabase() {
    abstract fun guestDao(): GuestDao
    abstract fun scanRecordDao(): ScanRecordDao
    abstract fun eventDao(): EventDao
}

/** v2: tabela de eventos (Meus eventos / Novo evento / fechar evento). */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `events` (" +
                "`eventId` TEXT NOT NULL, `name` TEXT NOT NULL, `venue` TEXT NOT NULL, " +
                "`startsAtEpochMs` INTEGER NOT NULL, `windowStartEpochMs` INTEGER NOT NULL, " +
                "`windowEndEpochMs` INTEGER NOT NULL, `keyHex` TEXT NOT NULL, " +
                "`closed` INTEGER NOT NULL, `quotaVip` INTEGER NOT NULL, " +
                "`quotaPista` INTEGER NOT NULL, `quotaStaff` INTEGER NOT NULL, " +
                "`quotaMeia` INTEGER NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, " +
                "PRIMARY KEY(`eventId`))"
        )
    }
}
