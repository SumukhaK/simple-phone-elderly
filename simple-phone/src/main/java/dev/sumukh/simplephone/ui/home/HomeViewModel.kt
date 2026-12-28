package dev.sumukh.simplephone.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.sumukh.simplephone.core.EngineGateway
import dev.sumukh.simplephone.core.FixAction
import dev.sumukh.simplephone.core.HealthListenerCallback
import dev.sumukh.simplephone.core.ProtectionStateMapper
import dev.sumukh.simplephone.core.SettingsRepository
import dev.sumukh.simplephone.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Loads the truthful protection state and exposes Home/Health details state. */
class HomeViewModel(
    private val engine: EngineGateway,
    private val settingsRepository: SettingsRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val listener =
        HealthListenerCallback { _, _, _, _ ->
            refresh()
        }

    init {
        engine.addHealthListener(listener)
        refresh()
    }

    fun onIntent(intent: HomeIntent) {
        when (intent) {
            HomeIntent.Refresh -> refresh()
            HomeIntent.CheckAgain -> {
                engine.wakeNow("check_again")
                refresh()
            }
            is HomeIntent.Fix -> handleFix(intent.action)
        }
    }

    fun refresh() {
        viewModelScope.launch {
            val health = engine.health()
            val reasons = engine.reasons()
            val lastCheckInAt = engine.lastCheckinAt().takeIf { it > 0L }
            val snapshot =
                ProtectionStateMapper.map(
                    health = health,
                    reasons = reasons,
                    lastCheckInAt = lastCheckInAt,
                    nextExpectedAt = lastCheckInAt?.plus(DEFAULT_INTERVAL_MS),
                    foregroundServiceRunning = engine.isForegroundServiceRunning(),
                    observedAt = clock(),
                )
            _uiState.value =
                HomeUiState(
                    state = snapshot.state,
                    statusCopy = ProtectionStateMapper.statusCopy(snapshot.state),
                    reasons = ProtectionStateMapper.mapReasons(snapshot.reasons),
                    lastCheckInAt = snapshot.lastCheckInAt,
                    nextExpectedAt = snapshot.nextExpectedAt,
                    foregroundServiceRunning = snapshot.foregroundServiceRunning,
                    loading = false,
                )
        }
    }

    private fun handleFix(action: FixAction) {
        if (action == FixAction.CHECK_AGAIN) {
            onIntent(HomeIntent.CheckAgain)
        }
    }

    override fun onCleared() {
        engine.removeHealthListener(listener)
        super.onCleared()
    }

    companion object {
        private const val DEFAULT_INTERVAL_MS = 3_600_000L

        fun factory(container: AppContainer): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    HomeViewModel(
                        engine = container.engineGateway,
                        settingsRepository = container.settingsRepository,
                    )
                }
            }
    }
}
