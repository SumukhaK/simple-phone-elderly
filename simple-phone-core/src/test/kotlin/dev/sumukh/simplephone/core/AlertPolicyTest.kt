package dev.sumukh.simplephone.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertPolicyTest {
    private val now = 1_000_000L
    private val cooldownMinutes = 60
    private val cooldownMs = 60 * 60_000L

    private fun snapshot(
        state: ProtectionState,
        reasons: List<String> = emptyList(),
        lastCheckInAt: Long? = null,
    ): ProtectionSnapshot =
        ProtectionSnapshot(
            state = state,
            reasons = reasons,
            lastCheckInAt = lastCheckInAt,
            observedAt = now,
        )

    private fun alert(
        kind: AlertKind,
        state: ProtectionState,
        reasons: List<String>,
        at: Long,
    ): AlertEvent =
        AlertEvent(
            at = at,
            kind = kind,
            state = state,
            reasons = reasons,
            delivered = true,
        )

    @Test
    fun firstObservationOfDegradedNotifies() {
        val decision =
            AlertPolicy.evaluate(
                previous = null,
                current = snapshot(ProtectionState.DEGRADED, listOf("device is in Doze")),
                lastAlert = null,
                now = now,
                cooldownMinutes = cooldownMinutes,
                notifyOnRecovery = false,
            )
        assertTrue(decision.shouldNotify)
        assertEquals(AlertKind.DEGRADED, decision.kind)
        assertEquals("device is in Doze", decision.reason)
    }

    @Test
    fun protectedToDegradedNotifies() {
        val decision =
            AlertPolicy.evaluate(
                previous = snapshot(ProtectionState.PROTECTED),
                current = snapshot(ProtectionState.DEGRADED, listOf("battery optimization exemption is missing")),
                lastAlert = null,
                now = now,
                cooldownMinutes = cooldownMinutes,
                notifyOnRecovery = false,
            )
        assertTrue(decision.shouldNotify)
        assertEquals(AlertKind.DEGRADED, decision.kind)
    }

    @Test
    fun degradedReasonChangeNotifies() {
        val previous = snapshot(ProtectionState.DEGRADED, listOf("device is in Doze"))
        val current = snapshot(ProtectionState.DEGRADED, listOf("battery optimization exemption is missing"))
        val lastAlert = alert(AlertKind.DEGRADED, ProtectionState.DEGRADED, previous.reasons, now - 1_000L)
        val decision =
            AlertPolicy.evaluate(
                previous = previous,
                current = current,
                lastAlert = lastAlert,
                now = now,
                cooldownMinutes = cooldownMinutes,
                notifyOnRecovery = false,
            )
        assertTrue(decision.shouldNotify)
        assertEquals(AlertKind.DEGRADED, decision.kind)
    }

    @Test
    fun unchangedDegradedWithinCooldownDoesNotNotify() {
        val current = snapshot(ProtectionState.DEGRADED, listOf("device is in Doze"))
        val lastAlert = alert(AlertKind.DEGRADED, ProtectionState.DEGRADED, current.reasons, now - 1_000L)
        val decision =
            AlertPolicy.evaluate(
                previous = current,
                current = current,
                lastAlert = lastAlert,
                now = now,
                cooldownMinutes = cooldownMinutes,
                notifyOnRecovery = false,
            )
        assertFalse(decision.shouldNotify)
    }

    @Test
    fun unchangedDegradedAfterCooldownNotifies() {
        val current = snapshot(ProtectionState.DEGRADED, listOf("device is in Doze"))
        val lastAlert = alert(AlertKind.DEGRADED, ProtectionState.DEGRADED, current.reasons, now - cooldownMs - 1L)
        val decision =
            AlertPolicy.evaluate(
                previous = current,
                current = current,
                lastAlert = lastAlert,
                now = now,
                cooldownMinutes = cooldownMinutes,
                notifyOnRecovery = false,
            )
        assertTrue(decision.shouldNotify)
        assertEquals(AlertKind.DEGRADED, decision.kind)
    }

    @Test
    fun unknownTransitionNotifies() {
        val decision =
            AlertPolicy.evaluate(
                previous = snapshot(ProtectionState.PROTECTED),
                current = snapshot(ProtectionState.UNKNOWN, listOf("force stopped")),
                lastAlert = null,
                now = now,
                cooldownMinutes = cooldownMinutes,
                notifyOnRecovery = false,
            )
        assertTrue(decision.shouldNotify)
        assertEquals(AlertKind.UNKNOWN, decision.kind)
    }

    @Test
    fun unchangedUnknownWithinCooldownDoesNotNotify() {
        val current = snapshot(ProtectionState.UNKNOWN, listOf("force stopped"))
        val lastAlert = alert(AlertKind.UNKNOWN, ProtectionState.UNKNOWN, current.reasons, now - 1_000L)
        val decision =
            AlertPolicy.evaluate(
                previous = current,
                current = current,
                lastAlert = lastAlert,
                now = now,
                cooldownMinutes = cooldownMinutes,
                notifyOnRecovery = false,
            )
        assertFalse(decision.shouldNotify)
    }

    @Test
    fun missedCheckInUsesMissedKind() {
        val decision =
            AlertPolicy.evaluate(
                previous = snapshot(ProtectionState.PROTECTED),
                current = snapshot(ProtectionState.DEGRADED, listOf("last check-in is overdue")),
                lastAlert = null,
                now = now,
                cooldownMinutes = cooldownMinutes,
                notifyOnRecovery = false,
            )
        assertTrue(decision.shouldNotify)
        assertEquals(AlertKind.MISSED_CHECK_IN, decision.kind)
    }

    @Test
    fun protectedIsSilentByDefault() {
        val decision =
            AlertPolicy.evaluate(
                previous = snapshot(ProtectionState.DEGRADED, listOf("device is in Doze")),
                current = snapshot(ProtectionState.PROTECTED),
                lastAlert = null,
                now = now,
                cooldownMinutes = cooldownMinutes,
                notifyOnRecovery = false,
            )
        assertFalse(decision.shouldNotify)
    }

    @Test
    fun protectedRecoveryNotifiesWhenOptedIn() {
        val decision =
            AlertPolicy.evaluate(
                previous = snapshot(ProtectionState.DEGRADED, listOf("device is in Doze")),
                current = snapshot(ProtectionState.PROTECTED),
                lastAlert = null,
                now = now,
                cooldownMinutes = cooldownMinutes,
                notifyOnRecovery = true,
            )
        assertTrue(decision.shouldNotify)
        assertEquals(AlertKind.RECOVERY, decision.kind)
    }

    @Test
    fun protectedRecoveryRespectsCooldown() {
        val current = snapshot(ProtectionState.PROTECTED)
        val lastAlert = alert(AlertKind.RECOVERY, ProtectionState.PROTECTED, emptyList(), now - 1_000L)
        val decision =
            AlertPolicy.evaluate(
                previous = snapshot(ProtectionState.DEGRADED, listOf("device is in Doze")),
                current = current,
                lastAlert = lastAlert,
                now = now,
                cooldownMinutes = cooldownMinutes,
                notifyOnRecovery = true,
            )
        assertFalse(decision.shouldNotify)
    }

    @Test
    fun unsupportedIsSilent() {
        val decision =
            AlertPolicy.evaluate(
                previous = snapshot(ProtectionState.PROTECTED),
                current = snapshot(ProtectionState.UNSUPPORTED, listOf("Android 13 or older is unsupported (API 33)")),
                lastAlert = null,
                now = now,
                cooldownMinutes = cooldownMinutes,
                notifyOnRecovery = false,
            )
        assertFalse(decision.shouldNotify)
    }

    @Test
    fun sosAndTestAlwaysNotify() {
        val sos = AlertPolicy.forSos(now)
        assertTrue(sos.shouldNotify)
        assertEquals(AlertKind.SOS, sos.kind)

        val test = AlertPolicy.forTest(now)
        assertTrue(test.shouldNotify)
        assertEquals(AlertKind.TEST, test.kind)
    }

    @Test
    fun testAlertDoesNotSuppressRealDegradedAlert() {
        val current = snapshot(ProtectionState.DEGRADED, listOf("device is in Doze"))
        val lastTest = alert(AlertKind.TEST, ProtectionState.DEGRADED, current.reasons, now - 1_000L)
        val decision =
            AlertPolicy.evaluate(
                previous = snapshot(ProtectionState.PROTECTED),
                current = current,
                lastAlert = lastTest,
                now = now,
                cooldownMinutes = cooldownMinutes,
                notifyOnRecovery = false,
            )
        assertTrue(decision.shouldNotify)
        assertEquals(AlertKind.DEGRADED, decision.kind)
    }
}
