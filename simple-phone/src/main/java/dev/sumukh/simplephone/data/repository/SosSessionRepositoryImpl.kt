package dev.sumukh.simplephone.data.repository

import dev.sumukh.simplephone.core.SosSession
import dev.sumukh.simplephone.core.SosSessionRepository
import dev.sumukh.simplephone.data.local.LocalStore
import kotlinx.coroutines.flow.Flow

class SosSessionRepositoryImpl(
    private val store: LocalStore,
) : SosSessionRepository {
    override val session: Flow<SosSession?> = store.sosSession

    override suspend fun set(session: SosSession?) {
        store.setSosSession(session)
    }
}
