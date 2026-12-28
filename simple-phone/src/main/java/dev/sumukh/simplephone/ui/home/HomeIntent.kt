package dev.sumukh.simplephone.ui.home

import dev.sumukh.simplephone.core.FixAction

/** User intents on Home and Health details. */
sealed interface HomeIntent {
    data object Refresh : HomeIntent

    data object CheckAgain : HomeIntent

    data class Fix(
        val action: FixAction,
    ) : HomeIntent
}
