package dev.sumukh.simplephone.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.sumukh.simplephone.core.AlertEvent
import dev.sumukh.simplephone.core.AlertKind
import dev.sumukh.simplephone.core.AllowedApp
import dev.sumukh.simplephone.core.CheckInRecord
import dev.sumukh.simplephone.core.CheckInSource
import dev.sumukh.simplephone.core.Contact
import dev.sumukh.simplephone.core.HealthEvent
import dev.sumukh.simplephone.core.ProtectionState
import dev.sumukh.simplephone.core.SentMessage
import dev.sumukh.simplephone.core.SetupState
import dev.sumukh.simplephone.core.SetupStep
import dev.sumukh.simplephone.core.SosPhase
import dev.sumukh.simplephone.core.SosSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.File

class LocalStoreTest {
    private lateinit var tempFile: File
    private lateinit var scope: CoroutineScope
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var store: LocalStore

    @Before
    fun setUp() {
        tempFile = File.createTempFile("local-test", ".preferences_pb")
        tempFile.delete()
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        dataStore =
            DataStoreFactory.create(
                storage =
                    OkioStorage(
                        fileSystem = FileSystem.SYSTEM,
                        serializer = PreferencesSerializer,
                        producePath = { tempFile.toOkioPath() },
                    ),
                scope = scope,
            )
        store = LocalStore(dataStore)
    }

    @After
    fun tearDown() {
        scope.cancel()
        tempFile.delete()
    }

    @Test
    fun collectionsStartEmpty() =
        runBlocking {
            assertEquals(emptyList<Contact>(), store.contacts.first())
            assertEquals(emptyList<AllowedApp>(), store.allowedApps.first())
            assertEquals(emptyList<CheckInRecord>(), store.checkIns.first())
            assertEquals(emptyList<AlertEvent>(), store.alertEvents.first())
            assertEquals(emptyList<HealthEvent>(), store.healthEvents.first())
            assertEquals(emptyList<SentMessage>(), store.sentMessages.first())
            assertEquals(null, store.sosSession.first())
            assertEquals(null, store.setupState.first())
        }

    @Test
    fun contactsRoundTrip() =
        runBlocking {
            val contacts =
                listOf(
                    Contact(id = "1", name = "Meera", phoneNumber = "+919800000000", isEmergency = true),
                    Contact(id = "2", name = "Ravi", phoneNumber = "+919900000000", priority = 1),
                )
            store.updateContacts { contacts }
            assertEquals(contacts, store.contacts.first())
        }

    @Test
    fun allowedAppsRoundTrip() =
        runBlocking {
            val apps = listOf(AllowedApp(packageName = "com.example.phone", label = "Phone", order = 0))
            store.updateAllowedApps { apps }
            assertEquals(apps, store.allowedApps.first())
        }

    @Test
    fun checkInsRoundTrip() =
        runBlocking {
            val records =
                listOf(
                    CheckInRecord(id = 1L, at = 100L, source = CheckInSource.MANUAL, deliveredToObserver = true),
                    CheckInRecord(id = 2L, at = 200L, source = CheckInSource.ENGINE, deliveredToObserver = false),
                )
            store.updateCheckIns { records }
            assertEquals(records, store.checkIns.first())
        }

    @Test
    fun alertEventsRoundTrip() =
        runBlocking {
            val events =
                listOf(
                    AlertEvent(
                        id = 1L,
                        at = 100L,
                        kind = AlertKind.DEGRADED,
                        state = ProtectionState.DEGRADED,
                        reasons = listOf("device is in Doze"),
                        delivered = true,
                    ),
                )
            store.updateAlertEvents { events }
            assertEquals(events, store.alertEvents.first())
        }

    @Test
    fun healthEventsRoundTrip() =
        runBlocking {
            val events =
                listOf(
                    HealthEvent(
                        at = 100L,
                        state = ProtectionState.PROTECTED,
                        foregroundServiceRunning = true,
                    ),
                )
            store.updateHealthEvents { events }
            assertEquals(events, store.healthEvents.first())
        }

    @Test
    fun sentMessagesRoundTrip() =
        runBlocking {
            val messages =
                listOf(
                    SentMessage(
                        id = 1L,
                        at = 100L,
                        contactId = "1",
                        contactName = "Meera",
                        phoneNumber = "+919800000000",
                        body = "Are you okay?",
                        deliveredDirectly = true,
                    ),
                )
            store.updateSentMessages { messages }
            assertEquals(messages, store.sentMessages.first())
        }

    @Test
    fun sosSessionRoundTripAndClear() =
        runBlocking {
            val session = SosSession(startedAt = 100L, phase = SosPhase.COUNTDOWN, secondsRemaining = 3, testMode = true)
            store.setSosSession(session)
            assertEquals(session, store.sosSession.first())
            store.setSosSession(null)
            assertEquals(null, store.sosSession.first())
        }

    @Test
    fun setupStateRoundTripAndClear() =
        runBlocking {
            val state = SetupState(step = SetupStep.PIN, completedSteps = setOf(SetupStep.WELCOME, SetupStep.LANGUAGE))
            store.setSetupState(state)
            assertEquals(state, store.setupState.first())
            store.setSetupState(null)
            assertEquals(null, store.setupState.first())
        }

    @Test
    fun malformedJsonFallsBackToEmptyList() =
        runBlocking {
            dataStore.edit { prefs ->
                prefs[stringPreferencesKey("contacts")] = "not valid json"
            }
            assertEquals(emptyList<Contact>(), store.contacts.first())
        }
}
