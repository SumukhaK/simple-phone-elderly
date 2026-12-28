package dev.sumukh.simplephone.ui.checkin

import dev.sumukh.simplephone.core.CheckInPolicy
import dev.sumukh.simplephone.core.CheckInRecord
import dev.sumukh.simplephone.core.CheckInRepository
import dev.sumukh.simplephone.core.EngineGateway
import dev.sumukh.simplephone.core.HealthListenerCallback
import dev.sumukh.simplephone.core.ProtectionState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ManualCheckInUseCaseTest {
    private class FakeEngine(
        var checkInResult: Boolean = true,
    ) : EngineGateway {
        val sources = mutableListOf<String>()

        override fun start() = Unit

        override fun stop() = Unit

        override fun wakeNow(source: String) = Unit

        override fun checkInNow(source: String): Boolean {
            sources.add(source)
            return checkInResult
        }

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

        fun current(): List<CheckInRecord> = state.value
    }

    @Test
    fun observerReachedRecordsDeliveredTrueAndDeliveredCopy() =
        runTest {
            val engine = FakeEngine(checkInResult = true)
            val repository = FakeCheckInRepository()
            val useCase =
                ManualCheckInUseCase(
                    engine = engine,
                    checkInRepository = repository,
                    clock = { 1_000L },
                    ioDispatcher = StandardTestDispatcher(testScheduler),
                )
            val result = useCase.run()
            assertEquals(listOf("manual"), engine.sources)
            assertTrue(result.observerReached)
            assertEquals(CheckInPolicy.DELIVERED_COPY, result.deliveryCopy)
            assertTrue(result.record.deliveredToObserver)
            assertEquals(1, repository.current().size)
        }

    @Test
    fun observerUnreachableRecordsDeliveredFalseAndSavedCopy() =
        runTest {
            val engine = FakeEngine(checkInResult = false)
            val repository = FakeCheckInRepository()
            val useCase =
                ManualCheckInUseCase(
                    engine = engine,
                    checkInRepository = repository,
                    clock = { 1_000L },
                    ioDispatcher = StandardTestDispatcher(testScheduler),
                )
            val result = useCase.run()
            assertFalse(result.observerReached)
            assertEquals(CheckInPolicy.SAVED_ONLY_COPY, result.deliveryCopy)
            assertFalse(result.record.deliveredToObserver)
            assertEquals(1, repository.current().size)
        }
}
