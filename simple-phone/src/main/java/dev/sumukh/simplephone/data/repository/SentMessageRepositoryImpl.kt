package dev.sumukh.simplephone.data.repository

import dev.sumukh.simplephone.core.SentMessage
import dev.sumukh.simplephone.core.SentMessageRepository
import dev.sumukh.simplephone.data.local.LocalStore
import kotlinx.coroutines.flow.Flow

class SentMessageRepositoryImpl(
    private val store: LocalStore,
) : SentMessageRepository {
    override val messages: Flow<List<SentMessage>> = store.sentMessages

    override suspend fun add(message: SentMessage) {
        store.updateSentMessages { current -> current + message }
    }
}
