package dev.sumukh.simplephone.ui.caregiver

import dev.sumukh.simplephone.core.AlertEvent
import dev.sumukh.simplephone.core.AlertRepository
import dev.sumukh.simplephone.core.CaregiverSettings
import dev.sumukh.simplephone.core.EngineGateway
import dev.sumukh.simplephone.core.HealthListenerCallback
import dev.sumukh.simplephone.core.NotificationAlertSender
import dev.sumukh.simplephone.core.PinHash
import dev.sumukh.simplephone.core.ProtectionState
import dev.sumukh.simplephone.core.SettingsRepository
import dev.sumukh.simplephone.core.SmsAlertSender
import dev.sumukh.simplephone.data.platform.AlertDispatcher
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CaregiverAlertsViewModelTest {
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

        fun current(): CaregiverSettings = settingsFlow.value
    }

    private class FakeEngine : EngineGateway {
        var observerUrl: String? = null

        override fun start() = Unit

        override fun stop() = Unit

        override fun wakeNow(source: String) = Unit

        override fun checkInNow(source: String): Boolean = true

        override fun health(): ProtectionState = ProtectionState.PROTECTED

        override fun reasons(): List<String> = emptyList()

        override fun lastCheckinAt(): Long = 0L

        override fun isForegroundServiceRunning(): Boolean = false

        override fun setObserverBaseUrl(url: String) {
            observerUrl = url
        }

        override fun addHealthListener(listener: HealthListenerCallback) = Unit

        override fun removeHealthListener(listener: HealthListenerCallback) = Unit

        override fun wasForceStopped(): Boolean = false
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

    private class FakeNotificationSender(
        var result: Boolean = true,
    ) : NotificationAlertSender {
        var calls = 0

        override fun send(
            title: String,
            body: String,
        ): Boolean {
            calls += 1
            return result
        }
    }

    private class FakeSmsSender : SmsAlertSender {
        override fun sendAlert(
            phoneNumber: String,
            message: String,
        ): Boolean = true
    }

    private lateinit var settings: FakeSettingsRepository
    private lateinit var engine: FakeEngine
    private lateinit var alerts: FakeAlertRepository
    private lateinit var notifications: FakeNotificationSender

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        settings = FakeSettingsRepository()
        engine = FakeEngine()
        alerts = FakeAlertRepository()
        notifications = FakeNotificationSender()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(): CaregiverAlertsViewModel =
        CaregiverAlertsViewModel(
            settingsRepository = settings,
            engine = engine,
            alertDispatcher =
                AlertDispatcher(
                    settingsRepository = settings,
                    alertRepository = alerts,
                    notificationSender = notifications,
                    smsSender = FakeSmsSender(),
                    clock = { 1_000_000L },
                ),
        )

    @Test
    fun loadsSettingsIntoState() =
        runTest(dispatcher) {
            settings =
                FakeSettingsRepository(
                    CaregiverSettings(
                        observerUrl = "https://observer.example.com",
                        caregiverAlertSmsEnabled = true,
                        caregiverPhoneNumber = "+919800000001",
                        alertCooldownMinutes = 30,
                    ),
                )
            val vm = viewModel()
            advanceUntilIdle()
            val state = vm.uiState.value
            assertEquals("https://observer.example.com", state.observerUrl)
            assertTrue(state.smsEnabled)
            assertEquals("+919800000001", state.caregiverPhoneNumber)
            assertEquals("30", state.cooldownMinutes)
            assertFalse(state.loading)
        }

    @Test
    fun saveRejectsInvalidObserverUrl() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            vm.onIntent(CaregiverAlertsIntent.UpdateObserverUrl("http://example.com"))
            vm.onIntent(CaregiverAlertsIntent.Save)
            advanceUntilIdle()
            assertNotNull(vm.uiState.value.errorMessage)
            assertNull(settings.current().observerUrl)
        }

    @Test
    fun savePersistsSettingsAndUpdatesObserverUrl() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            vm.onIntent(CaregiverAlertsIntent.UpdateObserverUrl("https://observer.example.com"))
            vm.onIntent(CaregiverAlertsIntent.UpdateSmsEnabled(true))
            vm.onIntent(CaregiverAlertsIntent.UpdateCaregiverPhoneNumber("+919800000001"))
            vm.onIntent(CaregiverAlertsIntent.UpdateCooldownMinutes("30"))
            vm.onIntent(CaregiverAlertsIntent.Save)
            advanceUntilIdle()
            assertNull(vm.uiState.value.errorMessage)
            assertTrue(vm.uiState.value.saved)
            assertEquals("https://observer.example.com", settings.current().observerUrl)
            assertTrue(settings.current().caregiverAlertSmsEnabled)
            assertEquals("+919800000001", settings.current().caregiverPhoneNumber)
            assertEquals(30, settings.current().alertCooldownMinutes)
            assertEquals("https://observer.example.com", engine.observerUrl)
        }

    @Test
    fun saveRequiresPhoneWhenSmsEnabled() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            vm.onIntent(CaregiverAlertsIntent.UpdateSmsEnabled(true))
            vm.onIntent(CaregiverAlertsIntent.Save)
            advanceUntilIdle()
            assertNotNull(vm.uiState.value.errorMessage)
            assertFalse(settings.current().caregiverAlertSmsEnabled)
        }

    @Test
    fun saveRejectsInvalidCooldown() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            vm.onIntent(CaregiverAlertsIntent.UpdateCooldownMinutes("abc"))
            vm.onIntent(CaregiverAlertsIntent.Save)
            advanceUntilIdle()
            assertNotNull(vm.uiState.value.errorMessage)
        }

    @Test
    fun sendTestAlertDispatchesAndUpdatesStatus() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            vm.onIntent(CaregiverAlertsIntent.SendTestAlert)
            advanceUntilIdle()
            assertEquals(TestAlertStatus.SENT, vm.uiState.value.testAlertStatus)
            assertEquals(1, notifications.calls)
            assertEquals(1, alerts.current().size)
        }

    @Test
    fun sendTestAlertShowsFailureWhenUndelivered() =
        runTest(dispatcher) {
            notifications.result = false
            val vm = viewModel()
            advanceUntilIdle()
            vm.onIntent(CaregiverAlertsIntent.SendTestAlert)
            advanceUntilIdle()
            assertEquals(TestAlertStatus.FAILED, vm.uiState.value.testAlertStatus)
        }
}
