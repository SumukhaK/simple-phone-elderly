package dev.sumukh.simplephone.core

import kotlinx.coroutines.flow.Flow

/** Persisted caregiver settings and PIN material. */
interface SettingsRepository {
    val settings: Flow<CaregiverSettings>
    val pinHash: Flow<PinHash?>
    val caregiverLockoutUntil: Flow<Long>
    val lastForceStopNoticeAt: Flow<Long>

    suspend fun updateSettings(transform: (CaregiverSettings) -> CaregiverSettings)

    suspend fun setPinHash(hash: PinHash?)

    suspend fun setCaregiverLockoutUntil(until: Long)

    suspend fun setLastForceStopNoticeAt(at: Long)
}

/** Favourite and emergency contacts. */
interface ContactRepository {
    val contacts: Flow<List<Contact>>

    suspend fun replaceAll(contacts: List<Contact>)

    suspend fun add(contact: Contact)

    suspend fun remove(id: String)
}

/** Locally stored sent-message history. No SMS inbox is read. */
interface SentMessageRepository {
    val messages: Flow<List<SentMessage>>

    suspend fun add(message: SentMessage)
}

/** Persisted SOS session for process-death resume. */
interface SosSessionRepository {
    val session: Flow<SosSession?>

    suspend fun set(session: SosSession?)
}

/** Persisted setup wizard progress for process-death resume. */
interface SetupStateRepository {
    val state: Flow<SetupState?>

    suspend fun set(state: SetupState?)
}

/** Caregiver-approved apps. */
interface AllowedAppRepository {
    val allowedApps: Flow<List<AllowedApp>>

    suspend fun replaceAll(apps: List<AllowedApp>)
}

/** Local check-in history. */
interface CheckInRepository {
    val checkIns: Flow<List<CheckInRecord>>

    suspend fun add(record: CheckInRecord)

    suspend fun latest(): CheckInRecord?
}

/** Caregiver alert history. */
interface AlertRepository {
    val alerts: Flow<List<AlertEvent>>

    suspend fun add(event: AlertEvent)

    suspend fun latest(): AlertEvent?
}

/** Health observation history. */
interface HealthEventRepository {
    val healthEvents: Flow<List<HealthEvent>>

    suspend fun add(event: HealthEvent)
}
