package dev.sumukh.hourly

import dev.sumukh.hourly.core.Health
import java.util.concurrent.CopyOnWriteArrayList

/** Thread-safe registry of health listeners. Listener failures never break the engine. */
object HealthListeners {
    private val listeners = CopyOnWriteArrayList<HealthListener>()

    fun add(listener: HealthListener) {
        listeners.addIfAbsent(listener)
    }

    fun remove(listener: HealthListener) {
        listeners.remove(listener)
    }

    fun clear() {
        listeners.clear()
    }

    fun notifyChanged(
        health: Health,
        reasons: List<String>,
        lastCheckinAt: Long,
        fgsRunning: Boolean,
    ) {
        for (listener in listeners) {
            runCatching { listener.onHealthChanged(health, reasons, lastCheckinAt, fgsRunning) }
        }
    }
}
