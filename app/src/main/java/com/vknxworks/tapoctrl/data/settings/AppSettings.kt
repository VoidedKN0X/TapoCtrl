package com.vknxworks.tapoctrl.data.settings

import android.content.Context
import androidx.annotation.StringRes
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vknxworks.tapoctrl.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.io.File
import java.io.IOException

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "tapoctrl")

/** How long TapoCtrl can be in the background before the app lock asks again (-1: only after a restart). */
enum class LockTimeout(@StringRes val label: Int, val millis: Long) {
    IMMEDIATELY(R.string.lock_again_immediately, 0L),
    MINUTE_1(R.string.lock_again_1m, 60_000L),
    MINUTES_5(R.string.lock_again_5m, 5 * 60_000L),
    MINUTES_15(R.string.lock_again_15m, 15 * 60_000L),
    HOUR_1(R.string.lock_again_1h, 60 * 60_000L),
    RESTART(R.string.lock_again_restart, -1L),
}

data class AppSettings(
    /** Devices as a two-column grid (true) or a list. */
    val grid: Boolean = true,
    /** Electricity price per kWh as typed ("0.28"); blank means no cost estimate. */
    val tariff: String = "",
    /** Currency shown with the cost, such as "€" or "CHF". */
    val currency: String = "€",
    val lockTimeout: LockTimeout = LockTimeout.IMMEDIATELY,
    val hideScreenshots: Boolean = false,
    val hideRecents: Boolean = false,
    /** The last range typed under "Scan a network range" (such as "192.168.0.0/24"); blank when none. */
    val scanRange: String = "",
) {
    /** The tariff as a number, or null when it's blank or not a number. */
    val tariffPerKwh: Double? get() = tariff.replace(',', '.').toDoubleOrNull()?.takeIf { it >= 0 && it < 1000 }
}

class SettingsRepository(private val context: Context, scope: CoroutineScope) {
    private object K {
        val grid = booleanPreferencesKey("grid")
        val tariff = stringPreferencesKey("tariff")
        val currency = stringPreferencesKey("currency")
        val lockTimeout = stringPreferencesKey("lock_timeout")
        val hideScreenshots = booleanPreferencesKey("hide_screenshots")
        val hideRecents = booleanPreferencesKey("hide_recents")
        val scanRange = stringPreferencesKey("scan_range")
    }

    /** The settings file. While it can't be read, the standard settings count, and the app hides itself. */
    val safe = SafePrefs(context.appDataStore, File(context.filesDir, "datastore/tapoctrl.preferences_pb")) {
        it[K.hideScreenshots] = true
        it[K.hideRecents] = true
    }

    private val prefs: Flow<Preferences> = safe.dataOrCautious

    val settings: StateFlow<AppSettings> = prefs
        .map { it.toSettings() }
        .stateIn(scope, SharingStarted.Eagerly, safe.cautious.toSettings())

    /** The user's own settings, once they were read; null while they can't be. For whatever leaves the app, such as a settings file. */
    suspend fun known(): AppSettings? = prefs.first().takeIf { it !== safe.cautious }?.toSettings()

    private fun Preferences.toSettings() = AppSettings(
        grid = this[K.grid] ?: true,
        tariff = (this[K.tariff] ?: "").take(12),
        currency = (this[K.currency] ?: "€").take(6),
        lockTimeout = enumOr(this[K.lockTimeout], LockTimeout.IMMEDIATELY),
        hideScreenshots = this[K.hideScreenshots] ?: false,
        hideRecents = this[K.hideRecents] ?: false,
        scanRange = (this[K.scanRange] ?: "").take(24),
    )

    /** Saves a change. False when that isn't possible: then nothing changed. */
    suspend fun update(transform: (AppSettings) -> AppSettings): Boolean {
        try {
            safe.edit { p ->
                val s = transform(p.toSettings())
                p[K.grid] = s.grid
                p[K.tariff] = s.tariff
                p[K.currency] = s.currency
                p[K.lockTimeout] = s.lockTimeout.name
                p[K.hideScreenshots] = s.hideScreenshots
                p[K.hideRecents] = s.hideRecents
                p[K.scanRange] = s.scanRange.take(24)
            }
            return true
        } catch (_: IOException) {
            // The settings stay as they were.
            return false
        }
    }
}

private inline fun <reified E : Enum<E>> enumOr(name: String?, default: E): E =
    name?.let { n -> enumValues<E>().firstOrNull { it.name == n } } ?: default
