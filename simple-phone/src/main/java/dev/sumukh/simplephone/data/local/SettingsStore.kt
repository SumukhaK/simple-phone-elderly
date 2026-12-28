package dev.sumukh.simplephone.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.sumukh.simplephone.core.CaregiverSettings
import dev.sumukh.simplephone.core.PinHash
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** DataStore Preferences store for caregiver settings and PIN material. */
class SettingsStore(
    private val dataStore: DataStore<Preferences>,
) {
    val settings: Flow<CaregiverSettings> = dataStore.data.map { it.toSettings() }

    val pinHash: Flow<PinHash?> =
        dataStore.data.map { prefs ->
            val salt = prefs[KEY_PIN_SALT] ?: return@map null
            val hash = prefs[KEY_PIN_HASH] ?: return@map null
            val iterations = prefs[KEY_PIN_ITERATIONS] ?: return@map null
            PinHash(
                saltBase64 = salt,
                hashBase64 = hash,
                iterations = iterations,
                keyLength = prefs[KEY_PIN_KEY_LENGTH] ?: DEFAULT_KEY_LENGTH,
            )
        }

    val caregiverLockoutUntil: Flow<Long> = dataStore.data.map { it[KEY_LOCKOUT_UNTIL] ?: 0L }

    val lastForceStopNoticeAt: Flow<Long> = dataStore.data.map { it[KEY_LAST_FORCE_STOP_NOTICE] ?: 0L }

    suspend fun updateSettings(transform: (CaregiverSettings) -> CaregiverSettings) {
        dataStore.edit { prefs ->
            val updated = transform(prefs.toSettings())
            prefs[KEY_LANGUAGE_TAG] = updated.languageTag
            prefs[KEY_FONT_SCALE] = updated.fontScale
            prefs[KEY_EMERGENCY_NUMBER] = updated.emergencyNumber
            prefs.putNullable(KEY_OBSERVER_URL, updated.observerUrl)
            prefs[KEY_ALERT_SMS_ENABLED] = updated.caregiverAlertSmsEnabled
            prefs.putNullable(KEY_CAREGIVER_PHONE, updated.caregiverPhoneNumber)
            prefs[KEY_ALERT_COOLDOWN_MINUTES] = updated.alertCooldownMinutes
            prefs[KEY_SETUP_COMPLETED] = updated.setupCompleted
        }
    }

    suspend fun setPinHash(hash: PinHash?) {
        dataStore.edit { prefs ->
            if (hash == null) {
                prefs.remove(KEY_PIN_SALT)
                prefs.remove(KEY_PIN_HASH)
                prefs.remove(KEY_PIN_ITERATIONS)
                prefs.remove(KEY_PIN_KEY_LENGTH)
            } else {
                prefs[KEY_PIN_SALT] = hash.saltBase64
                prefs[KEY_PIN_HASH] = hash.hashBase64
                prefs[KEY_PIN_ITERATIONS] = hash.iterations
                prefs[KEY_PIN_KEY_LENGTH] = hash.keyLength
            }
        }
    }

    suspend fun setCaregiverLockoutUntil(until: Long) {
        dataStore.edit { prefs -> prefs[KEY_LOCKOUT_UNTIL] = until }
    }

    suspend fun setLastForceStopNoticeAt(at: Long) {
        dataStore.edit { prefs -> prefs[KEY_LAST_FORCE_STOP_NOTICE] = at }
    }

    private fun Preferences.toSettings(): CaregiverSettings =
        CaregiverSettings(
            languageTag = this[KEY_LANGUAGE_TAG] ?: DEFAULT_LANGUAGE_TAG,
            fontScale = this[KEY_FONT_SCALE] ?: DEFAULT_FONT_SCALE,
            emergencyNumber = this[KEY_EMERGENCY_NUMBER] ?: DEFAULT_EMERGENCY_NUMBER,
            observerUrl = this[KEY_OBSERVER_URL],
            caregiverAlertSmsEnabled = this[KEY_ALERT_SMS_ENABLED] ?: false,
            caregiverPhoneNumber = this[KEY_CAREGIVER_PHONE],
            alertCooldownMinutes = this[KEY_ALERT_COOLDOWN_MINUTES] ?: DEFAULT_COOLDOWN_MINUTES,
            setupCompleted = this[KEY_SETUP_COMPLETED] ?: false,
        )

    private fun androidx.datastore.preferences.core.MutablePreferences.putNullable(
        key: Preferences.Key<String>,
        value: String?,
    ) {
        if (value == null) remove(key) else this[key] = value
    }

    companion object {
        private const val DEFAULT_LANGUAGE_TAG = "en"
        private const val DEFAULT_FONT_SCALE = 1.0f
        private const val DEFAULT_EMERGENCY_NUMBER = "112"
        private const val DEFAULT_COOLDOWN_MINUTES = 60
        private const val DEFAULT_KEY_LENGTH = 256

        private val KEY_LANGUAGE_TAG = stringPreferencesKey("languageTag")
        private val KEY_FONT_SCALE = floatPreferencesKey("fontScale")
        private val KEY_EMERGENCY_NUMBER = stringPreferencesKey("emergencyNumber")
        private val KEY_OBSERVER_URL = stringPreferencesKey("observerUrl")
        private val KEY_ALERT_SMS_ENABLED = booleanPreferencesKey("caregiverAlertSmsEnabled")
        private val KEY_CAREGIVER_PHONE = stringPreferencesKey("caregiverPhoneNumber")
        private val KEY_ALERT_COOLDOWN_MINUTES = intPreferencesKey("alertCooldownMinutes")
        private val KEY_SETUP_COMPLETED = booleanPreferencesKey("setupCompleted")
        private val KEY_PIN_SALT = stringPreferencesKey("pinSalt")
        private val KEY_PIN_HASH = stringPreferencesKey("pinHash")
        private val KEY_PIN_ITERATIONS = intPreferencesKey("pinIterations")
        private val KEY_PIN_KEY_LENGTH = intPreferencesKey("pinKeyLength")
        private val KEY_LOCKOUT_UNTIL = longPreferencesKey("caregiverLockoutUntil")
        private val KEY_LAST_FORCE_STOP_NOTICE = longPreferencesKey("lastForceStopNoticeAt")
    }
}
