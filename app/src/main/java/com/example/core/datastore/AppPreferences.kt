package com.example.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.hisabDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "daily_hisab_prefs"
)

data class UserPrefsState(
    val languageCode: String = "en",
    val themeMode: String = "LIGHT",
    val currencyCode: String = "PKR",
    val onboardingCompleted: Boolean = false,
    val pinEnabled: Boolean = false,
    val pinHash: String? = null,
    val userName: String = "",
    val lastBackupTimestamp: Long = 0L,
    val dailyAutomationEnabled: Boolean = true
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val THEME = stringPreferencesKey("theme_mode")
        val CURRENCY = stringPreferencesKey("currency_code")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_completed")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val USER_NAME = stringPreferencesKey("user_name")
        val LAST_BACKUP = longPreferencesKey("last_backup_ts")
        val DAILY_AUTOMATION = booleanPreferencesKey("daily_automation_enabled")
    }

    val prefsFlow: Flow<UserPrefsState> = context.hisabDataStore.data.map { prefs ->
        UserPrefsState(
            languageCode = prefs[Keys.LANGUAGE] ?: "en",
            themeMode = prefs[Keys.THEME] ?: "LIGHT",
            currencyCode = prefs[Keys.CURRENCY] ?: "PKR",
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            pinEnabled = prefs[Keys.PIN_ENABLED] ?: false,
            pinHash = prefs[Keys.PIN_HASH],
            userName = prefs[Keys.USER_NAME] ?: "",
            lastBackupTimestamp = prefs[Keys.LAST_BACKUP] ?: 0L,
            dailyAutomationEnabled = prefs[Keys.DAILY_AUTOMATION] ?: true
        )
    }

    suspend fun setLanguage(code: String) {
        context.hisabDataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun setThemeMode(mode: String) {
        context.hisabDataStore.edit { it[Keys.THEME] = mode }
    }

    suspend fun setCurrencyCode(code: String) {
        context.hisabDataStore.edit { it[Keys.CURRENCY] = code }
    }

    suspend fun setUserName(name: String) {
        context.hisabDataStore.edit { it[Keys.USER_NAME] = name.trim() }
    }

    suspend fun completeOnboarding(name: String, languageCode: String, currencyCode: String) {
        context.hisabDataStore.edit {
            it[Keys.ONBOARDING_DONE] = true
            it[Keys.USER_NAME] = name.trim()
            it[Keys.LANGUAGE] = languageCode
            it[Keys.CURRENCY] = currencyCode
        }
    }

    suspend fun setPin(pin: String) {
        val hashed = hashPin(pin)
        context.hisabDataStore.edit {
            it[Keys.PIN_HASH] = hashed
            it[Keys.PIN_ENABLED] = true
        }
    }

    suspend fun disablePin() {
        context.hisabDataStore.edit {
            it[Keys.PIN_ENABLED] = false
            it.remove(Keys.PIN_HASH)
        }
    }

    fun verifyPin(enteredPin: String, storedHash: String?): Boolean {
        if (storedHash.isNullOrEmpty()) return false
        return hashPin(enteredPin) == storedHash
    }

    suspend fun updateLastBackupTimestamp(timestamp: Long) {
        context.hisabDataStore.edit { it[Keys.LAST_BACKUP] = timestamp }
    }

    suspend fun setDailyAutomationEnabled(enabled: Boolean) {
        context.hisabDataStore.edit { it[Keys.DAILY_AUTOMATION] = enabled }
    }

    suspend fun clearAllPreferences() {
        context.hisabDataStore.edit { it.clear() }
    }

    private fun hashPin(pin: String): String {
        val salted = "daily_hisab_pin_v1::$pin"
        val digest = MessageDigest.getInstance("SHA-256").digest(salted.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
