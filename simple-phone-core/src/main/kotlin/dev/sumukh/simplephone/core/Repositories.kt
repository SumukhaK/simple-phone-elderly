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
