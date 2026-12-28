package dev.sumukh.simplephone.ui.caregiver

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.sumukh.simplephone.core.AppPermission
import dev.sumukh.simplephone.core.EngineGateway
import dev.sumukh.simplephone.core.Pbkdf2PinHasher
import dev.sumukh.simplephone.core.PermissionGateway
import dev.sumukh.simplephone.core.PinHasher
import dev.sumukh.simplephone.core.ProtectionStateMapper
import dev.sumukh.simplephone.core.SettingsRepository
import dev.sumukh.simplephone.core.SetupValidator
import dev.sumukh.simplephone.di.AppContainer
import dev.sumukh.simplephone.ui.home.HomeUiState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One permission row in the caregiver checklist. */
data class PermissionCheckItem(
    val permission: AppPermission,
    val granted: Boolean,
)

/** State for the caregiver PIN gate and caregiver home. */
data class CaregiverUiState(
    val locked: Boolean = true,
    val pinEntry: String = "",
    val failedAttempts: Int = 0,
    val lockoutRemainingSeconds: Int = 0,
    val errorMessage: String? = null,
    val health: HomeUiState = HomeUiState(),
    val permissions: List<PermissionCheckItem> = emptyList(),
    val showStopConfirmation: Boolean = false,
    val stopCompleted: Boolean = false,
)

/** User actions in the caregiver area. */
sealed interface CaregiverIntent {
    data class Digit(
        val digit: Char,
    ) : CaregiverIntent

    data object Backspace : CaregiverIntent

    data object SubmitPin : CaregiverIntent

    data object Lock : CaregiverIntent

    data object Activity : CaregiverIntent

    data object RefreshHealth : CaregiverIntent

    data class FixPermission(
        val permission: AppPermission,
    ) : CaregiverIntent

    data object RequestStopCheckIn : CaregiverIntent

    data object ConfirmStopCheckIn : CaregiverIntent

    data object CancelStopCheckIn : CaregiverIntent
}

