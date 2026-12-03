package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppPreferences
import com.example.model.ScanSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.sysPulseDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "syspulse_preferences"
)

class PreferencesRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val AUTO_SCAN_ON_LAUNCH = booleanPreferencesKey("auto_scan_on_launch")
        val MIN_FREE_STORAGE_GB = intPreferencesKey("min_free_storage_gb")
        val FLAG_LEGACY_TARGET_SDK = booleanPreferencesKey("flag_legacy_target_sdk")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val SCAN_HISTORY_JSON = stringPreferencesKey("scan_history_json")
    }

    val preferencesFlow: Flow<AppPreferences> = context.sysPulseDataStore.data.map { prefs ->
        AppPreferences(
            autoScanOnLaunch = prefs[Keys.AUTO_SCAN_ON_LAUNCH] ?: true,
            minFreeStorageGb = prefs[Keys.MIN_FREE_STORAGE_GB] ?: 2,
            flagLegacyTargetSdk = prefs[Keys.FLAG_LEGACY_TARGET_SDK] ?: true,
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: false
        )
    }

    val scanHistoryFlow: Flow<List<ScanSnapshot>> = context.sysPulseDataStore.data.map { prefs ->
        val raw = prefs[Keys.SCAN_HISTORY_JSON] ?: return@map emptyList()
        try {
            json.decodeFromString<List<ScanSnapshot>>(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun updatePreferences(preferences: AppPreferences) {
        context.sysPulseDataStore.edit { prefs ->
            prefs[Keys.AUTO_SCAN_ON_LAUNCH] = preferences.autoScanOnLaunch
            prefs[Keys.MIN_FREE_STORAGE_GB] = preferences.minFreeStorageGb
            prefs[Keys.FLAG_LEGACY_TARGET_SDK] = preferences.flagLegacyTargetSdk
            prefs[Keys.USE_DYNAMIC_COLOR] = preferences.useDynamicColor
        }
    }

    suspend fun appendSnapshot(snapshot: ScanSnapshot) {
        context.sysPulseDataStore.edit { prefs ->
            val current = try {
                prefs[Keys.SCAN_HISTORY_JSON]?.let {
                    json.decodeFromString<List<ScanSnapshot>>(it)
                } ?: emptyList()
            } catch (_: Exception) {
                emptyList()
            }
            val updated = (listOf(snapshot) + current).take(20)
            prefs[Keys.SCAN_HISTORY_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun clearHistory() {
        context.sysPulseDataStore.edit { prefs ->
            prefs.remove(Keys.SCAN_HISTORY_JSON)
        }
    }
}
