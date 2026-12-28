package dev.sumukh.hourly

import dev.sumukh.hourly.core.Health

/** Receives health and check-in changes from the engine. */
fun interface HealthListener {
    fun onHealthChanged(
        health: Health,
        reasons: List<String>,
        lastCheckinAt: Long,
        fgsRunning: Boolean,
    )
}
