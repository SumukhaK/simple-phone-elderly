package dev.sumukh.simplephone.ui.sos

import dev.sumukh.simplephone.core.AlertEvent
import dev.sumukh.simplephone.core.AlertKind
import dev.sumukh.simplephone.core.AlertRepository
import dev.sumukh.simplephone.core.CallGateway
import dev.sumukh.simplephone.core.CallMode
import dev.sumukh.simplephone.core.Contact
import dev.sumukh.simplephone.core.ContactRepository
import dev.sumukh.simplephone.core.LocationGateway
import dev.sumukh.simplephone.core.PlatformActionResult
import dev.sumukh.simplephone.core.SmsGateway
import dev.sumukh.simplephone.core.SmsMode
import dev.sumukh.simplephone.core.SosPhase
import dev.sumukh.simplephone.core.SosSession
import dev.sumukh.simplephone.core.SosSessionRepository
import dev.sumukh.simplephone.core.SosState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SosViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    private class FakeContactRepository(
        initial: List<Contact>,
    ) : ContactRepository {
        private val state = MutableStateFlow(initial)
        override val contacts: Flow<List<Contact>> = state

        override suspend fun replaceAll(contacts: List<Contact>) {
            state.value = contacts
        }

        override suspend fun add(contact: Contact) {
            state.value = state.value.filterNot { it.id == contact.id } + contact
        }

        override suspend fun remove(id: String) {
            state.value = state.value.filterNot { it.id == id }
        }
    }

    private class FakeCallGateway : CallGateway {
        val calledNumbers = mutableListOf<String>()

        override fun call(phoneNumber: String): PlatformActionResult {
            calledNumbers.add(phoneNumber)
            return PlatformActionResult(succeeded = true)
        }

        override fun callMode(): CallMode = CallMode.DIRECT_CALL
    }

    private class FakeSmsGateway : SmsGateway {
        val sent = mutableListOf<Pair<String, String>>()

        override fun send(
            phoneNumber: String,
            message: String,
        ): PlatformActionResult {
            sent.add(phoneNumber to message)
            return PlatformActionResult(succeeded = true)
        }

        override fun smsMode(): SmsMode = SmsMode.DIRECT_SEND
    }

    private class FakeLocationGateway : LocationGateway {
        override suspend fun currentLocation(): String? = "12.97,77.59"
    }

    private class FakeSosSessionRepository(
        initial: SosSession? = null,
    ) : SosSessionRepository {
        private val state = MutableStateFlow(initial)
        override val session: Flow<SosSession?> = state

        override suspend fun set(session: SosSession?) {
            state.value = session
        }

        fun current(): SosSession? = state.value
    }

    private class FakeAlertRepository : AlertRepository {
        private val state = MutableStateFlow<List<AlertEvent>>(emptyList())
        override val alerts: Flow<List<AlertEvent>> = state

        override suspend fun add(event: AlertEvent) {
            state.value = state.value + event
        }

        override suspend fun latest(): AlertEvent? = state.value.maxByOrNull { it.at }

        fun current(): List<AlertEvent> = state.value
    }

    private val meera = Contact(id = "1", name = "Meera", phoneNumber = "+919800000001", isEmergency = true, priority = 0)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(
        callGateway: FakeCallGateway = FakeCallGateway(),
        smsGateway: FakeSmsGateway = FakeSmsGateway(),
        sessions: FakeSosSessionRepository = FakeSosSessionRepository(),
        alerts: FakeAlertRepository = FakeAlertRepository(),
    ): SosViewModel =
        SosViewModel(
            orchestrator =
                SosOrchestrator(
                    contactRepository = FakeContactRepository(listOf(meera)),
                    callGateway = callGateway,
                    smsGateway = smsGateway,
                    locationGateway = FakeLocationGateway(),
                ),
            contactRepository = FakeContactRepository(listOf(meera)),
            sosSessionRepository = sessions,
            alertRepository = alerts,
            clock = { 1_000L },
            tickDelayMs = 1_000L,
        )

    @Test
    fun startRunsFiveSecondCountdownAndDispatches() =
        runTest(dispatcher) {
            val callGateway = FakeCallGateway()
            val smsGateway = FakeSmsGateway()
            val alerts = FakeAlertRepository()
            val vm = viewModel(callGateway = callGateway, smsGateway = smsGateway, alerts = alerts)
            advanceUntilIdle()
            vm.onIntent(SosIntent.Start)
            runCurrent()
            assertEquals(SosState.Countdown(5), vm.uiState.value.state)
            advanceTimeBy(4_000)
            runCurrent()
            assertEquals(SosState.Countdown(1), vm.uiState.value.state)
            assertTrue(callGateway.calledNumbers.isEmpty())
            advanceUntilIdle()
            assertTrue(vm.uiState.value.state is SosState.Completed)
            assertEquals(listOf(meera.phoneNumber), callGateway.calledNumbers)
            assertEquals(1, smsGateway.sent.size)
            assertEquals(AlertKind.SOS, alerts.current().single().kind)
        }

    @Test
    fun cancelDuringCountdownPreventsDispatch() =
        runTest(dispatcher) {
            val callGateway = FakeCallGateway()
            val smsGateway = FakeSmsGateway()
            val sessions = FakeSosSessionRepository()
            val vm = viewModel(callGateway = callGateway, smsGateway = smsGateway, sessions = sessions)
            advanceUntilIdle()
            vm.onIntent(SosIntent.Start)
            advanceTimeBy(2_000)
            runCurrent()
            vm.onIntent(SosIntent.Cancel)
            advanceUntilIdle()
            assertEquals(SosState.Cancelled, vm.uiState.value.state)
            assertTrue(callGateway.calledNumbers.isEmpty())
            assertTrue(smsGateway.sent.isEmpty())
            assertNull(sessions.current())
        }

    @Test
    fun testModeSimulatesWithoutCallingOrTexting() =
        runTest(dispatcher) {
            val callGateway = FakeCallGateway()
            val smsGateway = FakeSmsGateway()
            val alerts = FakeAlertRepository()
            val vm = viewModel(callGateway = callGateway, smsGateway = smsGateway, alerts = alerts)
            advanceUntilIdle()
            vm.onIntent(SosIntent.StartTest)
            advanceUntilIdle()
            assertTrue(vm.uiState.value.state is SosState.Completed)
            assertTrue((vm.uiState.value.state as SosState.Completed).testMode)
            assertTrue(callGateway.calledNumbers.isEmpty())
            assertTrue(smsGateway.sent.isEmpty())
            assertEquals(AlertKind.TEST, alerts.current().single().kind)
        }

    @Test
    fun resumesInProgressSessionFromProcessDeath() =
        runTest(dispatcher) {
            val sessions =
                FakeSosSessionRepository(
                    SosSession(startedAt = 500L, phase = SosPhase.COUNTDOWN, secondsRemaining = 3),
                )
            val vm = viewModel(sessions = sessions)
            advanceUntilIdle()
            assertTrue(vm.uiState.value.resumedFromProcessDeath)
            assertEquals(SosState.Countdown(3), vm.uiState.value.state)
        }

    @Test
    fun doneClearsSessionAndReturnsToIdle() =
        runTest(dispatcher) {
            val sessions = FakeSosSessionRepository()
            val vm = viewModel(sessions = sessions)
            advanceUntilIdle()
            vm.onIntent(SosIntent.StartTest)
            advanceUntilIdle()
            vm.onIntent(SosIntent.Done)
            advanceUntilIdle()
            assertEquals(SosState.Idle, vm.uiState.value.state)
            assertNull(sessions.current())
            assertFalse(vm.uiState.value.resumedFromProcessDeath)
        }
}
