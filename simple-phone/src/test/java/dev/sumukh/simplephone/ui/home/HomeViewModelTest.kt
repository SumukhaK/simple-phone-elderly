package dev.sumukh.simplephone.ui.home

import dev.sumukh.simplephone.core.CaregiverSettings
import dev.sumukh.simplephone.core.EngineGateway
import dev.sumukh.simplephone.core.FixAction
import dev.sumukh.simplephone.core.HealthListenerCallback
import dev.sumukh.simplephone.core.PinHash
import dev.sumukh.simplephone.core.ProtectionState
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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    private class FakeEngine : EngineGateway {
        var health = ProtectionState.PROTECTED
        var reasons = emptyList<String>()
        var lastCheckinAt = 0L
        var fgsRunning = false
        var wakeCalls = 0
        val listeners = mutableListOf<HealthListenerCallback>()

        override fun start() = Unit

        override fun stop() = Unit

        override fun wakeNow(source: String) {
            wakeCalls += 1
        }

        override fun checkInNow(source: String): Boolean = true

        override fun health(): ProtectionState = health

        override fun reasons(): List<String> = reasons

        override fun lastCheckinAt(): Long = lastCheckinAt

        override fun isForegroundServiceRunning(): Boolean = fgsRunning

        override fun setObserverBaseUrl(url: String) = Unit

        override fun addHealthListener(listener: HealthListenerCallback) {
            listeners.add(listener)
        }

        override fun removeHealthListener(listener: HealthListenerCallback) {
            listeners.remove(listener)
        }

        override fun wasForceStopped(): Boolean = false
    }

    private class FakeSettingsRepository : SettingsRepository {
        private val settingsFlow = MutableStateFlow(CaregiverSettings())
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

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun protectedRequiresEmptyReasons() =
        runTest(dispatcher) {
            val engine = FakeEngine().apply { health = ProtectionState.PROTECTED }
            val viewModel = HomeViewModel(engine, FakeSettingsRepository(), clock = { 1_000L })
            advanceUntilIdle()
            assertEquals(ProtectionState.PROTECTED, viewModel.uiState.value.state)
            assertEquals("Protected", viewModel.uiState.value.statusCopy.parentLabel)
        }

    @Test
    fun protectedWithReasonsBecomesDegraded() =
        runTest(dispatcher) {
            val engine =
                FakeEngine().apply {
                    health = ProtectionState.PROTECTED
                    reasons = listOf("device is in Doze")
                }
            val viewModel = HomeViewModel(engine, FakeSettingsRepository(), clock = { 1_000L })
            advanceUntilIdle()
            assertEquals(ProtectionState.DEGRADED, viewModel.uiState.value.state)
            assertEquals(1, viewModel.uiState.value.reasons.size)
        }

    @Test
    fun mapsUnknownAndUnsupported() =
        runTest(dispatcher) {
            val engine =
                FakeEngine().apply {
                    health = ProtectionState.UNKNOWN
                    reasons = listOf("force stopped")
                }
            val viewModel = HomeViewModel(engine, FakeSettingsRepository(), clock = { 1_000L })
            advanceUntilIdle()
            assertEquals(ProtectionState.UNKNOWN, viewModel.uiState.value.state)

            engine.health = ProtectionState.UNSUPPORTED
            engine.reasons = listOf("Android 13 or older is unsupported (API 33)")
            viewModel.refresh()
            advanceUntilIdle()
            assertEquals(ProtectionState.UNSUPPORTED, viewModel.uiState.value.state)
        }

    @Test
    fun checkAgainCallsWakeNow() =
        runTest(dispatcher) {
            val engine = FakeEngine()
            val viewModel = HomeViewModel(engine, FakeSettingsRepository(), clock = { 1_000L })
            advanceUntilIdle()
            viewModel.onIntent(HomeIntent.CheckAgain)
            advanceUntilIdle()
            assertEquals(1, engine.wakeCalls)
        }

    @Test
    fun computesLastAndNextExpected() =
        runTest(dispatcher) {
            val engine = FakeEngine().apply { lastCheckinAt = 10_000L }
            val viewModel = HomeViewModel(engine, FakeSettingsRepository(), clock = { 20_000L })
            advanceUntilIdle()
            assertEquals(10_000L, viewModel.uiState.value.lastCheckInAt)
            assertEquals(3_610_000L, viewModel.uiState.value.nextExpectedAt)
        }

    @Test
    fun listenerRefreshesState() =
        runTest(dispatcher) {
            val engine = FakeEngine()
            val viewModel = HomeViewModel(engine, FakeSettingsRepository(), clock = { 1_000L })
            advanceUntilIdle()
            assertEquals(ProtectionState.PROTECTED, viewModel.uiState.value.state)
            engine.health = ProtectionState.DEGRADED
            engine.reasons = listOf("device is in Doze")
            engine.listeners.forEach { it.onHealthChanged(ProtectionState.DEGRADED, engine.reasons, 0L, false) }
            advanceUntilIdle()
            assertEquals(ProtectionState.DEGRADED, viewModel.uiState.value.state)
        }

    @Test
    fun fixCheckAgainTriggersWake() =
        runTest(dispatcher) {
            val engine = FakeEngine()
            val viewModel = HomeViewModel(engine, FakeSettingsRepository(), clock = { 1_000L })
            advanceUntilIdle()
            viewModel.onIntent(HomeIntent.Fix(FixAction.CHECK_AGAIN))
            advanceUntilIdle()
            assertEquals(1, engine.wakeCalls)
        }
}
