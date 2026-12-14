package app.portaria

import android.app.Application
import androidx.room.Room
import app.portaria.data.MIGRATION_1_2
import app.portaria.data.PortariaDatabase
import app.portaria.data.PortariaRepository
import app.portaria.data.SettingsStore
import app.portaria.data.SimulatedRemote

class PortariaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

class AppContainer(app: Application) {
    val settings = SettingsStore(app)
    val remote = SimulatedRemote()
    val db: PortariaDatabase = Room.databaseBuilder(app, PortariaDatabase::class.java, "portaria.db")
        .addMigrations(MIGRATION_1_2)
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()
    val repository = PortariaRepository(db, remote, settings)
}
