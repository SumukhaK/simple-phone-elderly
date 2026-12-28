package dev.sumukh.simplephone.core

/**
 * Pure caregiver alert policy.
 *
 * Notifies on transitions into DEGRADED/UNKNOWN, on a changed degraded reason set,
 * on a missed check-in, and on SOS/test events. Unchanged states respect the
 * configured cooldown. PROTECTED is silent unless recovery notifications are enabled.
 */
object AlertPolicy {
    private const val MISSED_CHECK_IN_REASON = "last check-in is overdue"
    private const val MILLIS_PER_MINUTE = 60_000L

    fun evaluate(
        previous: ProtectionSnapshot?,
        current: ProtectionSnapshot,
        lastAlert: AlertEvent?,
        now: Long,
        cooldownMinutes: Int,
        notifyOnRecovery: Boolean,
    ): AlertDecision {
        val cooldownMs = cooldownMinutes.coerceAtLeast(0) * MILLIS_PER_MINUTE
        return when (current.state) {
            ProtectionState.UNSUPPORTED -> AlertDecision()
            ProtectionState.PROTECTED ->
                evaluateProtected(previous, current, lastAlert, now, cooldownMs, notifyOnRecovery)
            ProtectionState.DEGRADED ->
                evaluateDegraded(previous, current, lastAlert, now, cooldownMs)
            ProtectionState.UNKNOWN ->
                evaluateUnknown(previous, current, lastAlert, now, cooldownMs)
        }
    }

    fun forSos(now: Long): AlertDecision =
        AlertDecision(
            shouldNotify = true,
            kind = AlertKind.SOS,
            reason = "SOS was triggered at $now",
        )

    fun forTest(now: Long): AlertDecision =
        AlertDecision(
            shouldNotify = true,
            kind = AlertKind.TEST,
            reason = "Test alert at $now",
        )

    private fun evaluateProtected(
        previous: ProtectionSnapshot?,
        current: ProtectionSnapshot,
        lastAlert: AlertEvent?,
        now: Long,
        cooldownMs: Long,
        notifyOnRecovery: Boolean,
    ): AlertDecision {
        val shouldNotify =
            notifyOnRecovery &&
                previous != null &&
                previous.state != ProtectionState.PROTECTED &&
                !isInCooldown(lastAlert, AlertKind.RECOVERY, current, now, cooldownMs)
        return if (shouldNotify) {
            AlertDecision(
                shouldNotify = true,
                kind = AlertKind.RECOVERY,
                reason = "Protection recovered to PROTECTED",
            )
        } else {
            AlertDecision()
        }
    }

    private fun evaluateDegraded(
        previous: ProtectionSnapshot?,
        current: ProtectionSnapshot,
        lastAlert: AlertEvent?,
        now: Long,
        cooldownMs: Long,
    ): AlertDecision {
        val kind =
            if (current.reasons.any { it == MISSED_CHECK_IN_REASON }) {
                AlertKind.MISSED_CHECK_IN
            } else {
                AlertKind.DEGRADED
            }
        val transitioned =
            previous == null ||
                previous.state != ProtectionState.DEGRADED ||
                previous.reasons != current.reasons
        if (!transitioned && isInCooldown(lastAlert, kind, current, now, cooldownMs)) {
            return AlertDecision()
        }
        return AlertDecision(
            shouldNotify = true,
            kind = kind,
            reason = current.reasons.joinToString("; ").ifEmpty { "Protection is degraded" },
        )
    }

    private fun evaluateUnknown(
        previous: ProtectionSnapshot?,
        current: ProtectionSnapshot,
        lastAlert: AlertEvent?,
        now: Long,
        cooldownMs: Long,
    ): AlertDecision {
        val transitioned = previous == null || previous.state != ProtectionState.UNKNOWN
        if (!transitioned && isInCooldown(lastAlert, AlertKind.UNKNOWN, current, now, cooldownMs)) {
            return AlertDecision()
        }
        return AlertDecision(
            shouldNotify = true,
            kind = AlertKind.UNKNOWN,
            reason = current.reasons.joinToString("; ").ifEmpty { "Protection is unknown" },
        )
    }

    private fun isInCooldown(
        lastAlert: AlertEvent?,
        kind: AlertKind,
        current: ProtectionSnapshot,
        now: Long,
        cooldownMs: Long,
    ): Boolean =
        lastAlert != null &&
            lastAlert.kind == kind &&
            lastAlert.state == current.state &&
            lastAlert.reasons == current.reasons &&
            now - lastAlert.at < cooldownMs
}
