package dev.sumukh.simplephone.ui.setup

import dev.sumukh.simplephone.core.AllowedApp
import dev.sumukh.simplephone.core.AllowedAppRepository
import dev.sumukh.simplephone.core.AppLauncher
import dev.sumukh.simplephone.core.AppPermission
import dev.sumukh.simplephone.core.CaregiverSettings
import dev.sumukh.simplephone.core.Contact
import dev.sumukh.simplephone.core.ContactRepository
import dev.sumukh.simplephone.core.ContactUseCases
import dev.sumukh.simplephone.core.EngineGateway
import dev.sumukh.simplephone.core.HealthListenerCallback
import dev.sumukh.simplephone.core.PermissionGateway
import dev.sumukh.simplephone.core.PinHash
import dev.sumukh.simplephone.core.PinHasher
import dev.sumukh.simplephone.core.ProtectionState
import dev.sumukh.simplephone.core.RoleGateway
import dev.sumukh.simplephone.core.SettingsRepository
import dev.sumukh.simplephone.core.SetupState
import dev.sumukh.simplephone.core.SetupStateRepository
import dev.sumukh.simplephone.core.SetupStep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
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
class SetupViewModelTest {
    private val dispatcher = StandardTestDispatcher()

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

        fun currentSettings(): CaregiverSettings = settingsFlow.value

