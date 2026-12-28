package dev.sumukh.hourly.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CheckInPolicyTest {
    private val intervalMs = 3_600_000L
    private val toleranceMs = 900_000L
    private val now = 10_000_000L

    @Test
    fun neverCheckedInIsDue() {
        assertTrue(CheckInPolicy.shouldCheckIn(0L, now, intervalMs, toleranceMs, statusChanged = false))
    }

    @Test
    fun dueAtIntervalMinusToleranceBoundary() {
        val boundary = intervalMs - toleranceMs
        assertTrue(CheckInPolicy.shouldCheckIn(now - boundary, now, intervalMs, toleranceMs, statusChanged = false))
    }

    @Test
    fun notDueBeforeIntervalMinusTolerance() {
        val justBefore = intervalMs - toleranceMs - 1L
        assertFalse(CheckInPolicy.shouldCheckIn(now - justBefore, now, intervalMs, toleranceMs, statusChanged = false))
    }

    @Test
    fun statusChangedIsDueEvenWhenRecentlyCheckedIn() {
        assertTrue(CheckInPolicy.shouldCheckIn(now - 1_000L, now, intervalMs, toleranceMs, statusChanged = true))
    }

    @Test
    fun recentCheckInWithoutStatusChangeIsNotDue() {
        assertFalse(CheckInPolicy.shouldCheckIn(now - 1_000L, now, intervalMs, toleranceMs, statusChanged = false))
    }
}
