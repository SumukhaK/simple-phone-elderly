package dev.sumukh.simplephone.ui.apps

import dev.sumukh.simplephone.core.AllowedApp
import dev.sumukh.simplephone.core.AllowedAppRepository
import dev.sumukh.simplephone.core.AppLauncher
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
class AppsViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    private class FakeAppLauncher(
        var launchable: List<AllowedApp> = emptyList(),
        var launchResult: Boolean = true,
    ) : AppLauncher {
        val launched = mutableListOf<String>()

        override fun launchableApps(): List<AllowedApp> = launchable

        override fun launch(packageName: String): Boolean {
            launched.add(packageName)
            return launchResult
        }
    }

    private class FakeAllowedAppRepository(
        initial: List<AllowedApp> = emptyList(),
    ) : AllowedAppRepository {
        private val state = MutableStateFlow(initial)
        override val allowedApps: Flow<List<AllowedApp>> = state

        override suspend fun replaceAll(apps: List<AllowedApp>) {
            state.value = apps
        }

        fun current(): List<AllowedApp> = state.value
    }

    private fun app(
        packageName: String,
        label: String = packageName,
    ): AllowedApp = AllowedApp(packageName = packageName, label = label)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsAllowedAndLaunchableApps() =
        runTest(dispatcher) {
            val phone = app("com.example.phone", "Phone")
            val camera = app("com.example.camera", "Camera")
            val vm =
                AppsViewModel(
                    appLauncher = FakeAppLauncher(launchable = listOf(phone, camera)),
                    allowedAppRepository = FakeAllowedAppRepository(listOf(phone)),
                )
            advanceUntilIdle()
            assertEquals(listOf(phone), vm.uiState.value.allowedApps)
            assertEquals(listOf(phone, camera), vm.uiState.value.launchableApps)
            assertFalse(vm.uiState.value.loading)
        }

    @Test
    fun launchesAllowedApp() =
        runTest(dispatcher) {
            val phone = app("com.example.phone", "Phone")
            val launcher = FakeAppLauncher()
            val vm = AppsViewModel(launcher, FakeAllowedAppRepository(listOf(phone)))
            advanceUntilIdle()
            vm.onIntent(AppsIntent.Launch(phone))
            assertEquals(listOf("com.example.phone"), launcher.launched)
        }

    @Test
    fun rejectsUnapprovedApp() =
        runTest(dispatcher) {
            val phone = app("com.example.phone", "Phone")
            val launcher = FakeAppLauncher()
            val vm = AppsViewModel(launcher, FakeAllowedAppRepository(emptyList()))
            advanceUntilIdle()
            vm.onIntent(AppsIntent.Launch(phone))
            assertTrue(launcher.launched.isEmpty())
            assertEquals("App is not approved", vm.uiState.value.errorMessage)
        }

    @Test
    fun launchFailureShowsError() =
        runTest(dispatcher) {
            val phone = app("com.example.phone", "Phone")
            val vm = AppsViewModel(FakeAppLauncher(launchResult = false), FakeAllowedAppRepository(listOf(phone)))
            advanceUntilIdle()
            vm.onIntent(AppsIntent.Launch(phone))
            assertEquals("Unable to open Phone", vm.uiState.value.errorMessage)
        }

    @Test
    fun addsAppUpToSix() =
        runTest(dispatcher) {
            val repository = FakeAllowedAppRepository((1..5).map { app("com.example.app$it") })
            val vm = AppsViewModel(FakeAppLauncher(), repository)
            advanceUntilIdle()
            vm.onIntent(AppsIntent.Add(app("com.example.sixth", "Sixth")))
            advanceUntilIdle()
            assertEquals(6, repository.current().size)
            assertEquals("com.example.sixth", repository.current().last().packageName)
        }

    @Test
    fun rejectsSeventhApp() =
        runTest(dispatcher) {
            val repository = FakeAllowedAppRepository((1..6).map { app("com.example.app$it") })
            val vm = AppsViewModel(FakeAppLauncher(), repository)
            advanceUntilIdle()
            vm.onIntent(AppsIntent.Add(app("com.example.seventh", "Seventh")))
            advanceUntilIdle()
            assertEquals(6, repository.current().size)
            assertTrue(
                vm.uiState.value.errorMessage
                    ?.contains("At most 6") == true,
            )
        }

    @Test
    fun removesApp() =
        runTest(dispatcher) {
            val phone = app("com.example.phone", "Phone")
            val camera = app("com.example.camera", "Camera")
            val repository = FakeAllowedAppRepository(listOf(phone, camera))
            val vm = AppsViewModel(FakeAppLauncher(), repository)
            advanceUntilIdle()
            vm.onIntent(AppsIntent.Remove("com.example.phone"))
            advanceUntilIdle()
            assertEquals(listOf(camera), repository.current())
        }
}
