package dev.sumukh.simplephone.core

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun protectionSnapshotDefaultsAreConservative() {
        val snapshot = ProtectionSnapshot(state = ProtectionState.DEGRADED)
        assertTrue(snapshot.reasons.isEmpty())
        assertNull(snapshot.lastCheckInAt)
        assertNull(snapshot.nextExpectedAt)
        assertFalse(snapshot.foregroundServiceRunning)
        assertEquals(0L, snapshot.observedAt)
    }

    @Test
    fun contactDefaults() {
        val contact = Contact(id = "1", name = "Meera", phoneNumber = "+919800000000")
        assertFalse(contact.isEmergency)
        assertEquals(0, contact.priority)
        assertNull(contact.photoUri)
    }

    @Test
    fun caregiverSettingsDefaults() {
        val settings = CaregiverSettings()
        assertEquals("en", settings.languageTag)
        assertEquals(1.0f, settings.fontScale)
        assertEquals("112", settings.emergencyNumber)
        assertNull(settings.observerUrl)
        assertFalse(settings.caregiverAlertSmsEnabled)
        assertEquals(60, settings.alertCooldownMinutes)
        assertFalse(settings.setupCompleted)
    }

    @Test
    fun checkInRecordRoundTrip() {
        val record =
            CheckInRecord(
                id = 7L,
                at = 1_700_000_000_000L,
                source = CheckInSource.MANUAL,
                deliveredToObserver = false,
            )
        val encoded = json.encodeToString(record)
        assertEquals(record, json.decodeFromString<CheckInRecord>(encoded))
    }

    @Test
    fun alertEventRoundTrip() {
        val event =
            AlertEvent(
                id = 3L,
                at = 1_700_000_000_000L,
                kind = AlertKind.DEGRADED,
                state = ProtectionState.DEGRADED,
                reasons = listOf("battery optimization exemption is missing"),
                delivered = true,
            )
        val encoded = json.encodeToString(event)
        assertEquals(event, json.decodeFromString<AlertEvent>(encoded))
    }

    @Test
    fun setupStateRoundTrip() {
        val state =
            SetupState(
                step = SetupStep.PIN,
                completedSteps = setOf(SetupStep.WELCOME, SetupStep.LANGUAGE, SetupStep.PERMISSIONS),
            )
        val encoded = json.encodeToString(state)
        assertEquals(state, json.decodeFromString<SetupState>(encoded))
    }

    @Test
    fun protectionSnapshotRoundTrip() {
        val snapshot =
            ProtectionSnapshot(
                state = ProtectionState.PROTECTED,
                reasons = emptyList(),
                lastCheckInAt = 100L,
                nextExpectedAt = 200L,
                foregroundServiceRunning = true,
                observedAt = 150L,
            )
        val encoded = json.encodeToString(snapshot)
        assertEquals(snapshot, json.decodeFromString<ProtectionSnapshot>(encoded))
    }

    @Test
    fun sosStatesCarryTestMode() {
        val countdown = SosState.Countdown(secondsRemaining = 5, testMode = true)
        assertTrue(countdown.testMode)
        assertEquals(5, countdown.secondsRemaining)

        val completed = SosState.Completed(callAttempted = true, smsAttempted = true, testMode = true)
        assertTrue(completed.testMode)
        assertTrue(completed.callAttempted)
        assertTrue(completed.smsAttempted)
    }

    @Test
    fun allowedAppOrderIsPreserved() {
        val apps =
            listOf(
                AllowedApp(packageName = "com.example.phone", label = "Phone", order = 0),
                AllowedApp(packageName = "com.example.clock", label = "Clock", order = 1),
            )
        assertEquals(listOf(0, 1), apps.map { it.order })
    }
}
