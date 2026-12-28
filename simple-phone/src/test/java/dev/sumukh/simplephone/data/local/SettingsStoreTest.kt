package dev.sumukh.simplephone.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import dev.sumukh.simplephone.core.CaregiverSettings
import dev.sumukh.simplephone.core.PinHash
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

class SettingsStoreTest {
    private lateinit var tempFile: File
    private lateinit var scope: CoroutineScope
    private lateinit var store: SettingsStore

    @Before
    fun setUp() {
        tempFile = File.createTempFile("settings-test", ".preferences_pb")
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
        store = SettingsStore(dataStore)
    }

    @After
    fun tearDown() {
        scope.cancel()
        tempFile.delete()
    }

    @Test
    fun defaultsMatchCaregiverSettings() =
        runBlocking {
            assertEquals(CaregiverSettings(), store.settings.first())
            assertNull(store.pinHash.first())
            assertEquals(0L, store.caregiverLockoutUntil.first())
            assertEquals(0L, store.lastForceStopNoticeAt.first())
        }

    @Test
    fun updateSettingsPersistsAllFields() =
        runBlocking {
            store.updateSettings { current ->
                current.copy(
                    languageTag = "kn",
                    fontScale = 1.5f,
                    emergencyNumber = "108",
                    observerUrl = "https://observer.example.com",
                    caregiverAlertSmsEnabled = true,
                    caregiverPhoneNumber = "+919800000000",
                    alertCooldownMinutes = 30,
                    setupCompleted = true,
                )
            }
            val saved = store.settings.first()
            assertEquals("kn", saved.languageTag)
            assertEquals(1.5f, saved.fontScale)
            assertEquals("108", saved.emergencyNumber)
            assertEquals("https://observer.example.com", saved.observerUrl)
            assertEquals(true, saved.caregiverAlertSmsEnabled)
            assertEquals("+919800000000", saved.caregiverPhoneNumber)
            assertEquals(30, saved.alertCooldownMinutes)
            assertEquals(true, saved.setupCompleted)
        }

    @Test
    fun clearingNullableSettingsRemovesThem() =
        runBlocking {
            store.updateSettings { it.copy(observerUrl = "https://observer.example.com", caregiverPhoneNumber = "+911") }
            store.updateSettings { it.copy(observerUrl = null, caregiverPhoneNumber = null) }
            val saved = store.settings.first()
            assertNull(saved.observerUrl)
            assertNull(saved.caregiverPhoneNumber)
        }

    @Test
    fun pinHashRoundTripsAndCanBeCleared() =
        runBlocking {
            val hash =
                PinHash(
                    saltBase64 = "c2FsdA==",
                    hashBase64 = "aGFzaA==",
                    iterations = 120_000,
                    keyLength = 256,
                )
            store.setPinHash(hash)
            assertEquals(hash, store.pinHash.first())
            store.setPinHash(null)
            assertNull(store.pinHash.first())
        }

    @Test
    fun timestampsPersist() =
        runBlocking {
            store.setCaregiverLockoutUntil(123_456L)
            store.setLastForceStopNoticeAt(789_012L)
            assertEquals(123_456L, store.caregiverLockoutUntil.first())
            assertEquals(789_012L, store.lastForceStopNoticeAt.first())
        }
}
