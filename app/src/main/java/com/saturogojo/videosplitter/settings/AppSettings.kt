package com.saturogojo.videosplitter.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.saturogojo.videosplitter.core.DurationPreset
import com.saturogojo.videosplitter.engine.ExportMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.videoSplitterDataStore by preferencesDataStore(name = "video_splitter_settings")

data class AppSettings(
    val defaultMode: ExportMode = ExportMode.FAST,
    val defaultDurationPreset: DurationPreset = DurationPreset.SECONDS_30,
    val privacyAcknowledged: Boolean = false,
)

/** Small preferences-only store; media bytes and export results never live in DataStore. */
class SettingsStore(context: Context) {
    private val appContext = context.applicationContext

    val settings: Flow<AppSettings> = appContext.videoSplitterDataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map { preferences ->
            AppSettings(
                defaultMode = preferences[DEFAULT_MODE]
                    ?.let { value -> runCatching { ExportMode.valueOf(value) }.getOrNull() }
                    ?: ExportMode.FAST,
                defaultDurationPreset = preferences[DEFAULT_PRESET]
                    ?.let { value -> runCatching { DurationPreset.valueOf(value) }.getOrNull() }
                    ?: DurationPreset.SECONDS_30,
                privacyAcknowledged = preferences[PRIVACY_ACKNOWLEDGED] ?: false,
            )
        }

    suspend fun setDefaultMode(mode: ExportMode) {
        appContext.videoSplitterDataStore.edit { it[DEFAULT_MODE] = mode.name }
    }

    suspend fun setDefaultDurationPreset(preset: DurationPreset) {
        appContext.videoSplitterDataStore.edit { it[DEFAULT_PRESET] = preset.name }
    }

    suspend fun setPrivacyAcknowledged(acknowledged: Boolean) {
        appContext.videoSplitterDataStore.edit { it[PRIVACY_ACKNOWLEDGED] = acknowledged }
    }

    private companion object {
        val DEFAULT_MODE = stringPreferencesKey("default_mode")
        val DEFAULT_PRESET = stringPreferencesKey("default_duration_preset")
        val PRIVACY_ACKNOWLEDGED = booleanPreferencesKey("privacy_acknowledged")
    }
}
