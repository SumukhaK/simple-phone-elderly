package dev.sumukh.simplephone.data.repository

import dev.sumukh.simplephone.core.AlertEvent
import dev.sumukh.simplephone.core.AlertRepository
import dev.sumukh.simplephone.data.local.LocalStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class AlertRepositoryImpl(
    private val store: LocalStore,
) : AlertRepository {
    override val alerts: Flow<List<AlertEvent>> = store.alertEvents

    override suspend fun add(event: AlertEvent) {
        store.updateAlertEvents { current -> current + event }
    }

    override suspend fun latest(): AlertEvent? = store.alertEvents.first().maxByOrNull { it.at }
}
