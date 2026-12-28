package dev.sumukh.simplephone.ui.checkin

import dev.sumukh.simplephone.core.CheckInPolicy
import dev.sumukh.simplephone.core.CheckInRecord
import dev.sumukh.simplephone.core.CheckInRepository
import dev.sumukh.simplephone.core.CheckInSource
import dev.sumukh.simplephone.core.EngineGateway
import dev.sumukh.simplephone.core.HealthListenerCallback
import dev.sumukh.simplephone.core.ProtectionState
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CheckInViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    private class FakeEngine(
        var checkInResult: Boolean = true,
    ) : EngineGateway {
        override fun start() = Unit

        override fun stop() = Unit

        override fun wakeNow(source: String) = Unit

        override fun checkInNow(source: String): Boolean = checkInResult

        override fun health(): ProtectionState = ProtectionState.PROTECTED

        override fun reasons(): List<String> = emptyList()

        override fun lastCheckinAt(): Long = 0L

        override fun isForegroundServiceRunning(): Boolean = false

        override fun setObserverBaseUrl(url: String) = Unit

        override fun addHealthListener(listener: HealthListenerCallback) = Unit

        override fun removeHealthListener(listener: HealthListenerCallback) = Unit

        override fun wasForceStopped(): Boolean = false
    }

    private class FakeCheckInRepository : CheckInRepository {
        private val state = MutableStateFlow<List<CheckInRecord>>(emptyList())
        override val checkIns: Flow<List<CheckInRecord>> = state

        override suspend fun add(record: CheckInRecord) {
            state.value = state.value + record
        }

        override suspend fun latest(): CheckInRecord? = state.value.maxByOrNull { it.at }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(observerReached: Boolean): CheckInViewModel =
        CheckInViewModel(
            ManualCheckInUseCase(
                engine = FakeEngine(checkInResult = observerReached),
                checkInRepository = FakeCheckInRepository(),
                clock = { 1_000L },
                ioDispatcher = dispatcher,
            ),
        )

    @Test
    fun checkInRunsUseCaseAndShowsResult() =
        runTest(dispatcher) {
            val vm = viewModel(observerReached = true)
            vm.onIntent(CheckInIntent.CheckIn)
            advanceUntilIdle()
            val result = vm.uiState.value.result
            assertEquals(CheckInPolicy.DELIVERED_COPY, result?.deliveryCopy)
            assertTrue(result?.observerReached == true)
            assertEquals(CheckInSource.MANUAL, result?.record?.source)
            assertFalse(vm.uiState.value.checkingIn)
        }

    @Test
    fun offlineResultDoesNotClaimDelivery() =
        runTest(dispatcher) {
            val vm = viewModel(observerReached = false)
            vm.onIntent(CheckInIntent.CheckIn)
            advanceUntilIdle()
            val result = vm.uiState.value.result
            assertEquals(CheckInPolicy.SAVED_ONLY_COPY, result?.deliveryCopy)
            assertFalse(result?.observerReached == true)
            assertFalse(result?.record?.deliveredToObserver == true)
        }

    @Test
    fun doneResetsState() =
        runTest(dispatcher) {
            val vm = viewModel(observerReached = true)
            vm.onIntent(CheckInIntent.CheckIn)
            advanceUntilIdle()
            vm.onIntent(CheckInIntent.Done)
            assertNull(vm.uiState.value.result)
            assertFalse(vm.uiState.value.checkingIn)
        }
}
