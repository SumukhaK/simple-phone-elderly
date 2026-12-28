package dev.sumukh.simplephone.data.repository

import dev.sumukh.simplephone.core.HealthEvent
import dev.sumukh.simplephone.core.HealthEventRepository
import dev.sumukh.simplephone.data.local.LocalStore
import kotlinx.coroutines.flow.Flow

class HealthEventRepositoryImpl(
    private val store: LocalStore,
) : HealthEventRepository {
    override val healthEvents: Flow<List<HealthEvent>> = store.healthEvents

    override suspend fun add(event: HealthEvent) {
        store.updateHealthEvents { current -> current + event }
    }
}
