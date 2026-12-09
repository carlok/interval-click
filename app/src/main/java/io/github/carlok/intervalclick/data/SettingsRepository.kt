package io.github.carlok.intervalclick.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore("settings")

/**
 * Settings live in DataStore, which is what makes "the app remembers" true across a reinstall of
 * the process, a reboot and a backup restore. Every read is sanitised: a value written by an older
 * version, or by hand, must never reach the audio engine out of range.
 */
class SettingsRepository(private val context: Context) {

    val settings: Flow<Settings> = context.settingsDataStore.data.map { preferences ->
        Settings(
            intervalSeconds = preferences[INTERVAL] ?: Settings.DEFAULT_INTERVAL_SECONDS,
            pitchHz = preferences[PITCH] ?: Settings.DEFAULT_PITCH_HZ,
            volume = preferences[VOLUME] ?: Settings.DEFAULT_VOLUME,
            doubleClick = preferences[DOUBLE_CLICK] ?: Settings.DEFAULT_DOUBLE_CLICK,
            flashOnClick = preferences[FLASH_ON_CLICK] ?: Settings.DEFAULT_FLASH_ON_CLICK,
            autoStopMinutes = preferences[AUTO_STOP] ?: Settings.DEFAULT_AUTO_STOP_MINUTES,
        ).sanitized()
    }

    suspend fun save(settings: Settings) {
        val safe = settings.sanitized()
        context.settingsDataStore.edit { preferences ->
            preferences[INTERVAL] = safe.intervalSeconds
            preferences[PITCH] = safe.pitchHz
            preferences[VOLUME] = safe.volume
            preferences[DOUBLE_CLICK] = safe.doubleClick
            preferences[FLASH_ON_CLICK] = safe.flashOnClick
            preferences[AUTO_STOP] = safe.autoStopMinutes
        }
    }

    /** "Reset to defaults" is the shipped default object, written through the same path as any edit. */
    suspend fun reset() = save(Settings.DEFAULT)

    private companion object {
        val INTERVAL = intPreferencesKey("interval_seconds")
        val PITCH = floatPreferencesKey("pitch_hz")
        val VOLUME = floatPreferencesKey("volume")
        val DOUBLE_CLICK = booleanPreferencesKey("double_click")
        val FLASH_ON_CLICK = booleanPreferencesKey("flash_on_click")
        val AUTO_STOP = intPreferencesKey("auto_stop_minutes")
    }
}
