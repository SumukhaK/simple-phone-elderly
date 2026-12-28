package dev.sumukh.simplephone.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dev.sumukh.hourly.HourlyManager
import dev.sumukh.simplephone.core.AlertRepository
import dev.sumukh.simplephone.core.AllowedAppRepository
import dev.sumukh.simplephone.core.AppLauncher
import dev.sumukh.simplephone.core.CallGateway
import dev.sumukh.simplephone.core.CheckInRepository
import dev.sumukh.simplephone.core.ContactRepository
import dev.sumukh.simplephone.core.ContactUseCases
import dev.sumukh.simplephone.core.ContactsGateway
import dev.sumukh.simplephone.core.EngineGateway
import dev.sumukh.simplephone.core.HealthEventRepository
import dev.sumukh.simplephone.core.LocationGateway
import dev.sumukh.simplephone.core.NotificationAlertSender
import dev.sumukh.simplephone.core.PermissionGateway
import dev.sumukh.simplephone.core.RoleGateway
import dev.sumukh.simplephone.core.SentMessageRepository
import dev.sumukh.simplephone.core.SettingsRepository
import dev.sumukh.simplephone.core.SetupStateRepository
import dev.sumukh.simplephone.core.SmsAlertSender
import dev.sumukh.simplephone.core.SmsGateway
import dev.sumukh.simplephone.core.SosSessionRepository
import dev.sumukh.simplephone.data.local.LocalStore
import dev.sumukh.simplephone.data.local.SettingsStore
import dev.sumukh.simplephone.data.platform.AlertDispatcher
import dev.sumukh.simplephone.data.platform.AndroidAppLauncher
import dev.sumukh.simplephone.data.platform.AndroidCallGateway
import dev.sumukh.simplephone.data.platform.AndroidContactsGateway
import dev.sumukh.simplephone.data.platform.AndroidLocationGateway
import dev.sumukh.simplephone.data.platform.AndroidNotificationAlertSender
import dev.sumukh.simplephone.data.platform.AndroidPermissionGateway
import dev.sumukh.simplephone.data.platform.AndroidRoleGateway
import dev.sumukh.simplephone.data.platform.AndroidSmsAlertSender
import dev.sumukh.simplephone.data.platform.AndroidSmsGateway
import dev.sumukh.simplephone.data.platform.HourlyManagerAdapter
import dev.sumukh.simplephone.data.repository.AlertRepositoryImpl
import dev.sumukh.simplephone.data.repository.AllowedAppRepositoryImpl
import dev.sumukh.simplephone.data.repository.CheckInRepositoryImpl
import dev.sumukh.simplephone.data.repository.ContactRepositoryImpl
import dev.sumukh.simplephone.data.repository.HealthEventRepositoryImpl
import dev.sumukh.simplephone.data.repository.SentMessageRepositoryImpl
import dev.sumukh.simplephone.data.repository.SettingsRepositoryImpl
import dev.sumukh.simplephone.data.repository.SetupStateRepositoryImpl
import dev.sumukh.simplephone.data.repository.SosSessionRepositoryImpl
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
    val contactUseCases: ContactUseCases = ContactUseCases(contactRepository)
    val allowedAppRepository: AllowedAppRepository = AllowedAppRepositoryImpl(localStore)
    val checkInRepository: CheckInRepository = CheckInRepositoryImpl(localStore)
    val alertRepository: AlertRepository = AlertRepositoryImpl(localStore)
    val healthEventRepository: HealthEventRepository = HealthEventRepositoryImpl(localStore)
    val sentMessageRepository: SentMessageRepository = SentMessageRepositoryImpl(localStore)
    val sosSessionRepository: SosSessionRepository = SosSessionRepositoryImpl(localStore)
    val setupStateRepository: SetupStateRepository = SetupStateRepositoryImpl(localStore)

    val engineGateway: EngineGateway = HourlyManagerAdapter(HourlyManager.get(appContext))
    val callGateway: CallGateway = AndroidCallGateway(appContext)
    val smsGateway: SmsGateway = AndroidSmsGateway(appContext)
    val contactsGateway: ContactsGateway = AndroidContactsGateway(appContext)
    val locationGateway: LocationGateway = AndroidLocationGateway(appContext)
    val appLauncher: AppLauncher = AndroidAppLauncher(appContext)
    val notificationAlertSender: NotificationAlertSender = AndroidNotificationAlertSender(appContext)
    val smsAlertSender: SmsAlertSender = AndroidSmsAlertSender(appContext)
    val alertDispatcher: AlertDispatcher =
        AlertDispatcher(
            settingsRepository = settingsRepository,
            alertRepository = alertRepository,
            notificationSender = notificationAlertSender,
            smsSender = smsAlertSender,
        )
    val permissionGateway: PermissionGateway = AndroidPermissionGateway(appContext)
    val roleGateway: RoleGateway = AndroidRoleGateway(appContext)
}
