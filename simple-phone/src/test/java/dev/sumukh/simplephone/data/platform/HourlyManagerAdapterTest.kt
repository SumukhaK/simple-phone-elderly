package dev.sumukh.simplephone.data.platform

import dev.sumukh.hourly.HealthListener
import dev.sumukh.hourly.core.Health
import dev.sumukh.simplephone.core.HealthListenerCallback
import dev.sumukh.simplephone.core.ProtectionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HourlyManagerAdapterTest {
    private class FakeHourlyEngine : HourlyEngine {
        var started = false
        var stopped = false
        var lastWakeSource: String? = null
        var lastCheckInSource: String? = null
        var checkInResult = true
        var health = Health.PROTECTED
        var reasons = emptyList<String>()
        var lastCheckinAt = 0L
        var fgsRunning = false
        var observerUrl: String? = null
        var forceStopped = false
        val listeners = mutableListOf<HealthListener>()

        override fun start() {
            started = true
        }

        override fun stop() {
            stopped = true
        }

        override fun wakeNow(source: String) {
            lastWakeSource = source
        }

        override fun checkInNow(source: String): Boolean {
            lastCheckInSource = source
            return checkInResult
        }

        override fun health(): Health = health

        override fun reasons(): List<String> = reasons

        override fun lastCheckinAt(): Long = lastCheckinAt

        override fun isForegroundServiceRunning(): Boolean = fgsRunning

        override fun setObserverBaseUrl(url: String) {
            observerUrl = url
        }

        override fun addHealthListener(listener: HealthListener) {
            listeners.add(listener)
        }

        override fun removeHealthListener(listener: HealthListener) {
            listeners.remove(listener)
        }

        override fun wasForceStopped(): Boolean = forceStopped
    }

    private val engine = FakeHourlyEngine()
    private val adapter = HourlyManagerAdapter(engine)

    @Test
    fun delegatesLifecycleAndCheckIn() {
        adapter.start()
        assertTrue(engine.started)
        adapter.stop()
        assertTrue(engine.stopped)
        adapter.wakeNow("test")
        assertEquals("test", engine.lastWakeSource)
        assertTrue(adapter.checkInNow("manual"))
        assertEquals("manual", engine.lastCheckInSource)
    }

    @Test
    fun mapsHealthAndReasons() {
        engine.health = Health.DEGRADED
        engine.reasons = listOf("device is in Doze")
        assertEquals(ProtectionState.DEGRADED, adapter.health())
        assertEquals(listOf("device is in Doze"), adapter.reasons())
    }

    @Test
    fun mapsAllHealthValues() {
        engine.health = Health.PROTECTED
        assertEquals(ProtectionState.PROTECTED, adapter.health())
        engine.health = Health.UNKNOWN
        assertEquals(ProtectionState.UNKNOWN, adapter.health())
        engine.health = Health.UNSUPPORTED
        assertEquals(ProtectionState.UNSUPPORTED, adapter.health())
    }

    @Test
    fun delegatesStatusAndObserverUrl() {
        engine.lastCheckinAt = 123L
        engine.fgsRunning = true
        engine.forceStopped = true
        assertEquals(123L, adapter.lastCheckinAt())
        assertTrue(adapter.isForegroundServiceRunning())
        assertTrue(adapter.wasForceStopped())
        adapter.setObserverBaseUrl("https://observer.example.com")
        assertEquals("https://observer.example.com", engine.observerUrl)
    }

    @Test
    fun forwardsHealthListenerAndRemovesIt() {
        val received = mutableListOf<String>()
        val callback =
            HealthListenerCallback { state, reasons, lastCheckinAt, fgsRunning ->
                received.add("$state|${reasons.joinToString(";")}|$lastCheckinAt|$fgsRunning")
            }
        adapter.addHealthListener(callback)
        assertEquals(1, engine.listeners.size)
        engine.listeners.first().onHealthChanged(Health.DEGRADED, listOf("device is in Doze"), 42L, true)
        assertEquals(listOf("DEGRADED|device is in Doze|42|true"), received)

        adapter.removeHealthListener(callback)
        assertTrue(engine.listeners.isEmpty())
    }

    @Test
    fun checkInFailureIsReturned() {
        engine.checkInResult = false
        assertFalse(adapter.checkInNow("manual"))
    }
}
