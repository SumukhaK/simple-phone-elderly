package dev.sumukh.simplephone.core

import kotlinx.serialization.Serializable

/** A persisted health observation. */
@Serializable
data class HealthEvent(
    val at: Long,
    val state: ProtectionState,
    val reasons: List<String> = emptyList(),
    val foregroundServiceRunning: Boolean = false,
)
