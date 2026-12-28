package dev.sumukh.simplephone.data.repository

import dev.sumukh.simplephone.core.AllowedApp
import dev.sumukh.simplephone.core.AllowedAppRepository
import dev.sumukh.simplephone.data.local.LocalStore
import kotlinx.coroutines.flow.Flow

class AllowedAppRepositoryImpl(
    private val store: LocalStore,
) : AllowedAppRepository {
    override val allowedApps: Flow<List<AllowedApp>> = store.allowedApps

    override suspend fun replaceAll(apps: List<AllowedApp>) {
        store.updateAllowedApps { apps }
    }
}
