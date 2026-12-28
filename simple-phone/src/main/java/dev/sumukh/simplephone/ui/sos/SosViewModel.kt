package dev.sumukh.simplephone.ui.sos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.sumukh.simplephone.core.AlertEvent
import dev.sumukh.simplephone.core.AlertKind
import dev.sumukh.simplephone.core.AlertRepository
import dev.sumukh.simplephone.core.Contact
import dev.sumukh.simplephone.core.ContactRepository
import dev.sumukh.simplephone.core.SosPhase
import dev.sumukh.simplephone.core.SosSession
import dev.sumukh.simplephone.core.SosSessionRepository
import dev.sumukh.simplephone.core.SosState
import dev.sumukh.simplephone.core.SosStateMachine
import dev.sumukh.simplephone.di.AppContainer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** State for the SOS countdown and result screens. */
data class SosUiState(
    val state: SosState = SosState.Idle,
    val primaryContact: Contact? = null,
    val emergencyContacts: List<Contact> = emptyList(),
    val resumedFromProcessDeath: Boolean = false,
    val dispatchResult: SosDispatchResult? = null,
    val errorMessage: String? = null,
)

/** User actions on the SOS screen. */
sealed interface SosIntent {
    data object Start : SosIntent

    data object StartTest : SosIntent

    data object Cancel : SosIntent

    data object Retry : SosIntent

    data object Done : SosIntent
}

/** Runs the 5-second SOS countdown, dispatches via the orchestrator and resumes after process death. */
class SosViewModel(
    private val orchestrator: SosOrchestrator,
    private val contactRepository: ContactRepository,
    private val sosSessionRepository: SosSessionRepository,
    private val alertRepository: AlertRepository,
    private val clock: () -> Long = System::currentTimeMillis,
    private val tickDelayMs: Long = 1_000L,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SosUiState())
    val uiState: StateFlow<SosUiState> = _uiState.asStateFlow()
    private var countdownJob: Job? = null
    private var startedAt: Long = 0L

    init {
        viewModelScope.launch {
            val contacts = contactRepository.contacts.first()
            val primary = contacts.firstOrNull { it.isEmergency } ?: contacts.firstOrNull()
            _uiState.value =
                _uiState.value.copy(
                    primaryContact = primary,
                    emergencyContacts = contacts.filter { it.isEmergency },
                )
            val session = sosSessionRepository.session.first()
            if (session != null && (session.phase == SosPhase.COUNTDOWN || session.phase == SosPhase.DISPATCHING)) {
                _uiState.value =
                    _uiState.value.copy(
                        state = SosState.Countdown(secondsRemaining = session.secondsRemaining, testMode = session.testMode),
                        resumedFromProcessDeath = true,
                    )
            } else if (session != null) {
                sosSessionRepository.set(null)
            }
        }
    }

    fun onIntent(intent: SosIntent) {
        when (intent) {
            SosIntent.Start -> start(testMode = false)
            SosIntent.StartTest -> start(testMode = true)
            SosIntent.Cancel -> cancel()
            SosIntent.Retry -> start(testMode = SosStateMachine.isTestMode(_uiState.value.state))
            SosIntent.Done -> done()
        }
    }

    private fun start(testMode: Boolean) {
        countdownJob?.cancel()
        startedAt = clock()
        _uiState.value =
            _uiState.value.copy(
                state = SosStateMachine.start(testMode = testMode),
                resumedFromProcessDeath = false,
                dispatchResult = null,
                errorMessage = null,
            )
        persist(SosPhase.COUNTDOWN, SosStateMachine.COUNTDOWN_SECONDS, testMode)
        countdownJob = viewModelScope.launch { runCountdown(testMode) }
    }

    private suspend fun runCountdown(testMode: Boolean) {
        var current = _uiState.value.state
        while (current is SosState.Countdown && current.secondsRemaining > 0) {
            delay(tickDelayMs)
            val latest = _uiState.value.state
            if (latest !is SosState.Countdown) return
            val ticked = SosStateMachine.tick(latest)
            _uiState.value = _uiState.value.copy(state = ticked)
            persist(SosPhase.COUNTDOWN, (ticked as SosState.Countdown).secondsRemaining, testMode)
            current = ticked
        }
        if (current is SosState.Countdown && current.secondsRemaining == 0) {
            dispatch(testMode)
        }
    }

    private suspend fun dispatch(testMode: Boolean) {
        val primary = _uiState.value.primaryContact
        val inProgressState =
            if (primary != null) {
                SosStateMachine.onCallStarted(primary, testMode)
            } else {
                SosStateMachine.onSmsSent(emptyList(), locationIncluded = false, testMode = testMode)
            }
        _uiState.value = _uiState.value.copy(state = inProgressState)
        persist(SosPhase.DISPATCHING, 0, testMode)
        val result = orchestrator.dispatch(testMode)
        _uiState.value =
            _uiState.value.copy(
                state = SosStateMachine.onCompleted(result.primaryContact != null, result.smsContacts.isNotEmpty(), testMode),
                dispatchResult = result,
            )
        persist(SosPhase.COMPLETED, 0, testMode)
        alertRepository.add(
            AlertEvent(
                at = clock(),
                kind = if (testMode) AlertKind.TEST else AlertKind.SOS,
                delivered = result.callSucceeded || result.smsSucceeded,
            ),
        )
    }

    private fun cancel() {
        countdownJob?.cancel()
        _uiState.value =
            _uiState.value.copy(
                state = SosStateMachine.cancel(_uiState.value.state),
                resumedFromProcessDeath = false,
            )
        viewModelScope.launch { sosSessionRepository.set(null) }
    }

    private fun done() {
        countdownJob?.cancel()
        _uiState.value =
            SosUiState(
                primaryContact = _uiState.value.primaryContact,
                emergencyContacts = _uiState.value.emergencyContacts,
            )
        viewModelScope.launch { sosSessionRepository.set(null) }
    }

    private fun persist(
        phase: SosPhase,
        secondsRemaining: Int,
        testMode: Boolean,
    ) {
        viewModelScope.launch {
            sosSessionRepository.set(
                SosSession(
                    startedAt = startedAt,
                    phase = phase,
                    secondsRemaining = secondsRemaining,
                    testMode = testMode,
                ),
            )
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    SosViewModel(
                        orchestrator =
                            SosOrchestrator(
                                contactRepository = container.contactRepository,
                                callGateway = container.callGateway,
                                smsGateway = container.smsGateway,
                                locationGateway = container.locationGateway,
                            ),
                        contactRepository = container.contactRepository,
                        sosSessionRepository = container.sosSessionRepository,
                        alertRepository = container.alertRepository,
                    )
                }
            }
    }
}
