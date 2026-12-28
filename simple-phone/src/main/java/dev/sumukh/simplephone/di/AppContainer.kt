package dev.sumukh.simplephone.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dev.sumukh.simplephone.core.AlertRepository
import dev.sumukh.simplephone.core.AllowedAppRepository
import dev.sumukh.simplephone.core.CheckInRepository
import dev.sumukh.simplephone.core.ContactRepository
import dev.sumukh.simplephone.core.HealthEventRepository
import dev.sumukh.simplephone.core.SettingsRepository
import dev.sumukh.simplephone.data.local.LocalStore
import dev.sumukh.simplephone.data.local.SettingsStore
import dev.sumukh.simplephone.data.repository.AlertRepositoryImpl
import dev.sumukh.simplephone.data.repository.AllowedAppRepositoryImpl
import dev.sumukh.simplephone.data.repository.CheckInRepositoryImpl
import dev.sumukh.simplephone.data.repository.ContactRepositoryImpl
import dev.sumukh.simplephone.data.repository.HealthEventRepositoryImpl
import dev.sumukh.simplephone.data.repository.SettingsRepositoryImpl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Manual dependency container. Feature dependencies are added as modules land. */
class AppContainer(
    context: Context,
) {
    val appContext: Context = context.applicationContext

    private val dataStoreScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val settingsDataStore: DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            scope = dataStoreScope,
            produceFile = { appContext.preferencesDataStoreFile("simple_phone_settings") },
        )

    private val localDataStore: DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            scope = dataStoreScope,
            produceFile = { appContext.preferencesDataStoreFile("simple_phone_local") },
        )

    private val settingsStore = SettingsStore(settingsDataStore)
    private val localStore = LocalStore(localDataStore)

    val settingsRepository: SettingsRepository = SettingsRepositoryImpl(settingsStore)
    val contactRepository: ContactRepository = ContactRepositoryImpl(localStore)
    val allowedAppRepository: AllowedAppRepository = AllowedAppRepositoryImpl(localStore)
    val checkInRepository: CheckInRepository = CheckInRepositoryImpl(localStore)
    val alertRepository: AlertRepository = AlertRepositoryImpl(localStore)
    val healthEventRepository: HealthEventRepository = HealthEventRepositoryImpl(localStore)
}
