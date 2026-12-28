package dev.sumukh.simplephone.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CheckInPolicyTest {
    private val intervalMs = 3_600_000L
    private val toleranceMs = 900_000L
    private val now = 10_000_000L

    @Test
    fun neverCheckedInIsDue() {
        assertTrue(CheckInPolicy.isDue(null, now, intervalMs, toleranceMs, statusChanged = false))
        assertTrue(CheckInPolicy.isDue(0L, now, intervalMs, toleranceMs, statusChanged = false))
    }

    @Test
    fun statusChangedIsDueEvenWhenRecentlyCheckedIn() {
        assertTrue(CheckInPolicy.isDue(now - 1_000L, now, intervalMs, toleranceMs, statusChanged = true))
    }

    @Test
    fun dueAtIntervalMinusToleranceBoundary() {
        val boundary = intervalMs - toleranceMs
        assertTrue(CheckInPolicy.isDue(now - boundary, now, intervalMs, toleranceMs, statusChanged = false))
    }

    @Test
    fun notDueBeforeIntervalMinusTolerance() {
        val justBefore = intervalMs - toleranceMs - 1L
        assertFalse(CheckInPolicy.isDue(now - justBefore, now, intervalMs, toleranceMs, statusChanged = false))
    }

    @Test
    fun manualCheckInSourceIsManual() {
        assertEquals(CheckInSource.MANUAL, CheckInPolicy.manualCheckInSource())
    }

    @Test
    fun deliveryStatusReflectsObserverReachability() {
        assertEquals(CheckInPolicy.DELIVERED_COPY, CheckInPolicy.deliveryStatus(observerReached = true))
        assertEquals(CheckInPolicy.SAVED_ONLY_COPY, CheckInPolicy.deliveryStatus(observerReached = false))
    }
}
