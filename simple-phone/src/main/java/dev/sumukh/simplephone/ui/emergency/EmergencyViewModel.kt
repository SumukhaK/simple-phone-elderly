package dev.sumukh.simplephone.ui.emergency

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.sumukh.simplephone.core.CallGateway
import dev.sumukh.simplephone.core.CallMode
import dev.sumukh.simplephone.core.SettingsRepository
import dev.sumukh.simplephone.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal const val DEFAULT_EMERGENCY_NUMBER = "112"

/** Outcome of an emergency call attempt, mapped to localized text by the UI. */
sealed interface EmergencyCallOutcome {
    data object Called : EmergencyCallOutcome

    data object OpenedDialer : EmergencyCallOutcome

    data class Error(
        val message: String,
    ) : EmergencyCallOutcome
}

/** State for the Emergency confirmation screen. */
data class EmergencyUiState(
    val emergencyNumber: String = DEFAULT_EMERGENCY_NUMBER,
    val showConfirmation: Boolean = false,
    val useDialerFallback: Boolean = false,
    val callOutcome: EmergencyCallOutcome? = null,
)

/** User actions on the Emergency screen. */
sealed interface EmergencyIntent {
    data object RequestCall : EmergencyIntent

    data object ConfirmCall : EmergencyIntent

    data object Cancel : EmergencyIntent

    data object ClearOutcome : EmergencyIntent
}

/** Reads the configured emergency number and places a call only after confirmation. */
class EmergencyViewModel(
    private val settingsRepository: SettingsRepository,
    private val callGateway: CallGateway,
) : ViewModel() {
    private val _uiState =
        MutableStateFlow(
            EmergencyUiState(useDialerFallback = callGateway.callMode() == CallMode.DIALER),
        )
    val uiState: StateFlow<EmergencyUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                val number = settings.emergencyNumber.trim().ifBlank { DEFAULT_EMERGENCY_NUMBER }
                _uiState.value = _uiState.value.copy(emergencyNumber = number)
            }
        }
    }

    fun onIntent(intent: EmergencyIntent) {
        when (intent) {
            EmergencyIntent.RequestCall ->
                _uiState.value =
                    _uiState.value.copy(
                        showConfirmation = true,
                        callOutcome = null,
                    )
            EmergencyIntent.ConfirmCall -> confirmCall()
            EmergencyIntent.Cancel -> _uiState.value = _uiState.value.copy(showConfirmation = false)
            EmergencyIntent.ClearOutcome -> _uiState.value = _uiState.value.copy(callOutcome = null)
        }
    }

    private fun confirmCall() {
        val result = callGateway.call(_uiState.value.emergencyNumber)
        val outcome =
            when {
                !result.succeeded ->
                    EmergencyCallOutcome.Error(result.message.ifBlank { "Unable to call emergency number" })
                result.fallbackUsed -> EmergencyCallOutcome.OpenedDialer
                else -> EmergencyCallOutcome.Called
            }
        _uiState.value = _uiState.value.copy(showConfirmation = false, callOutcome = outcome)
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    EmergencyViewModel(
                        settingsRepository = container.settingsRepository,
                        callGateway = container.callGateway,
                    )
                }
            }
    }
}
