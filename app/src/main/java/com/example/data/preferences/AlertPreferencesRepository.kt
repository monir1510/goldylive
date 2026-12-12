package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.SyncErrorKind
import com.example.domain.model.SyncFailure
import com.example.ui.theme.GoldThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.alertDataStore: DataStore<Preferences> by preferencesDataStore(name = "sonardor_prefs")

data class AlertPreferences(
    val notifyOnPriceUp: Boolean = true,
    val notifyOnPriceDown: Boolean = true,
    val minMovementThresholdBdt: Long = 0L,
    val checkIntervalMinutes: Long = 15L,
    val themeMode: GoldThemeMode = GoldThemeMode.DARK,
    val lastSyncMillis: Long = 0L,
    val lastSyncError: String? = null,
    /** Kind of [lastSyncError]; null when the last sync succeeded. */
    val lastSyncErrorKind: SyncErrorKind? = null
) {
    val lastSyncFailure: SyncFailure?
        get() = lastSyncError?.let { SyncFailure(lastSyncErrorKind ?: SyncErrorKind.classify(it), it) }
}

class AlertPreferencesRepository(private val context: Context) {

    private object Keys {
        val NOTIFY_ON_UP = booleanPreferencesKey("notify_on_up")
        val NOTIFY_ON_DOWN = booleanPreferencesKey("notify_on_down")
        val MIN_THRESHOLD_BDT = longPreferencesKey("min_threshold_bdt")
        val CHECK_INTERVAL_MIN = longPreferencesKey("check_interval_min")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LAST_SYNC_MILLIS = longPreferencesKey("last_sync_millis")
        val LAST_SYNC_ERROR = stringPreferencesKey("last_sync_error")
        val LAST_SYNC_ERROR_KIND = stringPreferencesKey("last_sync_error_kind")
    }

    val preferences: Flow<AlertPreferences> = context.alertDataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME_MODE] ?: GoldThemeMode.DARK.name
        val theme = GoldThemeMode.entries.firstOrNull { it.name == themeName } ?: GoldThemeMode.DARK
        AlertPreferences(
            notifyOnPriceUp = prefs[Keys.NOTIFY_ON_UP] ?: true,
            notifyOnPriceDown = prefs[Keys.NOTIFY_ON_DOWN] ?: true,
            minMovementThresholdBdt = prefs[Keys.MIN_THRESHOLD_BDT] ?: 0L,
            checkIntervalMinutes = prefs[Keys.CHECK_INTERVAL_MIN] ?: 15L,
            themeMode = theme,
            lastSyncMillis = prefs[Keys.LAST_SYNC_MILLIS] ?: 0L,
            lastSyncError = prefs[Keys.LAST_SYNC_ERROR]?.takeIf { it.isNotBlank() },
            // Missing for errors saved by older versions: lastSyncFailure then classifies the text.
            lastSyncErrorKind = prefs[Keys.LAST_SYNC_ERROR_KIND]?.let { k -> SyncErrorKind.entries.firstOrNull { it.name == k } }
        )
    }

    suspend fun getOnce(): AlertPreferences = preferences.first()

    suspend fun setNotifyOnPriceUp(enabled: Boolean) {
        context.alertDataStore.edit { it[Keys.NOTIFY_ON_UP] = enabled }
    }

    suspend fun setNotifyOnPriceDown(enabled: Boolean) {
        context.alertDataStore.edit { it[Keys.NOTIFY_ON_DOWN] = enabled }
    }

    suspend fun setMinMovementThreshold(bdt: Long) {
        context.alertDataStore.edit { it[Keys.MIN_THRESHOLD_BDT] = bdt }
    }

    suspend fun setCheckIntervalMinutes(minutes: Long) {
        context.alertDataStore.edit { it[Keys.CHECK_INTERVAL_MIN] = minutes.coerceAtLeast(15L) }
    }

    suspend fun setThemeMode(mode: GoldThemeMode) {
        context.alertDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun recordSyncSuccess(timestampMillis: Long) {
        context.alertDataStore.edit {
            it[Keys.LAST_SYNC_MILLIS] = timestampMillis
            it.remove(Keys.LAST_SYNC_ERROR)
            it.remove(Keys.LAST_SYNC_ERROR_KIND)
        }
    }

    suspend fun recordSyncError(message: String, kind: SyncErrorKind) {
        context.alertDataStore.edit {
            it[Keys.LAST_SYNC_ERROR] = message
            it[Keys.LAST_SYNC_ERROR_KIND] = kind.name
        }
    }
}
