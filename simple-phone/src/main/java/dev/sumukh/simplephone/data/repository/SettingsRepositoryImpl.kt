package dev.sumukh.simplephone.data.repository

import dev.sumukh.simplephone.core.CaregiverSettings
import dev.sumukh.simplephone.core.PinHash
import dev.sumukh.simplephone.core.SettingsRepository
import dev.sumukh.simplephone.data.local.SettingsStore
import kotlinx.coroutines.flow.Flow

class SettingsRepositoryImpl(
    private val store: SettingsStore,
) : SettingsRepository {
    override val settings: Flow<CaregiverSettings> = store.settings

    override val pinHash: Flow<PinHash?> = store.pinHash

    override val caregiverLockoutUntil: Flow<Long> = store.caregiverLockoutUntil

    override val lastForceStopNoticeAt: Flow<Long> = store.lastForceStopNoticeAt

    override suspend fun updateSettings(transform: (CaregiverSettings) -> CaregiverSettings) {
        store.updateSettings(transform)
    }

    override suspend fun setPinHash(hash: PinHash?) {
        store.setPinHash(hash)
    }

    override suspend fun setCaregiverLockoutUntil(until: Long) {
        store.setCaregiverLockoutUntil(until)
    }

    override suspend fun setLastForceStopNoticeAt(at: Long) {
        store.setLastForceStopNoticeAt(at)
    }
}