        fun currentPin(): PinHash? = pinFlow.value
    }

    private class FakeContactRepository : ContactRepository {
        private val state = MutableStateFlow<List<Contact>>(emptyList())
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

        fun current(): List<Contact> = state.value
    }

    private class FakeAllowedAppRepository : AllowedAppRepository {
        private val state = MutableStateFlow<List<AllowedApp>>(emptyList())
        override val allowedApps: Flow<List<AllowedApp>> = state

        override suspend fun replaceAll(apps: List<AllowedApp>) {
            state.value = apps
        }

        fun current(): List<AllowedApp> = state.value
    }

    private class FakeSetupStateRepository(
        initial: SetupState? = null,
    ) : SetupStateRepository {
        private val stateFlow = MutableStateFlow(initial)
        override val state: Flow<SetupState?> = stateFlow

        override suspend fun set(state: SetupState?) {
            stateFlow.value = state
        }

        fun current(): SetupState? = stateFlow.value
    }

    private class FakePinHasher : PinHasher {
        override fun hash(pin: String): PinHash = PinHash(saltBase64 = "salt", hashBase64 = pin, iterations = 1, keyLength = 1)

        override fun verify(
            pin: String,
            hash: PinHash,
        ): Boolean = pin == hash.hashBase64
    }

    private class FakeEngine : EngineGateway {
        var health = ProtectionState.PROTECTED
        var reasons = emptyList<String>()
        var startCalls = 0
        var observerUrl: String? = null

        override fun start() {
            startCalls += 1
        }

        override fun stop() = Unit

        override fun wakeNow(source: String) = Unit

        override fun checkInNow(source: String): Boolean = true

        override fun health(): ProtectionState = health

        override fun reasons(): List<String> = reasons

        override fun lastCheckinAt(): Long = 0L

        override fun isForegroundServiceRunning(): Boolean = false

        override fun setObserverBaseUrl(url: String) {
            observerUrl = url
        }

        override fun addHealthListener(listener: HealthListenerCallback) = Unit

        override fun removeHealthListener(listener: HealthListenerCallback) = Unit

        override fun wasForceStopped(): Boolean = false
    }

    private class FakePermissionGateway : PermissionGateway {
        val opened = mutableListOf<AppPermission>()

        override fun isGranted(permission: AppPermission): Boolean = true

        override fun openSettings(permission: AppPermission) {
            opened.add(permission)
        }
    }

    private class FakeRoleGateway : RoleGateway {
        var defaultHome = false
        var requests = 0

        override fun isDefaultHome(): Boolean = defaultHome

        override fun requestDefaultHome() {
            requests += 1
        }
    }

    private class FakeAppLauncher : AppLauncher {
        override fun launchableApps(): List<AllowedApp> = listOf(AllowedApp(packageName = "com.example.phone", label = "Phone"))

        override fun launch(packageName: String): Boolean = true
    }

    private lateinit var settings: FakeSettingsRepository
    private lateinit var contacts: FakeContactRepository
    private lateinit var apps: FakeAllowedAppRepository
    private lateinit var setupStates: FakeSetupStateRepository
    private lateinit var engine: FakeEngine
    private lateinit var permissions: FakePermissionGateway
    private lateinit var roles: FakeRoleGateway

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        settings = FakeSettingsRepository()
        contacts = FakeContactRepository()
        apps = FakeAllowedAppRepository()
        setupStates = FakeSetupStateRepository()
        engine = FakeEngine()
        permissions = FakePermissionGateway()
        roles = FakeRoleGateway()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(): SetupViewModel =
        SetupViewModel(
            settingsRepository = settings,
            contactUseCases = ContactUseCases(contacts),
            allowedAppRepository = apps,
            setupStateRepository = setupStates,
            pinHasher = FakePinHasher(),
            engine = engine,
            permissionGateway = permissions,
            roleGateway = roles,
            appLauncher = FakeAppLauncher(),
        )

    private suspend fun TestScope.advanceTo(
        vm: SetupViewModel,
        target: SetupStep,
    ) {
        while (vm.uiState.value.step != target) {
            val state = vm.uiState.value
            when (state.step) {
                SetupStep.CONTACTS ->
                    if (state.contacts.none { it.isEmergency }) {
                        vm.onIntent(
                            SetupIntent.AddContact(
                                Contact(id = "seed", name = "Seed", phoneNumber = "+919800000000", isEmergency = true),
                            ),
                        )
                    }
                SetupStep.PIN ->
                    if (state.pin.length < 4) {
                        vm.onIntent(SetupIntent.UpdatePin("1234"))
                        vm.onIntent(SetupIntent.UpdatePinConfirm("1234"))
                    }
                else -> Unit
            }
            vm.onIntent(SetupIntent.Next)
            advanceUntilIdle()
        }
    }

    @Test
    fun startsAtWelcomeAndAdvancesThroughSteps() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            assertEquals(SetupStep.WELCOME, vm.uiState.value.step)
            vm.onIntent(SetupIntent.Next)
            advanceUntilIdle()
            assertEquals(SetupStep.LANGUAGE, vm.uiState.value.step)
            assertEquals(SetupStep.LANGUAGE, setupStates.current()?.step)
        }

    @Test
    fun languageStepPersistsLanguage() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            advanceTo(vm, SetupStep.LANGUAGE)
            vm.onIntent(SetupIntent.SelectLanguage("kn"))
            vm.onIntent(SetupIntent.Next)
            advanceUntilIdle()
            assertEquals("kn", settings.currentSettings().languageTag)
            assertEquals(SetupStep.PERMISSIONS, vm.uiState.value.step)
        }

    @Test
    fun contactsStepRequiresEmergencyContact() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            advanceTo(vm, SetupStep.CONTACTS)
            vm.onIntent(SetupIntent.AddContact(Contact(id = "1", name = "Ravi", phoneNumber = "+919800000001")))
            vm.onIntent(SetupIntent.Next)
            advanceUntilIdle()
            assertEquals(SetupStep.CONTACTS, vm.uiState.value.step)
            assertNotNull(vm.uiState.value.errorMessage)
            vm.onIntent(SetupIntent.AddContact(Contact(id = "2", name = "Meera", phoneNumber = "+919800000002", isEmergency = true)))
            vm.onIntent(SetupIntent.Next)
            advanceUntilIdle()
            assertEquals(SetupStep.APPS, vm.uiState.value.step)
            assertEquals(2, contacts.current().size)
        }

    @Test
    fun appsStepRejectsSeventhApp() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            advanceTo(vm, SetupStep.APPS)
            repeat(7) { index ->
                vm.onIntent(SetupIntent.AddApp(AllowedApp(packageName = "com.example.app$index", label = "App $index")))
            }
            assertEquals(6, vm.uiState.value.allowedApps.size)
            assertNotNull(vm.uiState.value.errorMessage)
        }

    @Test
    fun pinStepRejectsMismatchAndPersistsHash() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            advanceTo(vm, SetupStep.PIN)
            vm.onIntent(SetupIntent.UpdatePin("1234"))
            vm.onIntent(SetupIntent.UpdatePinConfirm("4321"))
            vm.onIntent(SetupIntent.Next)
            advanceUntilIdle()
            assertEquals(SetupStep.PIN, vm.uiState.value.step)
            assertEquals("PINs do not match", vm.uiState.value.errorMessage)
            vm.onIntent(SetupIntent.UpdatePinConfirm("1234"))
            vm.onIntent(SetupIntent.Next)
            advanceUntilIdle()
            assertEquals(SetupStep.CHECK_IN, vm.uiState.value.step)
            assertEquals("1234", settings.currentPin()?.hashBase64)
        }

    @Test
    fun checkInStepValidatesAndStartsEngine() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            advanceTo(vm, SetupStep.CHECK_IN)
            vm.onIntent(SetupIntent.UpdateObserverUrl("http://example.com"))
            vm.onIntent(SetupIntent.Next)
            advanceUntilIdle()
            assertEquals(SetupStep.CHECK_IN, vm.uiState.value.step)
            assertNotNull(vm.uiState.value.errorMessage)
            vm.onIntent(SetupIntent.UpdateObserverUrl("https://observer.example.com"))
            vm.onIntent(SetupIntent.Next)
            advanceUntilIdle()
            assertEquals(SetupStep.VERIFY, vm.uiState.value.step)
            assertEquals(1, engine.startCalls)
            assertEquals("https://observer.example.com", engine.observerUrl)
        }

    @Test
    fun verifyStepBlocksDegradedUntilAcknowledged() =
        runTest(dispatcher) {
            engine.health = ProtectionState.DEGRADED
            engine.reasons = listOf("exact alarms are not allowed")
            val vm = viewModel()
            advanceUntilIdle()
            advanceTo(vm, SetupStep.VERIFY)
            vm.onIntent(SetupIntent.Next)
            advanceUntilIdle()
            assertEquals(SetupStep.VERIFY, vm.uiState.value.step)
            assertNotNull(vm.uiState.value.errorMessage)
            vm.onIntent(SetupIntent.AcknowledgeDegraded)
            vm.onIntent(SetupIntent.Next)
            advanceUntilIdle()
            assertEquals(SetupStep.DONE, vm.uiState.value.step)
            assertTrue(settings.currentSettings().setupCompleted)
        }

    @Test
    fun verifyStepAllowsProtectedWithoutAcknowledgement() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            advanceTo(vm, SetupStep.VERIFY)
            vm.onIntent(SetupIntent.Next)
            advanceUntilIdle()
            assertEquals(SetupStep.DONE, vm.uiState.value.step)
            assertTrue(settings.currentSettings().setupCompleted)
            assertNull(setupStates.current())
        }

    @Test
    fun resumesFromSavedStep() =
        runTest(dispatcher) {
            setupStates = FakeSetupStateRepository(SetupState(step = SetupStep.PIN))
            val vm = viewModel()
            advanceUntilIdle()
            assertEquals(SetupStep.PIN, vm.uiState.value.step)
        }

    @Test
    fun backOnWelcomeShowsExitConfirmation() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            vm.onIntent(SetupIntent.Back)
            assertTrue(vm.uiState.value.showExitConfirmation)
            vm.onIntent(SetupIntent.CancelExit)
            assertFalse(vm.uiState.value.showExitConfirmation)
        }

    @Test
    fun requestDefaultHomeDelegatesToRoleGateway() =
        runTest(dispatcher) {
            val vm = viewModel()
            advanceUntilIdle()
            vm.onIntent(SetupIntent.RequestDefaultHome)
            assertEquals(1, roles.requests)
        }
}
