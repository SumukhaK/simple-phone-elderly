package dev.sumukh.simplephone.core

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class HealthEventTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun healthEventRoundTripsThroughJson() {
        val event =
            HealthEvent(
                at = 1_700_000_000_000L,
                state = ProtectionState.DEGRADED,
                reasons = listOf("device is in Doze", "battery optimization exemption is missing"),
                foregroundServiceRunning = true,
            )
        val encoded = json.encodeToString(event)
        val decoded = json.decodeFromString<HealthEvent>(encoded)
        assertEquals(event, decoded)
    }

    @Test
    fun healthEventDefaultsAreSerializable() {
        val event = HealthEvent(at = 42L, state = ProtectionState.PROTECTED)
        val decoded = json.decodeFromString<HealthEvent>(json.encodeToString(event))
        assertEquals(emptyList<String>(), decoded.reasons)
        assertEquals(false, decoded.foregroundServiceRunning)
    }
}
