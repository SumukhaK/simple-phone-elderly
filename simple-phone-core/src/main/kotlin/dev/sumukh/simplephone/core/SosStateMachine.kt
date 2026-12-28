package dev.sumukh.simplephone.core

/** Pure SOS state machine. */
object SosStateMachine {
    const val COUNTDOWN_SECONDS = 5

    fun start(testMode: Boolean = false): SosState = SosState.Countdown(secondsRemaining = COUNTDOWN_SECONDS, testMode = testMode)

    fun tick(state: SosState): SosState =
        when (state) {
            is SosState.Countdown ->
                if (state.secondsRemaining > 0) {
                    state.copy(secondsRemaining = state.secondsRemaining - 1)
                } else {
                    state
                }
            else -> state
        }

    fun cancel(state: SosState): SosState =
        when (state) {
            SosState.Idle,
            SosState.Cancelled,
            is SosState.Completed,
            is SosState.Failed,
            -> state
            is SosState.Countdown,
            is SosState.Calling,
            is SosState.SmsSent,
            -> SosState.Cancelled
        }

    fun onCallStarted(
        contact: Contact,
        testMode: Boolean = false,
    ): SosState = SosState.Calling(contact = contact, testMode = testMode)

    fun onCallFailed(reason: String): SosState = SosState.Failed(reason = reason)

    fun onSmsSent(
        contacts: List<Contact>,
        locationIncluded: Boolean,
        testMode: Boolean = false,
    ): SosState =
        SosState.SmsSent(
            contacts = contacts,
            locationIncluded = locationIncluded,
            testMode = testMode,
        )

    fun onCompleted(
        callAttempted: Boolean,
        smsAttempted: Boolean,
        testMode: Boolean = false,
    ): SosState =
        SosState.Completed(
            callAttempted = callAttempted,
            smsAttempted = smsAttempted,
            testMode = testMode,
        )

    fun onFailed(reason: String): SosState = SosState.Failed(reason = reason)

    fun resume(state: SosState): SosState = state

    fun isInProgress(state: SosState): Boolean = state is SosState.Countdown || state is SosState.Calling || state is SosState.SmsSent

    fun isTerminal(state: SosState): Boolean =
        state is SosState.Idle ||
            state is SosState.Completed ||
            state is SosState.Cancelled ||
            state is SosState.Failed

    fun isTestMode(state: SosState): Boolean =
        when (state) {
            is SosState.Countdown -> state.testMode
            is SosState.Calling -> state.testMode
            is SosState.SmsSent -> state.testMode
            is SosState.Completed -> state.testMode
            else -> false
        }

    fun shouldDispatch(state: SosState): Boolean = state is SosState.Countdown && state.secondsRemaining == 0 && !state.testMode
}
