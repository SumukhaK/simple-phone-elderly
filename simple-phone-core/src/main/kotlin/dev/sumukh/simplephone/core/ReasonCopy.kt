package dev.sumukh.simplephone.core

/** The action that can fix a degraded protection reason. */
enum class FixAction {
    OPEN_BATTERY_SETTINGS,
    OPEN_EXACT_ALARM_SETTINGS,
    OPEN_APP_INFO,
    OPEN_APP,
    RE_RUN_PERMISSIONS,
    CHECK_AGAIN,
    LEARN_MORE,
    NONE,
}

/** Plain-language copy for one engine reason. */
data class ReasonCopy(
    val parentText: String,
    val caregiverText: String,
    val fixAction: FixAction,
)

/** Plain-language copy for one protection state. */
data class StatusCopy(
    val parentLabel: String,
    val parentExplanation: String,
    val caregiverLabel: String,
    val caregiverExplanation: String,
)