/** PIN gate, lockout, auto-lock, health details, permission checklist and stop check-in. */
class CaregiverViewModel(
    private val settingsRepository: SettingsRepository,
    private val pinHasher: PinHasher,
    private val engine: EngineGateway,
    private val permissionGateway: PermissionGateway,
    private val clock: () -> Long = System::currentTimeMillis,
    private val tickDelayMs: Long = 1_000L,
    private val lockoutDurationMs: Long = LOCKOUT_DURATION_MS,
    private val autoLockTimeoutMs: Long = AUTO_LOCK_TIMEOUT_MS,
    private val verifyDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    private val _uiState = MutableStateFlow(CaregiverUiState())
    val uiState: StateFlow<CaregiverUiState> = _uiState.asStateFlow()
    private var lastActivityAt: Long = clock()
    private var lockoutJob: Job? = null
    private var autoLockJob: Job? = null

    init {
        refreshHealth()
        refreshPermissions()
        viewModelScope.launch {
            val lockoutUntil = settingsRepository.caregiverLockoutUntil.first()
            val remainingMs = lockoutUntil - clock()
            if (remainingMs > 0) {
                val seconds = ((remainingMs + 999) / 1000).toInt()
                _uiState.value =
                    _uiState.value.copy(
                        lockoutRemainingSeconds = seconds,
                        errorMessage = "Too many attempts. Try again in $seconds s.",
                    )
                startLockoutCountdown(seconds)
            }
        }
    }

    fun onIntent(intent: CaregiverIntent) {
        when (intent) {
            is CaregiverIntent.Digit -> appendDigit(intent.digit)
            CaregiverIntent.Backspace -> backspace()
            CaregiverIntent.SubmitPin -> submitPin()
            CaregiverIntent.Lock -> lock()
            CaregiverIntent.Activity -> recordActivity()
            CaregiverIntent.RefreshHealth -> {
                refreshHealth()
                refreshPermissions()
            }
            is CaregiverIntent.FixPermission -> {
                permissionGateway.openSettings(intent.permission)
                refreshPermissions()
            }
            CaregiverIntent.RequestStopCheckIn -> _uiState.value = _uiState.value.copy(showStopConfirmation = true)
            CaregiverIntent.ConfirmStopCheckIn -> confirmStopCheckIn()
            CaregiverIntent.CancelStopCheckIn -> _uiState.value = _uiState.value.copy(showStopConfirmation = false)
        }
    }

    private fun appendDigit(digit: Char) {
        val state = _uiState.value
        val canAppend =
            state.locked &&
                state.lockoutRemainingSeconds == 0 &&
                state.pinEntry.length < MAX_PIN_LENGTH &&
                digit.isDigit()
        if (canAppend) {
            _uiState.value = state.copy(pinEntry = state.pinEntry + digit, errorMessage = null)
        }
    }

    private fun backspace() {
        val state = _uiState.value
        if (state.locked && state.pinEntry.isNotEmpty()) {
            _uiState.value = state.copy(pinEntry = state.pinEntry.dropLast(1), errorMessage = null)
        }
    }

    private fun submitPin() {
        val state = _uiState.value
        if (!state.locked || state.lockoutRemainingSeconds > 0) return
        if (!SetupValidator.validatePin(state.pinEntry).isValid) {
            _uiState.value = state.copy(errorMessage = "PIN must be 4-6 digits")
            return
        }
        viewModelScope.launch {
            val hash = settingsRepository.pinHash.first()
            val verified = hash != null && withContext(verifyDispatcher) { pinHasher.verify(state.pinEntry, hash) }
            when {
                hash == null ->
                    _uiState.value = _uiState.value.copy(pinEntry = "", errorMessage = "No caregiver PIN is set")
                verified -> unlock()
                else -> handleWrongPin()
            }
        }
    }

    private fun unlock() {
        lastActivityAt = clock()
        _uiState.value =
            _uiState.value.copy(
                locked = false,
                pinEntry = "",
                failedAttempts = 0,
                lockoutRemainingSeconds = 0,
                errorMessage = null,
            )
        viewModelScope.launch { settingsRepository.setCaregiverLockoutUntil(0L) }
        refreshHealth()
        refreshPermissions()
        scheduleAutoLock()
    }

    private fun handleWrongPin() {
        val attempts = _uiState.value.failedAttempts + 1
        if (attempts >= MAX_FAILED_ATTEMPTS) {
            val until = clock() + lockoutDurationMs
            val seconds = (lockoutDurationMs / 1000).toInt()
            viewModelScope.launch { settingsRepository.setCaregiverLockoutUntil(until) }
            _uiState.value =
                _uiState.value.copy(
                    pinEntry = "",
                    failedAttempts = 0,
                    lockoutRemainingSeconds = seconds,
                    errorMessage = "Too many attempts. Try again in $seconds s.",
                )
            startLockoutCountdown(seconds)
        } else {
            _uiState.value =
                _uiState.value.copy(
                    pinEntry = "",
                    failedAttempts = attempts,
                    errorMessage = "Wrong PIN. ${MAX_FAILED_ATTEMPTS - attempts} attempts left.",
                )
        }
    }

    private fun lock() {
        autoLockJob?.cancel()
        _uiState.value = _uiState.value.copy(locked = true, pinEntry = "", errorMessage = null)
    }

    private fun recordActivity() {
        lastActivityAt = clock()
        if (!_uiState.value.locked) {
            scheduleAutoLock()
        }
    }

    private fun confirmStopCheckIn() {
        engine.stop()
        _uiState.value = _uiState.value.copy(showStopConfirmation = false, stopCompleted = true)
        refreshHealth()
    }

    private fun startLockoutCountdown(seconds: Int) {
        lockoutJob?.cancel()
        lockoutJob =
            viewModelScope.launch {
                var remaining = seconds
                while (remaining > 0) {
                    delay(tickDelayMs)
                    remaining -= 1
                    _uiState.value =
                        _uiState.value.copy(
                            lockoutRemainingSeconds = remaining,
                            errorMessage = if (remaining > 0) "Too many attempts. Try again in $remaining s." else null,
                        )
                }
                settingsRepository.setCaregiverLockoutUntil(0L)
            }
    }

    private fun scheduleAutoLock() {
        autoLockJob?.cancel()
        autoLockJob =
            viewModelScope.launch {
                delay(autoLockTimeoutMs)
                val state = _uiState.value
                if (!state.locked && clock() - lastActivityAt >= autoLockTimeoutMs) {
                    lock()
                }
            }
    }

    private fun refreshHealth() {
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
                _uiState.value.copy(
                    health =
                        HomeUiState(
                            state = snapshot.state,
                            statusCopy = ProtectionStateMapper.statusCopy(snapshot.state),
                            reasons = ProtectionStateMapper.mapReasons(snapshot.reasons),
                            lastCheckInAt = snapshot.lastCheckInAt,
                            nextExpectedAt = snapshot.nextExpectedAt,
                            foregroundServiceRunning = snapshot.foregroundServiceRunning,
                            loading = false,
                        ),
                )
        }
    }

    private fun refreshPermissions() {
        _uiState.value =
            _uiState.value.copy(
                permissions =
                    AppPermission.entries.map { permission ->
                        PermissionCheckItem(permission = permission, granted = permissionGateway.isGranted(permission))
                    },
            )
    }

    override fun onCleared() {
        lockoutJob?.cancel()
        autoLockJob?.cancel()
        super.onCleared()
    }

    companion object {
        const val MAX_FAILED_ATTEMPTS = 3
        const val LOCKOUT_DURATION_MS = 30_000L
        const val AUTO_LOCK_TIMEOUT_MS = 120_000L
        private const val MAX_PIN_LENGTH = 6
        private const val DEFAULT_INTERVAL_MS = 3_600_000L

        fun factory(container: AppContainer): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    CaregiverViewModel(
                        settingsRepository = container.settingsRepository,
                        pinHasher = Pbkdf2PinHasher(),
                        engine = container.engineGateway,
                        permissionGateway = container.permissionGateway,
                    )
                }
            }
    }
}
