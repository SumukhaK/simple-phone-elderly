package dev.sumukh.simplephone.core

import dev.sumukh.hourly.core.Health

/**
 * Pure mapping from the engine's truth to the app's UI state.
 *
 * The mapper never upgrades a state: `PROTECTED` is returned only when the engine
 * reports `Health.PROTECTED` and the reason list is empty.
 */
object ProtectionStateMapper {
    fun map(
        health: Health,
        reasons: List<String>,
        lastCheckInAt: Long?,
        nextExpectedAt: Long?,
        foregroundServiceRunning: Boolean,
        observedAt: Long,
    ): ProtectionSnapshot {
        val state =
            when {
                health == Health.UNSUPPORTED -> ProtectionState.UNSUPPORTED
                health == Health.UNKNOWN -> ProtectionState.UNKNOWN
                health == Health.PROTECTED && reasons.isEmpty() -> ProtectionState.PROTECTED
                else -> ProtectionState.DEGRADED
            }
        return ProtectionSnapshot(
            state = state,
            reasons = reasons,
            lastCheckInAt = lastCheckInAt,
            nextExpectedAt = nextExpectedAt,
            foregroundServiceRunning = foregroundServiceRunning,
            observedAt = observedAt,
        )
    }

    fun map(
        health: ProtectionState,
        reasons: List<String>,
        lastCheckInAt: Long?,
        nextExpectedAt: Long?,
        foregroundServiceRunning: Boolean,
        observedAt: Long,
    ): ProtectionSnapshot {
        val state =
            when {
                health == ProtectionState.UNSUPPORTED -> ProtectionState.UNSUPPORTED
                health == ProtectionState.UNKNOWN -> ProtectionState.UNKNOWN
                health == ProtectionState.PROTECTED && reasons.isEmpty() -> ProtectionState.PROTECTED
                else -> ProtectionState.DEGRADED
            }
        return ProtectionSnapshot(
            state = state,
            reasons = reasons,
            lastCheckInAt = lastCheckInAt,
            nextExpectedAt = nextExpectedAt,
            foregroundServiceRunning = foregroundServiceRunning,
            observedAt = observedAt,
        )
    }

    fun statusCopy(state: ProtectionState): StatusCopy =
        when (state) {
            ProtectionState.PROTECTED ->
                StatusCopy(
                    parentLabel = "Protected",
                    parentExplanation = "Your phone checks in every hour.",
                    caregiverLabel = "Protected",
                    caregiverExplanation = "Engine reports no lost protection.",
                )
            ProtectionState.DEGRADED ->
                StatusCopy(
                    parentLabel = "Needs attention",
                    parentExplanation = "Some protection is off. Ask your family to help.",
                    caregiverLabel = "Degraded",
                    caregiverExplanation = "One or more protection checks need attention.",
                )
            ProtectionState.UNKNOWN ->
                StatusCopy(
                    parentLabel = "Unknown",
                    parentExplanation = "The phone cannot confirm protection right now.",
                    caregiverLabel = "Unknown",
                    caregiverExplanation = "The app cannot confirm protection. An outside observer can notice silence.",
                )
            ProtectionState.UNSUPPORTED ->
                StatusCopy(
                    parentLabel = "Not supported",
                    parentExplanation = "This Android version is not supported for hourly check-ins. Calls still work.",
                    caregiverLabel = "Unsupported",
                    caregiverExplanation = "Hourly check-in needs Android 14 (API 34) or newer.",
                )
        }

    fun mapReason(reason: String): ReasonCopy =
        when {
            reason == "background restricted by user" ->
                ReasonCopy(
                    parentText = "The phone is limiting this app.",
                    caregiverText = "Background activity is restricted for this app.",
                    fixAction = FixAction.OPEN_APP_INFO,
                )
            reason == "restricted standby bucket" ->
                ReasonCopy(
                    parentText = "The phone is limiting check-ins.",
                    caregiverText = "The app is in the restricted standby bucket.",
                    fixAction = FixAction.OPEN_APP,
                )
            reason == "device is in Doze" ->
                ReasonCopy(
                    parentText = "The phone is resting. Check-ins may be late.",
                    caregiverText = "Device is in Doze; while-idle alarms are limited.",
                    fixAction = FixAction.NONE,
                )
            reason == "battery optimization exemption is missing" ->
                ReasonCopy(
                    parentText = "The phone may pause check-ins.",
                    caregiverText = "Battery optimization is on for this app.",
                    fixAction = FixAction.OPEN_BATTERY_SETTINGS,
                )
            reason == "exact alarms are not allowed; inexact fallback only" ->
                ReasonCopy(
                    parentText = "Reminders may be late.",
                    caregiverText = "Exact alarms are off; inexact fallback only.",
                    fixAction = FixAction.OPEN_EXACT_ALARM_SETTINGS,
                )
            reason == "dataSync foreground-service time limit reached" ->
                ReasonCopy(
                    parentText = "The phone paused background check-ins.",
                    caregiverText = "dataSync FGS 6h/24h limit reached.",
                    fixAction = FixAction.OPEN_APP,
                )
            reason == "system update detected (Build.FINGERPRINT changed)" ->
                ReasonCopy(
                    parentText = "The phone was updated. Check-ins were rechecked.",
                    caregiverText = "Build.FINGERPRINT changed; permissions may have reset.",
                    fixAction = FixAction.RE_RUN_PERMISSIONS,
                )
            reason == "last check-in is overdue" ->
                ReasonCopy(
                    parentText = "Check-in is late.",
                    caregiverText = "Last check-in is overdue.",
                    fixAction = FixAction.CHECK_AGAIN,
                )
            reason == "force stopped: the app cannot recover; only outside detection can report it" ->
                ReasonCopy(
                    parentText = "The app was stopped. Ask your family to open it.",
                    caregiverText = "Force stop detected; only outside detection can report it.",
                    fixAction = FixAction.OPEN_APP,
                )
            reason.startsWith("untested Android version") ->
                ReasonCopy(
                    parentText = "This Android version is not tested yet.",
                    caregiverText = reason,
                    fixAction = FixAction.LEARN_MORE,
                )
            reason.startsWith("Android 13 or older is unsupported") ->
                ReasonCopy(
                    parentText = "This Android version is not supported for hourly check-ins.",
                    caregiverText = reason,
                    fixAction = FixAction.LEARN_MORE,
                )
            else ->
                ReasonCopy(
                    parentText = "Something needs attention.",
                    caregiverText = reason,
                    fixAction = FixAction.CHECK_AGAIN,
                )
        }

    fun mapReasons(reasons: List<String>): List<ReasonCopy> = reasons.map(::mapReason)
}
