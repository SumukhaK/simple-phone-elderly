package dev.sumukh.simplephone.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.sumukh.simplephone.core.AlertEvent
import dev.sumukh.simplephone.core.AllowedApp
import dev.sumukh.simplephone.core.CheckInRecord
import dev.sumukh.simplephone.core.Contact
import dev.sumukh.simplephone.core.HealthEvent
import dev.sumukh.simplephone.core.SentMessage
import dev.sumukh.simplephone.core.SetupState
import dev.sumukh.simplephone.core.SosSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** DataStore Preferences store with JSON strings for local collections. */
class LocalStore(
    private val dataStore: DataStore<Preferences>,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    val contacts: Flow<List<Contact>> = dataStore.data.map { decode(it[KEY_CONTACTS]) }

    val allowedApps: Flow<List<AllowedApp>> = dataStore.data.map { decode(it[KEY_ALLOWED_APPS]) }

    val checkIns: Flow<List<CheckInRecord>> = dataStore.data.map { decode(it[KEY_CHECK_INS]) }

    val alertEvents: Flow<List<AlertEvent>> = dataStore.data.map { decode(it[KEY_ALERT_EVENTS]) }

    val healthEvents: Flow<List<HealthEvent>> = dataStore.data.map { decode(it[KEY_HEALTH_EVENTS]) }

    val sentMessages: Flow<List<SentMessage>> = dataStore.data.map { decode(it[KEY_SENT_MESSAGES]) }

    val sosSession: Flow<SosSession?> = dataStore.data.map { prefs -> decodeSingle(prefs[KEY_SOS_SESSION]) }

    val setupState: Flow<SetupState?> = dataStore.data.map { prefs -> decodeSingle(prefs[KEY_SETUP_STATE]) }

    suspend fun updateContacts(transform: (List<Contact>) -> List<Contact>) {
        dataStore.edit { prefs ->
            prefs[KEY_CONTACTS] = json.encodeToString(transform(decode(prefs[KEY_CONTACTS])))
        }
    }

    suspend fun updateAllowedApps(transform: (List<AllowedApp>) -> List<AllowedApp>) {
        dataStore.edit { prefs ->
            prefs[KEY_ALLOWED_APPS] = json.encodeToString(transform(decode(prefs[KEY_ALLOWED_APPS])))
        }
    }

    suspend fun updateCheckIns(transform: (List<CheckInRecord>) -> List<CheckInRecord>) {
        dataStore.edit { prefs ->
            prefs[KEY_CHECK_INS] = json.encodeToString(transform(decode(prefs[KEY_CHECK_INS])))
        }
    }

    suspend fun updateAlertEvents(transform: (List<AlertEvent>) -> List<AlertEvent>) {
        dataStore.edit { prefs ->
            prefs[KEY_ALERT_EVENTS] = json.encodeToString(transform(decode(prefs[KEY_ALERT_EVENTS])))
        }
    }

    suspend fun updateHealthEvents(transform: (List<HealthEvent>) -> List<HealthEvent>) {
        dataStore.edit { prefs ->
            prefs[KEY_HEALTH_EVENTS] = json.encodeToString(transform(decode(prefs[KEY_HEALTH_EVENTS])))
        }
    }

    suspend fun updateSentMessages(transform: (List<SentMessage>) -> List<SentMessage>) {
        dataStore.edit { prefs ->
            prefs[KEY_SENT_MESSAGES] = json.encodeToString(transform(decode(prefs[KEY_SENT_MESSAGES])))
        }
    }

    suspend fun setSosSession(session: SosSession?) {
        dataStore.edit { prefs ->
            if (session == null) {
                prefs.remove(KEY_SOS_SESSION)
            } else {
                prefs[KEY_SOS_SESSION] = json.encodeToString(session)
            }
        }
    }

    suspend fun setSetupState(state: SetupState?) {
        dataStore.edit { prefs ->
            if (state == null) {
                prefs.remove(KEY_SETUP_STATE)
            } else {
                prefs[KEY_SETUP_STATE] = json.encodeToString(state)
            }
        }
    }

    private inline fun <reified T> decode(raw: String?): List<T> =
        if (raw.isNullOrBlank()) {
            emptyList()
        } else {
            runCatching { json.decodeFromString<List<T>>(raw) }.getOrDefault(emptyList())
        }

    private inline fun <reified T> decodeSingle(raw: String?): T? =
        if (raw.isNullOrBlank()) {
            null
        } else {
            runCatching { json.decodeFromString<T>(raw) }.getOrNull()
        }

    companion object {
        private val KEY_CONTACTS = stringPreferencesKey("contacts")
        private val KEY_ALLOWED_APPS = stringPreferencesKey("allowedApps")
        private val KEY_CHECK_INS = stringPreferencesKey("checkIns")
        private val KEY_ALERT_EVENTS = stringPreferencesKey("alertEvents")
        private val KEY_HEALTH_EVENTS = stringPreferencesKey("healthEvents")
        private val KEY_SENT_MESSAGES = stringPreferencesKey("sentMessages")
        private val KEY_SOS_SESSION = stringPreferencesKey("sosSession")
        private val KEY_SETUP_STATE = stringPreferencesKey("setupState")
    }
}
