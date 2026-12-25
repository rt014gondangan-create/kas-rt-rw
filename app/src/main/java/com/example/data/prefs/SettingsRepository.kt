package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "kas_rt_settings")

data class AppSettings(
    val rtName: String = "RT 014 / RW 004 Dusun Gondangan",
    val treasurerName: String = "Siti Rahmawati",
    val treasurerEmail: String = "bendahara@kasrt.id",
    val defaultIuranAmount: Long = 5_000L,
    val defaultLoanInterestPercent: Double = 1.0, // flat % per month
    val isPengurusMode: Boolean = false,
    val simulateOfflineMode: Boolean = false,
    val lastSyncMillis: Long = 0L,
    val pinHash: String = sha256("1234"),
    val passwordHash: String = sha256("rt014kas")
)

fun sha256(input: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
}

class SettingsRepository(private val context: Context) {
    private object Keys {
        val RT_NAME = stringPreferencesKey("rt_name")
        val TREASURER_NAME = stringPreferencesKey("treasurer_name")
        val TREASURER_EMAIL = stringPreferencesKey("treasurer_email")
        val DEFAULT_IURAN = longPreferencesKey("default_iuran")
        val DEFAULT_INTEREST = doublePreferencesKey("default_interest")
        val IS_PENGURUS = booleanPreferencesKey("is_pengurus")
        val SIMULATE_OFFLINE = booleanPreferencesKey("simulate_offline")
        val LAST_SYNC = longPreferencesKey("last_sync")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PASSWORD_HASH = stringPreferencesKey("password_hash")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            rtName = prefs[Keys.RT_NAME] ?: "RT 014 / RW 004 Dusun Gondangan",
            treasurerName = prefs[Keys.TREASURER_NAME] ?: "Siti Rahmawati",
            treasurerEmail = prefs[Keys.TREASURER_EMAIL] ?: "bendahara@kasrt.id",
            defaultIuranAmount = prefs[Keys.DEFAULT_IURAN] ?: 5_000L,
            defaultLoanInterestPercent = prefs[Keys.DEFAULT_INTEREST] ?: 1.0,
            isPengurusMode = prefs[Keys.IS_PENGURUS] ?: false,
            simulateOfflineMode = prefs[Keys.SIMULATE_OFFLINE] ?: false,
            lastSyncMillis = prefs[Keys.LAST_SYNC] ?: 0L,
            pinHash = prefs[Keys.PIN_HASH] ?: sha256("1234"),
            passwordHash = prefs[Keys.PASSWORD_HASH] ?: sha256("rt014kas")
        )
    }

    suspend fun setPengurusMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.IS_PENGURUS] = enabled }
    }

    suspend fun setSimulateOffline(offline: Boolean) {
        context.dataStore.edit { it[Keys.SIMULATE_OFFLINE] = offline }
    }

    suspend fun setLastSync(millis: Long) {
        context.dataStore.edit { it[Keys.LAST_SYNC] = millis }
    }

    suspend fun updateProfileAndDefaults(
        rtName: String,
        treasurerName: String,
        treasurerEmail: String,
        defaultIuranAmount: Long,
        defaultLoanInterestPercent: Double
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.RT_NAME] = rtName.trim()
            prefs[Keys.TREASURER_NAME] = treasurerName.trim()
            prefs[Keys.TREASURER_EMAIL] = treasurerEmail.trim()
            prefs[Keys.DEFAULT_IURAN] = defaultIuranAmount.coerceAtLeast(0L)
            prefs[Keys.DEFAULT_INTEREST] = defaultLoanInterestPercent.coerceIn(0.0, 20.0)
        }
    }

    suspend fun updatePin(newPin: String) {
        context.dataStore.edit { it[Keys.PIN_HASH] = sha256(newPin) }
    }

    suspend fun updatePassword(newPassword: String) {
        context.dataStore.edit { it[Keys.PASSWORD_HASH] = sha256(newPassword) }
    }
}
