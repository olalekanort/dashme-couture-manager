package com.example.data.preferences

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
import java.security.SecureRandom
import android.util.Base64

private val Context.dashmeDataStore: DataStore<Preferences> by preferencesDataStore(name = "dashme_prefs")

data class SecurityAndUiPreferences(
    val pinEnabled: Boolean = false,
    val hasPinConfigured: Boolean = false,
    val themeMode: String = "SYSTEM",
    val notificationsEnabled: Boolean = true,
    val lastBackupAt: Long = 0L
)

class AppPreferences(private val context: Context) {
    private object Keys {
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
    }

    val preferencesFlow: Flow<SecurityAndUiPreferences> = context.dashmeDataStore.data.map { prefs ->
        SecurityAndUiPreferences(
            pinEnabled = prefs[Keys.PIN_ENABLED] ?: false,
            hasPinConfigured = !prefs[Keys.PIN_HASH].isNullOrBlank(),
            themeMode = prefs[Keys.THEME_MODE] ?: "SYSTEM",
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            lastBackupAt = prefs[Keys.LAST_BACKUP_AT] ?: 0L
        )
    }

    suspend fun setPin(pin: String) {
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val salt = Base64.encodeToString(saltBytes, Base64.NO_WRAP)
        val hash = hashPin(pin, salt)
        context.dashmeDataStore.edit { prefs ->
            prefs[Keys.PIN_SALT] = salt
            prefs[Keys.PIN_HASH] = hash
            prefs[Keys.PIN_ENABLED] = true
        }
    }

    suspend fun setPinEnabled(enabled: Boolean) {
        context.dashmeDataStore.edit { prefs ->
            prefs[Keys.PIN_ENABLED] = enabled
        }
    }

    suspend fun clearPin() {
        context.dashmeDataStore.edit { prefs ->
            prefs[Keys.PIN_ENABLED] = false
            prefs.remove(Keys.PIN_HASH)
            prefs.remove(Keys.PIN_SALT)
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        var result = false
        context.dashmeDataStore.edit { prefs ->
            val salt = prefs[Keys.PIN_SALT]
            val expectedHash = prefs[Keys.PIN_HASH]
            if (!salt.isNullOrBlank() && !expectedHash.isNullOrBlank()) {
                result = hashPin(pin, salt) == expectedHash
            }
        }
        return result
    }

    suspend fun setThemeMode(mode: String) {
        context.dashmeDataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dashmeDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setLastBackupAt(timestamp: Long) {
        context.dashmeDataStore.edit { it[Keys.LAST_BACKUP_AT] = timestamp }
    }

    private fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }
}
