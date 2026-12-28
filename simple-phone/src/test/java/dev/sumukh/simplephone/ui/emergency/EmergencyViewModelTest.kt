package dev.sumukh.simplephone.ui.emergency

import dev.sumukh.simplephone.core.CallGateway
import dev.sumukh.simplephone.core.CallMode
import dev.sumukh.simplephone.core.CaregiverSettings
import dev.sumukh.simplephone.core.PinHash
import dev.sumukh.simplephone.core.PlatformActionResult
import dev.sumukh.simplephone.core.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EmergencyViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    private class FakeSettingsRepository(
        initial: CaregiverSettings = CaregiverSettings(),
    ) : SettingsRepository {
        private val settingsFlow = MutableStateFlow(initial)
        private val pinFlow = MutableStateFlow<PinHash?>(null)
        private val lockoutFlow = MutableStateFlow(0L)
        private val forceStopFlow = MutableStateFlow(0L)

        override val settings: Flow<CaregiverSettings> = settingsFlow
        override val pinHash: Flow<PinHash?> = pinFlow
        override val caregiverLockoutUntil: Flow<Long> = lockoutFlow
        override val lastForceStopNoticeAt: Flow<Long> = forceStopFlow

        override suspend fun updateSettings(transform: (CaregiverSettings) -> CaregiverSettings) {
            settingsFlow.value = transform(settingsFlow.value)
        }

        override suspend fun setPinHash(hash: PinHash?) {
            pinFlow.value = hash
        }

        override suspend fun setCaregiverLockoutUntil(until: Long) {
            lockoutFlow.value = until
        }

        override suspend fun setLastForceStopNoticeAt(at: Long) {
            forceStopFlow.value = at
        }
    }

    private class FakeCallGateway(
        var mode: CallMode = CallMode.DIRECT_CALL,
        var result: PlatformActionResult = PlatformActionResult(succeeded = true),
    ) : CallGateway {
        val calledNumbers = mutableListOf<String>()

        override fun call(phoneNumber: String): PlatformActionResult {
            calledNumbers.add(phoneNumber)
            return result
        }

        override fun callMode(): CallMode = mode
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun defaultsTo112() =
        runTest(dispatcher) {
            val viewModel = EmergencyViewModel(FakeSettingsRepository(), FakeCallGateway())
            advanceUntilIdle()
            assertEquals("112", viewModel.uiState.value.emergencyNumber)
        }

    @Test
    fun readsConfiguredEmergencyNumber() =
        runTest(dispatcher) {
            val settings = FakeSettingsRepository(CaregiverSettings(emergencyNumber = "108"))
            val viewModel = EmergencyViewModel(settings, FakeCallGateway())
            advanceUntilIdle()
            assertEquals("108", viewModel.uiState.value.emergencyNumber)
        }

    @Test
    fun requestCallShowsConfirmationWithoutCalling() =
        runTest(dispatcher) {
            val gateway = FakeCallGateway()
            val viewModel = EmergencyViewModel(FakeSettingsRepository(), gateway)
            advanceUntilIdle()
            viewModel.onIntent(EmergencyIntent.RequestCall)
            assertTrue(viewModel.uiState.value.showConfirmation)
            assertTrue(gateway.calledNumbers.isEmpty())
        }

    @Test
    fun confirmCallInvokesGatewayAndReportsCalled() =
        runTest(dispatcher) {
            val gateway = FakeCallGateway()
            val viewModel = EmergencyViewModel(FakeSettingsRepository(), gateway)
            advanceUntilIdle()
            viewModel.onIntent(EmergencyIntent.RequestCall)
            viewModel.onIntent(EmergencyIntent.ConfirmCall)
            assertEquals(listOf("112"), gateway.calledNumbers)
            assertFalse(viewModel.uiState.value.showConfirmation)
            assertEquals(EmergencyCallOutcome.Called, viewModel.uiState.value.callOutcome)
        }

    @Test
    fun confirmCallReportsOpenedDialerWhenFallback() =
        runTest(dispatcher) {
            val gateway = FakeCallGateway(result = PlatformActionResult(succeeded = true, fallbackUsed = true))
            val viewModel = EmergencyViewModel(FakeSettingsRepository(), gateway)
            advanceUntilIdle()
            viewModel.onIntent(EmergencyIntent.RequestCall)
            viewModel.onIntent(EmergencyIntent.ConfirmCall)
            assertEquals(EmergencyCallOutcome.OpenedDialer, viewModel.uiState.value.callOutcome)
        }

    @Test
    fun confirmCallReportsError() =
        runTest(dispatcher) {
            val gateway = FakeCallGateway(result = PlatformActionResult(succeeded = false, message = "No dialer"))
            val viewModel = EmergencyViewModel(FakeSettingsRepository(), gateway)
            advanceUntilIdle()
            viewModel.onIntent(EmergencyIntent.RequestCall)
            viewModel.onIntent(EmergencyIntent.ConfirmCall)
            assertEquals(EmergencyCallOutcome.Error("No dialer"), viewModel.uiState.value.callOutcome)
        }

    @Test
    fun cancelHidesConfirmation() =
        runTest(dispatcher) {
            val viewModel = EmergencyViewModel(FakeSettingsRepository(), FakeCallGateway())
            advanceUntilIdle()
            viewModel.onIntent(EmergencyIntent.RequestCall)
            viewModel.onIntent(EmergencyIntent.Cancel)
            assertFalse(viewModel.uiState.value.showConfirmation)
        }
}
