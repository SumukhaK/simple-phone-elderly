package dev.sumukh.simplephone.ui.checkin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.sumukh.simplephone.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** State for the manual I'm OK check-in screen. */
data class CheckInUiState(
    val checkingIn: Boolean = false,
    val result: ManualCheckInResult? = null,
    val errorMessage: String? = null,
)

/** User actions on the check-in screen. */
sealed interface CheckInIntent {
    data object CheckIn : CheckInIntent

    data object Done : CheckInIntent
}

/** Runs the manual check-in use case and exposes confirmation state. */
class CheckInViewModel(
    private val useCase: ManualCheckInUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(CheckInUiState())
    val uiState: StateFlow<CheckInUiState> = _uiState.asStateFlow()

    fun onIntent(intent: CheckInIntent) {
        when (intent) {
            CheckInIntent.CheckIn -> checkIn()
            CheckInIntent.Done -> _uiState.value = CheckInUiState()
        }
    }

    private fun checkIn() {
        if (_uiState.value.checkingIn) return
        _uiState.value = _uiState.value.copy(checkingIn = true, errorMessage = null)
        viewModelScope.launch {
            val result = useCase.run()
            _uiState.value = CheckInUiState(checkingIn = false, result = result)
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    CheckInViewModel(
                        useCase =
                            ManualCheckInUseCase(
                                engine = container.engineGateway,
                                checkInRepository = container.checkInRepository,
                            ),
                    )
                }
            }
    }
}
