package dev.sumukh.simplephone.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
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
import dev.sumukh.simplephone.data.local.LocalStore
import dev.sumukh.simplephone.data.local.SettingsStore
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.File

class RepositoryTest {
    private lateinit var tempFile: File
    private lateinit var scope: CoroutineScope
    private lateinit var localStore: LocalStore
    private lateinit var settingsStore: SettingsStore

    @Before
    fun setUp() {
        tempFile = File.createTempFile("repository-test", ".preferences_pb")
        tempFile.delete()
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val dataStore: DataStore<Preferences> =
            DataStoreFactory.create(
                storage =
                    OkioStorage(
                        fileSystem = FileSystem.SYSTEM,
                        serializer = PreferencesSerializer,
                        producePath = { tempFile.toOkioPath() },
                    ),
                scope = scope,
            )
        localStore = LocalStore(dataStore)
        settingsStore = SettingsStore(dataStore)
    }

    @After
    fun tearDown() {
        scope.cancel()
        tempFile.delete()
    }

    @Test
    fun contactRepositoryAddsReplacesAndRemoves() =
        runBlocking {
            val repository = ContactRepositoryImpl(localStore)
            val first = Contact(id = "1", name = "Meera", phoneNumber = "+919800000000", isEmergency = true)
            val second = Contact(id = "2", name = "Ravi", phoneNumber = "+919900000000")
            repository.add(first)
            repository.add(second)
            assertEquals(listOf(first, second), repository.contacts.first())

            repository.add(first.copy(name = "Meera Updated"))
            val updated = repository.contacts.first().first { it.id == "1" }
            assertEquals("Meera Updated", updated.name)

            repository.remove("2")
            assertEquals(listOf("1"), repository.contacts.first().map { it.id })

            repository.replaceAll(listOf(second))
            assertEquals(listOf(second), repository.contacts.first())
        }

    @Test
    fun allowedAppRepositoryReplacesAll() =
        runBlocking {
            val repository = AllowedAppRepositoryImpl(localStore)
            val apps = listOf(AllowedApp(packageName = "com.example.phone", label = "Phone"))
            repository.replaceAll(apps)
            assertEquals(apps, repository.allowedApps.first())
        }

    @Test
    fun checkInRepositoryAddsAndReturnsLatest() =
        runBlocking {
            val repository = CheckInRepositoryImpl(localStore)
            assertNull(repository.latest())
            val older = CheckInRecord(id = 1L, at = 100L, source = CheckInSource.MANUAL, deliveredToObserver = true)
            val newer = CheckInRecord(id = 2L, at = 200L, source = CheckInSource.ENGINE, deliveredToObserver = false)
            repository.add(newer)
            repository.add(older)
            assertEquals(newer, repository.latest())
        }

    @Test
    fun alertRepositoryAddsAndReturnsLatest() =
        runBlocking {
            val repository = AlertRepositoryImpl(localStore)
            assertNull(repository.latest())
            val older = AlertEvent(id = 1L, at = 100L, kind = AlertKind.TEST)
            val newer = AlertEvent(id = 2L, at = 200L, kind = AlertKind.DEGRADED, delivered = true)
            repository.add(older)
            repository.add(newer)
            assertEquals(newer, repository.latest())
        }

    @Test
    fun healthEventRepositoryAdds() =
        runBlocking {
            val repository = HealthEventRepositoryImpl(localStore)
            val event = HealthEvent(at = 100L, state = ProtectionState.PROTECTED)
            repository.add(event)
            assertEquals(listOf(event), repository.healthEvents.first())
        }

    @Test
    fun sentMessageRepositoryAdds() =
        runBlocking {
            val repository = SentMessageRepositoryImpl(localStore)
            val message =
                SentMessage(
                    id = 1L,
                    at = 100L,
                    contactId = "1",
                    contactName = "Meera",
                    phoneNumber = "+919800000000",
                    body = "Hello",
                    deliveredDirectly = true,
                )
            repository.add(message)
            assertEquals(listOf(message), repository.messages.first())
        }

    @Test
    fun sosSessionRepositorySetsAndClears() =
        runBlocking {
            val repository = SosSessionRepositoryImpl(localStore)
            assertNull(repository.session.first())
            val session = SosSession(startedAt = 100L, phase = SosPhase.COUNTDOWN, secondsRemaining = 4)
            repository.set(session)
            assertEquals(session, repository.session.first())
            repository.set(null)
            assertNull(repository.session.first())
        }

    @Test
    fun setupStateRepositorySetsAndClears() =
        runBlocking {
            val repository = SetupStateRepositoryImpl(localStore)
            assertNull(repository.state.first())
            val state = SetupState(step = SetupStep.APPS)
            repository.set(state)
            assertEquals(state, repository.state.first())
            repository.set(null)
            assertNull(repository.state.first())
        }

    @Test
    fun settingsRepositoryDelegates() =
        runBlocking {
            val repository = SettingsRepositoryImpl(settingsStore)
            repository.updateSettings { it.copy(languageTag = "kn") }
            assertEquals("kn", repository.settings.first().languageTag)
            repository.setCaregiverLockoutUntil(500L)
            assertEquals(500L, repository.caregiverLockoutUntil.first())
            repository.setLastForceStopNoticeAt(600L)
            assertEquals(600L, repository.lastForceStopNoticeAt.first())
        }
}
