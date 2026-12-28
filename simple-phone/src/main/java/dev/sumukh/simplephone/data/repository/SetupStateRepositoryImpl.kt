package dev.sumukh.simplephone.data.repository

import dev.sumukh.simplephone.core.SetupState
import dev.sumukh.simplephone.core.SetupStateRepository
import dev.sumukh.simplephone.data.local.LocalStore
import kotlinx.coroutines.flow.Flow

class SetupStateRepositoryImpl(
    private val store: LocalStore,
) : SetupStateRepository {
    override val state: Flow<SetupState?> = store.setupState

    override suspend fun set(state: SetupState?) {
        store.setSetupState(state)
    }
}
