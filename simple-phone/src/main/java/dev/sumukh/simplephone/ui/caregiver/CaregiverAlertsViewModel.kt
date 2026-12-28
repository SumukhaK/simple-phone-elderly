package dev.sumukh.simplephone.ui.caregiver

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.sumukh.simplephone.core.EngineGateway
import dev.sumukh.simplephone.core.SettingsRepository
import dev.sumukh.simplephone.core.SetupValidator
import dev.sumukh.simplephone.data.platform.AlertDispatcher
import dev.sumukh.simplephone.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Result of a caregiver test alert attempt. */
enum class TestAlertStatus {
    SENT,
    FAILED,
}

/** State for the caregiver alerts settings screen. */
data class CaregiverAlertsUiState(
    val observerUrl: String = "",
    val smsEnabled: Boolean = false,
    val caregiverPhoneNumber: String = "",
    val cooldownMinutes: String = "60",
    val errorMessage: String? = null,
    val saved: Boolean = false,
    val testAlertStatus: TestAlertStatus? = null,
    val loading: Boolean = true,
)

/** User actions on the caregiver alerts settings screen. */
sealed interface CaregiverAlertsIntent {
    data class UpdateObserverUrl(
        val url: String,
    ) : CaregiverAlertsIntent

    data class UpdateSmsEnabled(
        val enabled: Boolean,
    ) : CaregiverAlertsIntent

    data class UpdateCaregiverPhoneNumber(
        val phoneNumber: String,
    ) : CaregiverAlertsIntent

    data class UpdateCooldownMinutes(
        val minutes: String,
    ) : CaregiverAlertsIntent

    data object Save : CaregiverAlertsIntent

    data object SendTestAlert : CaregiverAlertsIntent
}

/** Edits observer URL, caregiver SMS, cooldown and sends test alerts. */
class CaregiverAlertsViewModel(
    private val settingsRepository: SettingsRepository,
    private val engine: EngineGateway,
    private val alertDispatcher: AlertDispatcher,
) : ViewModel() {
    private val _uiState = MutableStateFlow(CaregiverAlertsUiState())
    val uiState: StateFlow<CaregiverAlertsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            _uiState.value =
                _uiState.value.copy(
                    observerUrl = settings.observerUrl.orEmpty(),
                    smsEnabled = settings.caregiverAlertSmsEnabled,
                    caregiverPhoneNumber = settings.caregiverPhoneNumber.orEmpty(),
                    cooldownMinutes = settings.alertCooldownMinutes.toString(),
                    loading = false,
                )
        }
    }

    fun onIntent(intent: CaregiverAlertsIntent) {
        when (intent) {
            is CaregiverAlertsIntent.UpdateObserverUrl ->
                _uiState.value = _uiState.value.copy(observerUrl = intent.url, errorMessage = null, saved = false)
            is CaregiverAlertsIntent.UpdateSmsEnabled ->
                _uiState.value = _uiState.value.copy(smsEnabled = intent.enabled, errorMessage = null, saved = false)
            is CaregiverAlertsIntent.UpdateCaregiverPhoneNumber ->
                _uiState.value =
                    _uiState.value.copy(caregiverPhoneNumber = intent.phoneNumber, errorMessage = null, saved = false)
            is CaregiverAlertsIntent.UpdateCooldownMinutes ->
                _uiState.value =
                    _uiState.value.copy(
                        cooldownMinutes = intent.minutes.filter { it.isDigit() }.take(4),
                        errorMessage = null,
                        saved = false,
                    )
            CaregiverAlertsIntent.Save -> save()
            CaregiverAlertsIntent.SendTestAlert -> sendTestAlert()
        }
    }

    private fun save() {
        val state = _uiState.value
        val urlValidation = SetupValidator.validateObserverUrl(state.observerUrl)
        val cooldown = state.cooldownMinutes.toIntOrNull() ?: -1
        val phone = state.caregiverPhoneNumber.trim()
        val error =
            when {
                !urlValidation.isValid -> urlValidation.errors.joinToString("\n")
                cooldown < 0 -> "Cooldown must be a whole number of minutes"
                state.smsEnabled && phone.isEmpty() -> "Enter a caregiver phone number when SMS alerts are on"
                else -> null
            }
        if (error != null) {
            _uiState.value = state.copy(errorMessage = error, saved = false)
            return
        }
        viewModelScope.launch {
            val url = state.observerUrl.trim().ifBlank { null }
            settingsRepository.updateSettings {
                it.copy(
                    observerUrl = url,
                    caregiverAlertSmsEnabled = state.smsEnabled,
                    caregiverPhoneNumber = phone.ifBlank { null },
                    alertCooldownMinutes = cooldown,
                )
            }
            if (url != null) engine.setObserverBaseUrl(url)
            _uiState.value = _uiState.value.copy(errorMessage = null, saved = true)
        }
    }

    private fun sendTestAlert() {
        viewModelScope.launch {
            val result = alertDispatcher.sendTestAlert()
            _uiState.value =
                _uiState.value.copy(
                    errorMessage = null,
                    testAlertStatus = if (result.delivered) TestAlertStatus.SENT else TestAlertStatus.FAILED,
                )
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    CaregiverAlertsViewModel(
                        settingsRepository = container.settingsRepository,
                        engine = container.engineGateway,
                        alertDispatcher = container.alertDispatcher,
                    )
                }
            }
    }
}
