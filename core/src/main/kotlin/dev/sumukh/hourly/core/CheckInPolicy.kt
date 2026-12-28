package dev.sumukh.hourly.core

/** Pure due-check gate matching the engine's check-in behavior. */
object CheckInPolicy {
    fun shouldCheckIn(
        lastCheckInAt: Long,
        now: Long,
        intervalMs: Long,
        toleranceMs: Long,
        statusChanged: Boolean,
    ): Boolean =
        lastCheckInAt == 0L ||
            now - lastCheckInAt >= intervalMs - toleranceMs ||
            statusChanged
}
