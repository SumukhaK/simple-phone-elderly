package dev.sumukh.simplephone.ui.setup

import dev.sumukh.simplephone.core.AllowedAppRepository
import dev.sumukh.simplephone.core.ContactUseCases
import dev.sumukh.simplephone.core.EngineGateway
import dev.sumukh.simplephone.core.PinHasher
import dev.sumukh.simplephone.core.ProtectionSnapshot
import dev.sumukh.simplephone.core.ProtectionState
import dev.sumukh.simplephone.core.ProtectionStateMapper
import dev.sumukh.simplephone.core.SettingsRepository
import dev.sumukh.simplephone.core.SetupStep
import dev.sumukh.simplephone.core.SetupValidator
import dev.sumukh.simplephone.ui.home.HomeUiState

/** Validates and persists one setup step, and builds the final health snapshot. */
internal class SetupStepValidator(
    private val settingsRepository: SettingsRepository,
    private val contactUseCases: ContactUseCases,
    private val allowedAppRepository: AllowedAppRepository,
    private val pinHasher: PinHasher,
    private val engine: EngineGateway,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    suspend fun validateAndPersist(
        state: SetupUiState,
        onHealth: (HomeUiState) -> Unit,
    ): String? =
        when (state.step) {
            SetupStep.WELCOME -> null
            SetupStep.LANGUAGE -> validateLanguage(state)
            SetupStep.PERMISSIONS -> null
            SetupStep.CONTACTS -> validateContacts(state)
            SetupStep.APPS -> validateApps(state)
            SetupStep.PIN -> validatePin(state)
            SetupStep.CHECK_IN -> validateCheckIn(state)
            SetupStep.VERIFY -> validateVerify(state, onHealth)
            SetupStep.DONE -> null
        }

    suspend fun refreshHealth(): ProtectionSnapshot {
        val health = engine.health()
        val reasons = engine.reasons()
        val lastCheckInAt = engine.lastCheckinAt().takeIf { it > 0L }
        return ProtectionStateMapper.map(
            health = health,
            reasons = reasons,
            lastCheckInAt = lastCheckInAt,
            nextExpectedAt = lastCheckInAt?.plus(DEFAULT_INTERVAL_MS),
            foregroundServiceRunning = engine.isForegroundServiceRunning(),
            observedAt = clock(),
        )
    }

    fun toHomeUiState(snapshot: ProtectionSnapshot): HomeUiState =
        HomeUiState(
            state = snapshot.state,
            statusCopy = ProtectionStateMapper.statusCopy(snapshot.state),
            reasons = ProtectionStateMapper.mapReasons(snapshot.reasons),
            lastCheckInAt = snapshot.lastCheckInAt,
            nextExpectedAt = snapshot.nextExpectedAt,
            foregroundServiceRunning = snapshot.foregroundServiceRunning,
            loading = false,
        )

    private suspend fun validateLanguage(state: SetupUiState): String? {
        val validation = SetupValidator.validateLanguageTag(state.languageTag)
        if (validation.isValid) {
            settingsRepository.updateSettings { it.copy(languageTag = state.languageTag) }
        }
        return validation.errors.takeIf { !validation.isValid }?.joinToString("\n")
    }

    private suspend fun validateContacts(state: SetupUiState): String? {
        val validation = SetupValidator.validateContacts(state.contacts)
        if (validation.isValid) {
            contactUseCases.replaceAll(state.contacts)
        }
        return validation.errors.takeIf { !validation.isValid }?.joinToString("\n")
    }

    private suspend fun validateApps(state: SetupUiState): String? {
        val validation = SetupValidator.validateAllowedApps(state.allowedApps)
        if (validation.isValid) {
            allowedAppRepository.replaceAll(state.allowedApps)
        }
        return validation.errors.takeIf { !validation.isValid }?.joinToString("\n")
    }

    private suspend fun validatePin(state: SetupUiState): String? {
        val validation = SetupValidator.validatePin(state.pin)
        val error =
            when {
                !validation.isValid -> validation.errors.joinToString("\n")
                state.pin != state.pinConfirm -> "PINs do not match"
                else -> null
            }
        if (error == null) {
            settingsRepository.setPinHash(pinHasher.hash(state.pin))
        }
        return error
    }

    private suspend fun validateCheckIn(state: SetupUiState): String? {
        val numberValidation = SetupValidator.validateEmergencyNumber(state.emergencyNumber)
        val urlValidation = SetupValidator.validateObserverUrl(state.observerUrl)
        val error =
            when {
                !numberValidation.isValid -> numberValidation.errors.joinToString("\n")
                !urlValidation.isValid -> urlValidation.errors.joinToString("\n")
                else -> null
            }
        if (error == null) {
            val url = state.observerUrl.trim().ifBlank { null }
            settingsRepository.updateSettings {
                it.copy(emergencyNumber = state.emergencyNumber.trim(), observerUrl = url)
            }
            if (url != null) engine.setObserverBaseUrl(url)
            engine.start()
        }
        return error
    }

    private suspend fun validateVerify(
        state: SetupUiState,
        onHealth: (HomeUiState) -> Unit,
    ): String? {
        val snapshot = refreshHealth()
        onHealth(toHomeUiState(snapshot))
        val needsAcknowledgement = snapshot.state != ProtectionState.PROTECTED && !state.degradedAcknowledged
        return if (needsAcknowledgement) "Please acknowledge the protection state to continue." else null
    }

    companion object {
        private const val DEFAULT_INTERVAL_MS = 3_600_000L
    }
}
