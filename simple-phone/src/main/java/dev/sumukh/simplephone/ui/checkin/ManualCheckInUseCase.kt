package dev.sumukh.simplephone.ui.checkin

import dev.sumukh.simplephone.core.CheckInPolicy
import dev.sumukh.simplephone.core.CheckInRecord
import dev.sumukh.simplephone.core.CheckInRepository
import dev.sumukh.simplephone.core.EngineGateway
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Result of a manual check-in. */
data class ManualCheckInResult(
    val record: CheckInRecord,
    val observerReached: Boolean,
    val deliveryCopy: String,
)

/** Runs a manual check-in through the engine and persists a local record. */
class ManualCheckInUseCase(
    private val engine: EngineGateway,
    private val checkInRepository: CheckInRepository,
    private val clock: () -> Long = System::currentTimeMillis,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun run(): ManualCheckInResult {
        val observerReached = withContext(ioDispatcher) { engine.checkInNow("manual") }
        val now = clock()
        val record =
            CheckInRecord(
                id = now,
                at = now,
                source = CheckInPolicy.manualCheckInSource(),
                deliveredToObserver = observerReached,
            )
        checkInRepository.add(record)
        return ManualCheckInResult(
            record = record,
            observerReached = observerReached,
            deliveryCopy = CheckInPolicy.deliveryStatus(observerReached),
        )
    }
}
