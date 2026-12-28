package dev.sumukh.simplephone.ui.caregiver

import dev.sumukh.simplephone.core.AppPermission
import dev.sumukh.simplephone.core.CaregiverSettings
import dev.sumukh.simplephone.core.EngineGateway
import dev.sumukh.simplephone.core.HealthListenerCallback
import dev.sumukh.simplephone.core.PermissionGateway
import dev.sumukh.simplephone.core.PinHash
import dev.sumukh.simplephone.core.PinHasher
import dev.sumukh.simplephone.core.ProtectionState
import dev.sumukh.simplephone.core.SettingsRepository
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CaregiverViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    private class FakeSettingsRepository(
        initialPin: PinHash? = null,
        initialLockoutUntil: Long = 0L,
    ) : SettingsRepository {
        private val settingsFlow = MutableStateFlow(CaregiverSettings())
        private val pinFlow = MutableStateFlow(initialPin)
        private val lockoutFlow = MutableStateFlow(initialLockoutUntil)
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

        fun lockoutUntil(): Long = lockoutFlow.value
    }

    private class FakePinHasher : PinHasher {
        override fun hash(pin: String): PinHash = PinHash(saltBase64 = "salt", hashBase64 = pin, iterations = 1, keyLength = 1)

        override fun verify(
            pin: String,
            hash: PinHash,
        ): Boolean = pin == hash.hashBase64
    }

    private class FakeEngine : EngineGateway {
        var health = ProtectionState.DEGRADED
        var reasons = listOf("exact alarms are not allowed")
        var lastCheckinAt = 10_000L
        var fgsRunning = true
        var stopCalls = 0

        override fun start() = Unit

        override fun stop() {
            stopCalls += 1
        }

        override fun wakeNow(source: String) = Unit

        override fun checkInNow(source: String): Boolean = true

        override fun health(): ProtectionState = health

        override fun reasons(): List<String> = reasons

        override fun lastCheckinAt(): Long = lastCheckinAt

        override fun isForegroundServiceRunning(): Boolean = fgsRunning

        override fun setObserverBaseUrl(url: String) = Unit

        override fun addHealthListener(listener: HealthListenerCallback) = Unit

        override fun removeHealthListener(listener: HealthListenerCallback) = Unit

        override fun wasForceStopped(): Boolean = false
    }

    private class FakePermissionGateway(
        val granted: MutableSet<AppPermission> = mutableSetOf(AppPermission.NOTIFICATIONS),
    ) : PermissionGateway {
        val opened = mutableListOf<AppPermission>()

        override fun isGranted(permission: AppPermission): Boolean = permission in granted

        override fun openSettings(permission: AppPermission) {
            opened.add(permission)
        }
    }

    private var now = 1_000L

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(
        settings: FakeSettingsRepository = FakeSettingsRepository(initialPin = FakePinHasher().hash("1234")),
        engine: FakeEngine = FakeEngine(),
        permissions: FakePermissionGateway = FakePermissionGateway(),
    ): CaregiverViewModel =
        CaregiverViewModel(
            settingsRepository = settings,
            pinHasher = FakePinHasher(),
            engine = engine,
            permissionGateway = permissions,
            clock = { now },
            tickDelayMs = 1_000L,
            lockoutDurationMs = 30_000L,
            autoLockTimeoutMs = 120_000L,
            verifyDispatcher = dispatcher,
        )

    private fun CaregiverViewModel.enterPin(pin: String) {
        pin.forEach { digit -> onIntent(CaregiverIntent.Digit(digit)) }
        onIntent(CaregiverIntent.SubmitPin)
    }

    @Test
    fun startsLockedAndLoadsHealthAndPermissions() =
        runTest(dispatcher) {
            val vm = viewModel()
            runCurrent()
            assertTrue(vm.uiState.value.locked)
            assertEquals(ProtectionState.DEGRADED, vm.uiState.value.health.state)
            assertEquals(1, vm.uiState.value.health.reasons.size)
            assertEquals(AppPermission.entries.size, vm.uiState.value.permissions.size)
            val notifications =
                vm.uiState.value.permissions
                    .first { it.permission == AppPermission.NOTIFICATIONS }
            assertTrue(notifications.granted)
        }

    @Test
    fun correctPinUnlocks() =
        runTest(dispatcher) {
            val vm = viewModel()
            runCurrent()
            vm.enterPin("1234")
            runCurrent()
            assertFalse(vm.uiState.value.locked)
            assertEquals("", vm.uiState.value.pinEntry)
        }

    @Test
    fun wrongPinShowsRemainingAttempts() =
        runTest(dispatcher) {
            val vm = viewModel()
            runCurrent()
            vm.enterPin("0000")
            runCurrent()
            assertTrue(vm.uiState.value.locked)
            assertEquals(1, vm.uiState.value.failedAttempts)
            assertEquals("Wrong PIN. 2 attempts left.", vm.uiState.value.errorMessage)
        }

    @Test
    fun threeWrongPinsTriggerLockoutAndCountDown() =
        runTest(dispatcher) {
            val settings = FakeSettingsRepository(initialPin = FakePinHasher().hash("1234"))
            val vm = viewModel(settings = settings)
            runCurrent()
            repeat(3) {
                vm.enterPin("0000")
                runCurrent()
            }
            assertEquals(30, vm.uiState.value.lockoutRemainingSeconds)
            assertEquals(31_000L, settings.lockoutUntil())
            advanceTimeBy(1_000)
            runCurrent()
            assertEquals(29, vm.uiState.value.lockoutRemainingSeconds)
            advanceTimeBy(29_000)
            runCurrent()
            assertEquals(0, vm.uiState.value.lockoutRemainingSeconds)
            assertEquals(0L, settings.lockoutUntil())
        }

    @Test
    fun autoLocksAfterTwoMinutesOfInactivity() =
        runTest(dispatcher) {
            val vm = viewModel()
            runCurrent()
            vm.enterPin("1234")
            runCurrent()
            assertFalse(vm.uiState.value.locked)
            now += 120_000L
            advanceTimeBy(120_000L)
            runCurrent()
            assertTrue(vm.uiState.value.locked)
        }

    @Test
    fun activityResetsAutoLockTimer() =
        runTest(dispatcher) {
            val vm = viewModel()
            runCurrent()
            vm.enterPin("1234")
            runCurrent()
            now += 60_000L
            vm.onIntent(CaregiverIntent.Activity)
            now += 60_000L
            advanceTimeBy(60_000L)
            runCurrent()
            assertFalse(vm.uiState.value.locked)
            now += 60_000L
            advanceTimeBy(60_000L)
            runCurrent()
            assertTrue(vm.uiState.value.locked)
        }

    @Test
    fun lockLocksImmediately() =
        runTest(dispatcher) {
            val vm = viewModel()
            runCurrent()
            vm.enterPin("1234")
            runCurrent()
            vm.onIntent(CaregiverIntent.Lock)
            assertTrue(vm.uiState.value.locked)
        }

    @Test
    fun stopCheckInRequiresConfirmationAndCallsEngine() =
        runTest(dispatcher) {
            val engine = FakeEngine()
            val vm = viewModel(engine = engine)
            runCurrent()
            vm.enterPin("1234")
            runCurrent()
            vm.onIntent(CaregiverIntent.RequestStopCheckIn)
            assertTrue(vm.uiState.value.showStopConfirmation)
            assertEquals(0, engine.stopCalls)
            vm.onIntent(CaregiverIntent.CancelStopCheckIn)
            assertFalse(vm.uiState.value.showStopConfirmation)
            assertEquals(0, engine.stopCalls)
            vm.onIntent(CaregiverIntent.RequestStopCheckIn)
            vm.onIntent(CaregiverIntent.ConfirmStopCheckIn)
            runCurrent()
            assertEquals(1, engine.stopCalls)
            assertTrue(vm.uiState.value.stopCompleted)
        }

    @Test
    fun fixPermissionOpensSettingsAndRefreshes() =
        runTest(dispatcher) {
            val permissions = FakePermissionGateway()
            val vm = viewModel(permissions = permissions)
            runCurrent()
            vm.onIntent(CaregiverIntent.FixPermission(AppPermission.EXACT_ALARM))
            permissions.granted.add(AppPermission.EXACT_ALARM)
            vm.onIntent(CaregiverIntent.RefreshHealth)
            runCurrent()
            assertEquals(listOf(AppPermission.EXACT_ALARM), permissions.opened)
            val exactAlarm =
                vm.uiState.value.permissions
                    .first { it.permission == AppPermission.EXACT_ALARM }
            assertTrue(exactAlarm.granted)
        }

    @Test
    fun restoresLockoutFromSettings() =
        runTest(dispatcher) {
            val settings =
                FakeSettingsRepository(
                    initialPin = FakePinHasher().hash("1234"),
                    initialLockoutUntil = 1_000L + 15_000L,
                )
            val vm = viewModel(settings = settings)
            runCurrent()
            assertEquals(15, vm.uiState.value.lockoutRemainingSeconds)
            advanceUntilIdle()
            assertEquals(0, vm.uiState.value.lockoutRemainingSeconds)
        }
}
