package app.portaria.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "portaria_settings")

data class SessionSettings(
    val operatorName: String = "",
    val gateId: String = "GATE-A",
    val eventId: String = "EVT-DEMO-2026",
    val loggedIn: Boolean = false,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val largeFont: Boolean = false,
    val language: String = "pt",
    val supervisorPin: String = "1357",
    val lastSyncEpochMs: Long = 0L,
    val lastSyncError: String? = null,
    val clockSkewMinutes: Long = 0L,
    // Catraca: tema escuro é o padrão da entrada noturna; claro é opcional.
    val darkTheme: Boolean = true,
    // Modo Expresso: válido libera com flash compacto, sem carimbo cheio.
    val expressMode: Boolean = false,
    // Hash do PIN da equipe quando trocado nos Ajustes; vazio = PIN demo.
    val teamPinHash: String = "",
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val OPERATOR = stringPreferencesKey("operator")
        val GATE = stringPreferencesKey("gate")
        val EVENT = stringPreferencesKey("event")
        val LOGGED_IN = booleanPreferencesKey("logged_in")
        val SOUND = booleanPreferencesKey("sound")
        val VIBRATION = booleanPreferencesKey("vibration")
        val LARGE_FONT = booleanPreferencesKey("large_font")
        val LANGUAGE = stringPreferencesKey("language")
        val SUPERVISOR_PIN = stringPreferencesKey("supervisor_pin")
        val LAST_SYNC = longPreferencesKey("last_sync")
        val LAST_SYNC_ERROR = stringPreferencesKey("last_sync_error")
        val CLOCK_SKEW_MIN = longPreferencesKey("clock_skew_min")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val EXPRESS_MODE = booleanPreferencesKey("express_mode")
        val TEAM_PIN_HASH = stringPreferencesKey("team_pin_hash")
    }

    val flow: Flow<SessionSettings> = context.dataStore.data.map { p ->
        SessionSettings(
            operatorName = p[Keys.OPERATOR] ?: "",
            gateId = p[Keys.GATE] ?: "GATE-A",
            eventId = p[Keys.EVENT] ?: "EVT-DEMO-2026",
            loggedIn = p[Keys.LOGGED_IN] ?: false,
            soundEnabled = p[Keys.SOUND] ?: true,
            vibrationEnabled = p[Keys.VIBRATION] ?: true,
            largeFont = p[Keys.LARGE_FONT] ?: false,
            language = p[Keys.LANGUAGE] ?: "pt",
            supervisorPin = p[Keys.SUPERVISOR_PIN] ?: "1357",
            lastSyncEpochMs = p[Keys.LAST_SYNC] ?: 0L,
            lastSyncError = p[Keys.LAST_SYNC_ERROR],
            clockSkewMinutes = p[Keys.CLOCK_SKEW_MIN] ?: 0L,
            darkTheme = p[Keys.DARK_THEME] ?: true,
            expressMode = p[Keys.EXPRESS_MODE] ?: false,
            teamPinHash = p[Keys.TEAM_PIN_HASH] ?: "",
        )
    }

    suspend fun setLoggedIn(loggedIn: Boolean) { context.dataStore.edit { it[Keys.LOGGED_IN] = loggedIn } }
    suspend fun setOperator(name: String) { context.dataStore.edit { it[Keys.OPERATOR] = name } }
    suspend fun setGate(gateId: String) { context.dataStore.edit { it[Keys.GATE] = gateId } }
    suspend fun setEvent(eventId: String) { context.dataStore.edit { it[Keys.EVENT] = eventId } }
    suspend fun setSound(enabled: Boolean) { context.dataStore.edit { it[Keys.SOUND] = enabled } }
    suspend fun setVibration(enabled: Boolean) { context.dataStore.edit { it[Keys.VIBRATION] = enabled } }
    suspend fun setLargeFont(enabled: Boolean) { context.dataStore.edit { it[Keys.LARGE_FONT] = enabled } }
    suspend fun setLanguage(value: String) { context.dataStore.edit { it[Keys.LANGUAGE] = value } }
    suspend fun setSupervisorPin(pin: String) { context.dataStore.edit { it[Keys.SUPERVISOR_PIN] = pin } }
    suspend fun setDarkTheme(dark: Boolean) { context.dataStore.edit { it[Keys.DARK_THEME] = dark } }
    suspend fun setExpressMode(enabled: Boolean) { context.dataStore.edit { it[Keys.EXPRESS_MODE] = enabled } }
    suspend fun setTeamPinHash(hash: String) { context.dataStore.edit { it[Keys.TEAM_PIN_HASH] = hash } }
    suspend fun setSyncResult(epochMs: Long, error: String?, skewMinutes: Long) {
        context.dataStore.edit {
            it[Keys.LAST_SYNC] = epochMs
            if (error == null) it.remove(Keys.LAST_SYNC_ERROR) else it[Keys.LAST_SYNC_ERROR] = error
            it[Keys.CLOCK_SKEW_MIN] = skewMinutes
        }
    }
    suspend fun clearSession() {
        context.dataStore.edit {
            it[Keys.LOGGED_IN] = false
            it[Keys.OPERATOR] = ""
        }
    }
}
