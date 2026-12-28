package dev.sumukh.hourly

import dev.sumukh.hourly.core.Health
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthListenersTest {
    @After
    fun tearDown() {
        HealthListeners.clear()
    }

    @Test
    fun notifiesRegisteredListener() {
        val received = mutableListOf<String>()
        val listener =
            HealthListener { health, reasons, lastCheckinAt, fgsRunning ->
                received.add("$health|${reasons.joinToString(";")}|$lastCheckinAt|$fgsRunning")
            }
        HealthListeners.add(listener)
        HealthListeners.notifyChanged(
            health = Health.DEGRADED,
            reasons = listOf("device is in Doze"),
            lastCheckinAt = 42L,
            fgsRunning = true,
        )
        assertEquals(listOf("DEGRADED|device is in Doze|42|true"), received)
    }

    @Test
    fun addingSameListenerTwiceNotifiesOnce() {
        var count = 0
        val listener =
            HealthListener { _, _, _, _ ->
                count += 1
            }
        HealthListeners.add(listener)
        HealthListeners.add(listener)
        HealthListeners.notifyChanged(Health.PROTECTED, emptyList(), 0L, false)
        assertEquals(1, count)
    }

    @Test
    fun removedListenerIsNotNotified() {
        var count = 0
        val listener =
            HealthListener { _, _, _, _ ->
                count += 1
            }
        HealthListeners.add(listener)
        HealthListeners.remove(listener)
        HealthListeners.notifyChanged(Health.PROTECTED, emptyList(), 0L, false)
        assertEquals(0, count)
    }

    @Test
    fun listenerExceptionDoesNotStopOtherListeners() {
        val received = mutableListOf<Health>()
        val throwing =
            HealthListener { _, _, _, _ ->
                error("listener failure")
            }
        val healthy =
            HealthListener { health, _, _, _ ->
                received.add(health)
            }
        HealthListeners.add(throwing)
        HealthListeners.add(healthy)
        HealthListeners.notifyChanged(Health.UNKNOWN, listOf("force stopped"), 7L, false)
        assertEquals(listOf(Health.UNKNOWN), received)
    }

    @Test
    fun clearRemovesAllListeners() {
        var count = 0
        HealthListeners.add(
            HealthListener { _, _, _, _ ->
                count += 1
            },
        )
        HealthListeners.clear()
        HealthListeners.notifyChanged(Health.PROTECTED, emptyList(), 0L, false)
        assertEquals(0, count)
    }

    @Test
    fun notifyWithNoListenersIsSafe() {
        HealthListeners.notifyChanged(Health.PROTECTED, emptyList(), 0L, false)
        assertTrue(true)
    }
}
