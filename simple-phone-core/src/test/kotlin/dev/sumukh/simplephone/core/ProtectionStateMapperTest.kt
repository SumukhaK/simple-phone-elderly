package dev.sumukh.simplephone.core

import dev.sumukh.hourly.core.Bucket
import dev.sumukh.hourly.core.Duty
import dev.sumukh.hourly.core.Health
import dev.sumukh.hourly.core.PlatformState
import dev.sumukh.hourly.core.Strategy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtectionStateMapperTest {
    private val duty = Duty()

    @Test
    fun protectedOnlyWhenEngineProtectedAndNoReasons() {
        val protected =
            ProtectionStateMapper.map(
                health = Health.PROTECTED,
                reasons = emptyList(),
                lastCheckInAt = 100L,
                nextExpectedAt = 200L,
                foregroundServiceRunning = true,
                observedAt = 150L,
            )
        assertEquals(ProtectionState.PROTECTED, protected.state)

        val protectedWithReasons =
            ProtectionStateMapper.map(
                health = Health.PROTECTED,
                reasons = listOf("battery optimization exemption is missing"),
                lastCheckInAt = 100L,
                nextExpectedAt = 200L,
                foregroundServiceRunning = true,
                observedAt = 150L,
            )
        assertNotEquals(ProtectionState.PROTECTED, protectedWithReasons.state)
        assertEquals(ProtectionState.DEGRADED, protectedWithReasons.state)

        val degradedWithoutReasons =
            ProtectionStateMapper.map(
                health = Health.DEGRADED,
                reasons = emptyList(),
                lastCheckInAt = null,
                nextExpectedAt = null,
                foregroundServiceRunning = false,
                observedAt = 0L,
            )
        assertEquals(ProtectionState.DEGRADED, degradedWithoutReasons.state)

        val unknown =
            ProtectionStateMapper.map(
                health = Health.UNKNOWN,
                reasons = listOf("force stopped"),
                lastCheckInAt = null,
                nextExpectedAt = null,
                foregroundServiceRunning = false,
                observedAt = 0L,
            )
        assertEquals(ProtectionState.UNKNOWN, unknown.state)

        val unsupported =
            ProtectionStateMapper.map(
                health = Health.UNSUPPORTED,
                reasons = listOf("Android 13 or older is unsupported (API 33)"),
                lastCheckInAt = null,
                nextExpectedAt = null,
                foregroundServiceRunning = false,
                observedAt = 0L,
            )
        assertEquals(ProtectionState.UNSUPPORTED, unsupported.state)
    }

    @Test
    fun mapsAllStrategyAssessOutputsForSupportedApis() {
        for (api in listOf(34, 35, 36, 37)) {
            val healthy = Strategy.assess(PlatformState(apiLevel = api), duty)
            val mappedHealthy =
                ProtectionStateMapper.map(
                    health = healthy.health,
                    reasons = healthy.reasons,
                    lastCheckInAt = 100L,
                    nextExpectedAt = 200L,
                    foregroundServiceRunning = true,
                    observedAt = 150L,
                )
            assertEquals(ProtectionState.PROTECTED, mappedHealthy.state)

            val lostStates =
                buildList {
                    add(PlatformState(apiLevel = api, bucket = Bucket.RESTRICTED))
                    add(PlatformState(apiLevel = api, backgroundRestricted = true))
                    add(PlatformState(apiLevel = api, batteryExempt = false))
                    add(PlatformState(apiLevel = api, dozing = true))
                    add(PlatformState(apiLevel = api, fingerprintChanged = true))
                    add(PlatformState(apiLevel = api, exactAlarmAllowed = false))
                    if (api >= 35) {
                        add(PlatformState(apiLevel = api, fgsTimedOut = true))
                    }
                    add(
                        PlatformState(
                            apiLevel = api,
                            lastCheckinAgeMs = duty.intervalMs + duty.toleranceMs + 1,
                        ),
                    )
                }
            for (state in lostStates) {
                val assessment = Strategy.assess(state, duty)
                val mapped =
                    ProtectionStateMapper.map(
                        health = assessment.health,
                        reasons = assessment.reasons,
                        lastCheckInAt = 100L,
                        nextExpectedAt = 200L,
                        foregroundServiceRunning = true,
                        observedAt = 150L,
                    )
                assertNotEquals(ProtectionState.PROTECTED, mapped.state)
                assertEquals(ProtectionState.DEGRADED, mapped.state)
                assertTrue(mapped.reasons.isNotEmpty())
            }
        }
    }

    @Test
    fun mapsUnsupportedAndUntestedVersions() {
        val api33 = Strategy.assess(PlatformState(apiLevel = 33), duty)
        val mapped33 =
            ProtectionStateMapper.map(
                health = api33.health,
                reasons = api33.reasons,
                lastCheckInAt = null,
                nextExpectedAt = null,
                foregroundServiceRunning = false,
                observedAt = 0L,
            )
        assertEquals(ProtectionState.UNSUPPORTED, mapped33.state)

        val api38 = Strategy.assess(PlatformState(apiLevel = 38), duty)
        val mapped38 =
            ProtectionStateMapper.map(
                health = api38.health,
                reasons = api38.reasons,
                lastCheckInAt = null,
                nextExpectedAt = null,
                foregroundServiceRunning = false,
                observedAt = 0L,
            )
        assertEquals(ProtectionState.DEGRADED, mapped38.state)
    }

    @Test
    fun mapsForceStoppedToUnknown() {
        val assessment = Strategy.assess(PlatformState(apiLevel = 36, forceStopped = true), duty)
        val mapped =
            ProtectionStateMapper.map(
                health = assessment.health,
                reasons = assessment.reasons,
                lastCheckInAt = null,
                nextExpectedAt = null,
                foregroundServiceRunning = false,
                observedAt = 0L,
            )
        assertEquals(ProtectionState.UNKNOWN, mapped.state)
    }

    @Test
    fun everyKnownReasonHasSpecificCopy() {
        val knownReasons =
            listOf(
                "background restricted by user",
                "restricted standby bucket",
                "device is in Doze",
                "battery optimization exemption is missing",
                "exact alarms are not allowed; inexact fallback only",
                "dataSync foreground-service time limit reached",
                "system update detected (Build.FINGERPRINT changed)",
                "last check-in is overdue",
                "force stopped: the app cannot recover; only outside detection can report it",
                "untested Android version (API 38)",
                "Android 13 or older is unsupported (API 33)",
            )
        for (reason in knownReasons) {
            val copy = ProtectionStateMapper.mapReason(reason)
            assertNotEquals("Something needs attention.", copy.parentText)
            assertTrue(copy.caregiverText.isNotEmpty())
        }
    }

    @Test
    fun fixActionsMatchTheReason() {
        assertEquals(
            FixAction.OPEN_BATTERY_SETTINGS,
            ProtectionStateMapper.mapReason("battery optimization exemption is missing").fixAction,
        )
        assertEquals(
            FixAction.OPEN_EXACT_ALARM_SETTINGS,
            ProtectionStateMapper.mapReason("exact alarms are not allowed; inexact fallback only").fixAction,
        )
        assertEquals(
            FixAction.OPEN_APP_INFO,
            ProtectionStateMapper.mapReason("background restricted by user").fixAction,
        )
        assertEquals(
            FixAction.RE_RUN_PERMISSIONS,
            ProtectionStateMapper.mapReason("system update detected (Build.FINGERPRINT changed)").fixAction,
        )
        assertEquals(
            FixAction.CHECK_AGAIN,
            ProtectionStateMapper.mapReason("last check-in is overdue").fixAction,
        )
        assertEquals(
            FixAction.LEARN_MORE,
            ProtectionStateMapper.mapReason("untested Android version (API 38)").fixAction,
        )
    }

    @Test
    fun unknownReasonUsesSafeFallback() {
        val copy = ProtectionStateMapper.mapReason("a future reason we do not know")
        assertEquals("Something needs attention.", copy.parentText)
        assertEquals("a future reason we do not know", copy.caregiverText)
        assertEquals(FixAction.CHECK_AGAIN, copy.fixAction)
    }

    @Test
    fun statusCopyCoversAllStates() {
        val protectedCopy = ProtectionStateMapper.statusCopy(ProtectionState.PROTECTED)
        assertEquals("Protected", protectedCopy.parentLabel)
        assertEquals("Protected", protectedCopy.caregiverLabel)

        val degradedCopy = ProtectionStateMapper.statusCopy(ProtectionState.DEGRADED)
        assertEquals("Needs attention", degradedCopy.parentLabel)
        assertEquals("Degraded", degradedCopy.caregiverLabel)

        val unknownCopy = ProtectionStateMapper.statusCopy(ProtectionState.UNKNOWN)
        assertEquals("Unknown", unknownCopy.parentLabel)
        assertEquals("Unknown", unknownCopy.caregiverLabel)

        val unsupportedCopy = ProtectionStateMapper.statusCopy(ProtectionState.UNSUPPORTED)
        assertEquals("Not supported", unsupportedCopy.parentLabel)
        assertEquals("Unsupported", unsupportedCopy.caregiverLabel)

        for (state in ProtectionState.entries) {
            val copy = ProtectionStateMapper.statusCopy(state)
            assertTrue(copy.parentExplanation.isNotEmpty())
            assertTrue(copy.caregiverExplanation.isNotEmpty())
        }
    }

    @Test
    fun mapPreservesSnapshotFields() {
        val reasons = listOf("device is in Doze")
        val snapshot =
            ProtectionStateMapper.map(
                health = Health.DEGRADED,
                reasons = reasons,
                lastCheckInAt = 123L,
                nextExpectedAt = 456L,
                foregroundServiceRunning = true,
                observedAt = 789L,
            )
        assertEquals(reasons, snapshot.reasons)
        assertEquals(123L, snapshot.lastCheckInAt)
        assertEquals(456L, snapshot.nextExpectedAt)
        assertTrue(snapshot.foregroundServiceRunning)
        assertEquals(789L, snapshot.observedAt)
    }

    @Test
    fun mapReasonsPreservesOrder() {
        val reasons = listOf("device is in Doze", "last check-in is overdue")
        val copies = ProtectionStateMapper.mapReasons(reasons)
        assertEquals(2, copies.size)
        assertEquals("The phone is resting. Check-ins may be late.", copies[0].parentText)
        assertEquals("Check-in is late.", copies[1].parentText)
    }
}
