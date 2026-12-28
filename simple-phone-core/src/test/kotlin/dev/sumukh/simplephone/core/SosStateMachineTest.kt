package dev.sumukh.simplephone.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SosStateMachineTest {
    private val primary = Contact(id = "1", name = "Meera", phoneNumber = "+919800000000", isEmergency = true)
    private val secondary = Contact(id = "2", name = "Ravi", phoneNumber = "+919900000000", isEmergency = true)

    @Test
    fun startBeginsAtFiveSeconds() {
        val state = SosStateMachine.start()
        assertEquals(SosState.Countdown(secondsRemaining = 5, testMode = false), state)
        assertTrue(SosStateMachine.isInProgress(state))
        assertFalse(SosStateMachine.isTerminal(state))
    }

    @Test
    fun tickCountsDownToZeroAndStops() {
        var state: SosState = SosStateMachine.start()
        for (expected in 4 downTo 0) {
            state = SosStateMachine.tick(state)
            assertEquals(SosState.Countdown(secondsRemaining = expected, testMode = false), state)
        }
        assertEquals(SosState.Countdown(secondsRemaining = 0, testMode = false), SosStateMachine.tick(state))
        assertTrue(SosStateMachine.shouldDispatch(state))
    }

    @Test
    fun cancelDuringCountdownProducesCancelled() {
        val state = SosStateMachine.cancel(SosStateMachine.start())
        assertEquals(SosState.Cancelled, state)
        assertFalse(SosStateMachine.shouldDispatch(state))
    }

    @Test
    fun cancelDuringCallingProducesCancelled() {
        val calling = SosStateMachine.onCallStarted(primary)
        assertEquals(SosState.Cancelled, SosStateMachine.cancel(calling))
    }

    @Test
    fun cancelDuringSmsProducesCancelled() {
        val sms = SosStateMachine.onSmsSent(listOf(primary, secondary), locationIncluded = true)
        assertEquals(SosState.Cancelled, SosStateMachine.cancel(sms))
    }

    @Test
    fun cancelOnIdleStaysIdle() {
        assertEquals(SosState.Idle, SosStateMachine.cancel(SosState.Idle))
    }

    @Test
    fun cancelOnTerminalStaysTerminal() {
        val completed = SosStateMachine.onCompleted(callAttempted = true, smsAttempted = true)
        assertEquals(completed, SosStateMachine.cancel(completed))

        val failed = SosStateMachine.onFailed("no emergency contact")
        assertEquals(failed, SosStateMachine.cancel(failed))

        assertEquals(SosState.Cancelled, SosStateMachine.cancel(SosState.Cancelled))
    }

    @Test
    fun testModeIsCarriedThroughStates() {
        val countdown = SosStateMachine.start(testMode = true)
        assertTrue(SosStateMachine.isTestMode(countdown))
        assertFalse(SosStateMachine.shouldDispatch(SosState.Countdown(0, testMode = true)))

        val calling = SosStateMachine.onCallStarted(primary, testMode = true)
        assertTrue(SosStateMachine.isTestMode(calling))

        val sms = SosStateMachine.onSmsSent(listOf(primary), locationIncluded = false, testMode = true)
        assertTrue(SosStateMachine.isTestMode(sms))

        val completed = SosStateMachine.onCompleted(true, true, testMode = true)
        assertTrue(SosStateMachine.isTestMode(completed))
    }

    @Test
    fun callAndSmsTransitions() {
        val calling = SosStateMachine.onCallStarted(primary)
        assertEquals(SosState.Calling(primary, testMode = false), calling)

        val sms = SosStateMachine.onSmsSent(listOf(primary, secondary), locationIncluded = true)
        assertEquals(
            SosState.SmsSent(
                contacts = listOf(primary, secondary),
                locationIncluded = true,
                testMode = false,
            ),
            sms,
        )
    }

    @Test
    fun callFailureProducesFailed() {
        val failed = SosStateMachine.onCallFailed("no dialer")
        assertEquals(SosState.Failed("no dialer"), failed)
        assertTrue(SosStateMachine.isTerminal(failed))
    }

    @Test
    fun completionCarriesAttempts() {
        val completed = SosStateMachine.onCompleted(callAttempted = true, smsAttempted = false)
        assertEquals(
            SosState.Completed(callAttempted = true, smsAttempted = false, testMode = false),
            completed,
        )
        assertTrue(SosStateMachine.isTerminal(completed))
    }

    @Test
    fun resumePreservesInProgressState() {
        val countdown = SosState.Countdown(secondsRemaining = 3, testMode = false)
        assertEquals(countdown, SosStateMachine.resume(countdown))

        val calling = SosStateMachine.onCallStarted(primary)
        assertEquals(calling, SosStateMachine.resume(calling))

        val sms = SosStateMachine.onSmsSent(listOf(primary), locationIncluded = false)
        assertEquals(sms, SosStateMachine.resume(sms))
    }

    @Test
    fun shouldDispatchOnlyAtZeroAndNotTestMode() {
        assertFalse(SosStateMachine.shouldDispatch(SosState.Countdown(1)))
        assertTrue(SosStateMachine.shouldDispatch(SosState.Countdown(0)))
        assertFalse(SosStateMachine.shouldDispatch(SosState.Countdown(0, testMode = true)))
        assertFalse(SosStateMachine.shouldDispatch(SosState.Idle))
        assertFalse(SosStateMachine.shouldDispatch(SosStateMachine.onCallStarted(primary)))
    }

    @Test
    fun idleIsTerminalAndNotInProgress() {
        assertTrue(SosStateMachine.isTerminal(SosState.Idle))
        assertFalse(SosStateMachine.isInProgress(SosState.Idle))
        assertFalse(SosStateMachine.isTestMode(SosState.Idle))
    }
}
