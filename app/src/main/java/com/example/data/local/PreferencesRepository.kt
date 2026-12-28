package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.TurboSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.apexDataStore: DataStore<Preferences> by preferencesDataStore(name = "apexgpu_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val TURBO_ENABLED = booleanPreferencesKey("turbo_enabled")
        val PREFER_MAX_REFRESH = booleanPreferencesKey("prefer_max_refresh")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val SUSTAINED_PERF = booleanPreferencesKey("sustained_perf")
        val AUTO_DND = booleanPreferencesKey("auto_dnd")
        val GPU_RENDERER = stringPreferencesKey("cached_gpu_renderer")
        val GPU_VENDOR = stringPreferencesKey("cached_gpu_vendor")
        val GPU_VERSION = stringPreferencesKey("cached_gpu_version")
    }

    val turboSettings: Flow<TurboSettings> = context.apexDataStore.data.map { prefs ->
        TurboSettings(
            isTurboEnabled = prefs[Keys.TURBO_ENABLED] ?: false,
            preferMaxRefreshRate = prefs[Keys.PREFER_MAX_REFRESH] ?: true,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            enableSustainedPerf = prefs[Keys.SUSTAINED_PERF] ?: true,
            autoDndOnLaunch = prefs[Keys.AUTO_DND] ?: false,
        )
    }

    val cachedGpuInfo: Flow<Triple<String, String, String>> = context.apexDataStore.data.map { prefs ->
        Triple(
            prefs[Keys.GPU_RENDERER] ?: "",
            prefs[Keys.GPU_VENDOR] ?: "",
            prefs[Keys.GPU_VERSION] ?: "",
        )
    }

    suspend fun updateTurboSettings(transform: (TurboSettings) -> TurboSettings) {
        context.apexDataStore.edit { prefs ->
            val current = TurboSettings(
                isTurboEnabled = prefs[Keys.TURBO_ENABLED] ?: false,
                preferMaxRefreshRate = prefs[Keys.PREFER_MAX_REFRESH] ?: true,
                keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
                enableSustainedPerf = prefs[Keys.SUSTAINED_PERF] ?: true,
                autoDndOnLaunch = prefs[Keys.AUTO_DND] ?: false,
            )
            val updated = transform(current)
            prefs[Keys.TURBO_ENABLED] = updated.isTurboEnabled
            prefs[Keys.PREFER_MAX_REFRESH] = updated.preferMaxRefreshRate
            prefs[Keys.KEEP_SCREEN_ON] = updated.keepScreenOn
            prefs[Keys.SUSTAINED_PERF] = updated.enableSustainedPerf
            prefs[Keys.AUTO_DND] = updated.autoDndOnLaunch
        }
    }

    suspend fun saveGpuInfo(renderer: String, vendor: String, version: String) {
        if (renderer.isBlank()) return
        context.apexDataStore.edit { prefs ->
            prefs[Keys.GPU_RENDERER] = renderer
            prefs[Keys.GPU_VENDOR] = vendor
            prefs[Keys.GPU_VERSION] = version
        }
    }
}
