package dev.sumukh.simplephone.data.repository

import dev.sumukh.simplephone.core.CheckInRecord
import dev.sumukh.simplephone.core.CheckInRepository
import dev.sumukh.simplephone.data.local.LocalStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class CheckInRepositoryImpl(
    private val store: LocalStore,
) : CheckInRepository {
    override val checkIns: Flow<List<CheckInRecord>> = store.checkIns

    override suspend fun add(record: CheckInRecord) {
        store.updateCheckIns { current -> current + record }
    }

    override suspend fun latest(): CheckInRecord? = store.checkIns.first().maxByOrNull { it.at }
}
