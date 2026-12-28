package dev.sumukh.simplephone.core

/** Pure check-in due and delivery policy. */
object CheckInPolicy {
    const val DELIVERED_COPY = "Your family can see you checked in."
    const val SAVED_ONLY_COPY = "Saved on this phone. Not sent yet."

    /**
     * Matches the engine due gate: never checked in, due at interval minus tolerance,
     * or when the reported protection status changed.
     */
    fun isDue(
        lastCheckInAt: Long?,
        now: Long,
        intervalMs: Long,
        toleranceMs: Long,
        statusChanged: Boolean,
    ): Boolean =
        lastCheckInAt == null ||
            lastCheckInAt == 0L ||
            statusChanged ||
            now - lastCheckInAt >= intervalMs - toleranceMs

    fun manualCheckInSource(): CheckInSource = CheckInSource.MANUAL

    fun deliveryStatus(observerReached: Boolean): String = if (observerReached) DELIVERED_COPY else SAVED_ONLY_COPY
}
