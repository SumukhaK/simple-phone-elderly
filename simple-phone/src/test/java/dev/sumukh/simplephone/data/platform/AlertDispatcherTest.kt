package dev.sumukh.simplephone.data.platform

import dev.sumukh.simplephone.core.AlertEvent
import dev.sumukh.simplephone.core.AlertKind
import dev.sumukh.simplephone.core.AlertRepository
import dev.sumukh.simplephone.core.CaregiverSettings
import dev.sumukh.simplephone.core.NotificationAlertSender
import dev.sumukh.simplephone.core.PinHash
import dev.sumukh.simplephone.core.ProtectionSnapshot
import dev.sumukh.simplephone.core.ProtectionState
import dev.sumukh.simplephone.core.SettingsRepository
import dev.sumukh.simplephone.core.SmsAlertSender
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertDispatcherTest {
    private class FakeSettingsRepository(
        initial: CaregiverSettings = CaregiverSettings(),
    ) : SettingsRepository {
        private val settingsFlow = MutableStateFlow(initial)
        private val pinFlow = MutableStateFlow<PinHash?>(null)
        private val lockoutFlow = MutableStateFlow(0L)
        private val forceStopFlow = MutableStateFlow(0L)

        override val settings: Flow<CaregiverSettings> = settingsFlow
        override val pinHash: Flow<PinHash?> = pinFlow
        override val caregiverLockoutUntil: Flow<Long> = lockoutFlow
        override val lastForceStopNoticeAt: Flow<Long> = forceStopFlow

        override suspend fun updateSettings(transform: (CaregiverSettings) -> CaregiverSettings) {
            settingsFlow.value = transform(settingsFlow.value)
        }

        override suspend fun setPinHash(hash: PinHash?) {
            pinFlow.value = hash
        }

        override suspend fun setCaregiverLockoutUntil(until: Long) {
            lockoutFlow.value = until
        }

        override suspend fun setLastForceStopNoticeAt(at: Long) {
            forceStopFlow.value = at
        }
    }

    private class FakeAlertRepository : AlertRepository {
        private val state = MutableStateFlow<List<AlertEvent>>(emptyList())
        override val alerts: Flow<List<AlertEvent>> = state

        override suspend fun add(event: AlertEvent) {
            state.value = state.value + event
        }

        override suspend fun latest(): AlertEvent? = state.value.maxByOrNull { it.at }

        fun current(): List<AlertEvent> = state.value
    }

    private class FakeNotificationSender(
        var result: Boolean = true,
    ) : NotificationAlertSender {
        val calls = mutableListOf<Pair<String, String>>()

        override fun send(
            title: String,
            body: String,
        ): Boolean {
            calls.add(title to body)
            return result
        }
    }

    private class FakeSmsSender(
        var result: Boolean = true,
    ) : SmsAlertSender {
        val calls = mutableListOf<Pair<String, String>>()

        override fun sendAlert(
            phoneNumber: String,
            message: String,
        ): Boolean {
            calls.add(phoneNumber to message)
            return result
        }
    }

    private fun snapshot(
        state: ProtectionState,
        reasons: List<String> = emptyList(),
    ): ProtectionSnapshot = ProtectionSnapshot(state = state, reasons = reasons)

    private fun dispatcher(
        settings: FakeSettingsRepository,
        alerts: FakeAlertRepository,
        notifications: FakeNotificationSender,
        sms: FakeSmsSender,
        clock: () -> Long = { 1_000_000L },
    ): AlertDispatcher =
        AlertDispatcher(
            settingsRepository = settings,
            alertRepository = alerts,
            notificationSender = notifications,
            smsSender = sms,
            clock = clock,
        )

    @Test
    fun notifiesOnDegradedTransitionAndPersistsEvent() =
        runTest {
            val settings = FakeSettingsRepository()
            val alerts = FakeAlertRepository()
            val notifications = FakeNotificationSender()
            val sms = FakeSmsSender()
            val dispatcher = dispatcher(settings, alerts, notifications, sms)
            val result =
                dispatcher.evaluateHealth(
                    previous = snapshot(ProtectionState.PROTECTED),
                    current = snapshot(ProtectionState.DEGRADED, listOf("exact alarms are not allowed")),
                )
            assertTrue(result.decision.shouldNotify)
            assertEquals(AlertKind.DEGRADED, result.decision.kind)
            assertTrue(result.notificationSent)
            assertFalse(result.smsSent)
            assertTrue(result.delivered)
            assertEquals(1, notifications.calls.size)
            val (title, body) = notifications.calls.single()
            assertEquals("Protection needs attention", title)
            assertTrue(body.contains("exact alarms are not allowed"))
            val event = alerts.current().single()
            assertEquals(AlertKind.DEGRADED, event.kind)
            assertEquals(ProtectionState.DEGRADED, event.state)
            assertEquals(listOf("exact alarms are not allowed"), event.reasons)
            assertTrue(event.delivered)
        }

    @Test
    fun respectsCooldownForUnchangedDegradedState() =
        runTest {
            var now = 1_000_000L
            val settings = FakeSettingsRepository()
            val alerts = FakeAlertRepository()
            val notifications = FakeNotificationSender()
            val sms = FakeSmsSender()
            val dispatcher = dispatcher(settings, alerts, notifications, sms) { now }
            val degraded = snapshot(ProtectionState.DEGRADED, listOf("exact alarms are not allowed"))
            dispatcher.evaluateHealth(previous = snapshot(ProtectionState.PROTECTED), current = degraded)
            now += 60_000L
            val second = dispatcher.evaluateHealth(previous = degraded, current = degraded)
            assertFalse(second.decision.shouldNotify)
            assertEquals(1, notifications.calls.size)
            assertEquals(1, alerts.current().size)
            now += 60 * 60_000L
            val third = dispatcher.evaluateHealth(previous = degraded, current = degraded)
            assertTrue(third.decision.shouldNotify)
            assertEquals(2, notifications.calls.size)
            assertEquals(2, alerts.current().size)
        }

    @Test
    fun notifiesWhenDegradedReasonsChange() =
        runTest {
            val settings = FakeSettingsRepository()
            val alerts = FakeAlertRepository()
            val notifications = FakeNotificationSender()
            val sms = FakeSmsSender()
            val dispatcher = dispatcher(settings, alerts, notifications, sms)
            val first = snapshot(ProtectionState.DEGRADED, listOf("exact alarms are not allowed"))
            dispatcher.evaluateHealth(previous = snapshot(ProtectionState.PROTECTED), current = first)
            val second = snapshot(ProtectionState.DEGRADED, listOf("battery optimization is not exempted"))
            val result = dispatcher.evaluateHealth(previous = first, current = second)
            assertTrue(result.decision.shouldNotify)
            assertEquals(2, notifications.calls.size)
        }

    @Test
    fun doesNotNotifyOnProtectedState() =
        runTest {
            val settings = FakeSettingsRepository()
            val alerts = FakeAlertRepository()
            val notifications = FakeNotificationSender()
            val sms = FakeSmsSender()
            val dispatcher = dispatcher(settings, alerts, notifications, sms)
            val result =
                dispatcher.evaluateHealth(
                    previous = snapshot(ProtectionState.PROTECTED),
                    current = snapshot(ProtectionState.PROTECTED),
                )
            assertFalse(result.decision.shouldNotify)
            assertFalse(result.notificationSent)
            assertFalse(result.delivered)
            assertTrue(notifications.calls.isEmpty())
            assertTrue(alerts.current().isEmpty())
        }

    @Test
    fun sendsSmsWhenEnabledAndPhoneConfigured() =
        runTest {
            val settings =
                FakeSettingsRepository(
                    CaregiverSettings(
                        caregiverAlertSmsEnabled = true,
                        caregiverPhoneNumber = "+919800000001",
                    ),
                )
            val alerts = FakeAlertRepository()
            val notifications = FakeNotificationSender()
            val sms = FakeSmsSender()
            val dispatcher = dispatcher(settings, alerts, notifications, sms)
            val result =
                dispatcher.evaluateHealth(
                    previous = snapshot(ProtectionState.PROTECTED),
                    current = snapshot(ProtectionState.DEGRADED, listOf("exact alarms are not allowed")),
                )
            assertTrue(result.smsSent)
            val (phone, message) = sms.calls.single()
            assertEquals("+919800000001", phone)
            assertTrue(message.contains("exact alarms are not allowed"))
        }

    @Test
    fun doesNotSendSmsWhenDisabledOrPhoneMissing() =
        runTest {
            val disabled = FakeSettingsRepository(CaregiverSettings(caregiverAlertSmsEnabled = false))
            val sms1 = FakeSmsSender()
            dispatcher(disabled, FakeAlertRepository(), FakeNotificationSender(), sms1)
                .evaluateHealth(
                    previous = snapshot(ProtectionState.PROTECTED),
                    current = snapshot(ProtectionState.DEGRADED, listOf("reason")),
                )
            assertTrue(sms1.calls.isEmpty())
            val missingPhone =
                FakeSettingsRepository(
                    CaregiverSettings(caregiverAlertSmsEnabled = true, caregiverPhoneNumber = "  "),
                )
            val sms2 = FakeSmsSender()
            dispatcher(missingPhone, FakeAlertRepository(), FakeNotificationSender(), sms2)
                .evaluateHealth(
                    previous = snapshot(ProtectionState.PROTECTED),
                    current = snapshot(ProtectionState.DEGRADED, listOf("reason")),
                )
            assertTrue(sms2.calls.isEmpty())
        }

    @Test
    fun marksDeliveredFalseWhenAllChannelsFail() =
        runTest {
            val settings = FakeSettingsRepository()
            val alerts = FakeAlertRepository()
            val notifications = FakeNotificationSender(result = false)
            val sms = FakeSmsSender(result = false)
            val dispatcher = dispatcher(settings, alerts, notifications, sms)
            val result =
                dispatcher.evaluateHealth(
                    previous = snapshot(ProtectionState.PROTECTED),
                    current = snapshot(ProtectionState.DEGRADED, listOf("reason")),
                )
            assertFalse(result.notificationSent)
            assertFalse(result.smsSent)
            assertFalse(result.delivered)
            assertNotNull(result.event)
            assertFalse(alerts.current().single().delivered)
        }

    @Test
    fun sendTestAlertAlwaysNotifiesAndPersistsTestEvent() =
        runTest {
            val settings = FakeSettingsRepository()
            val alerts = FakeAlertRepository()
            val notifications = FakeNotificationSender()
            val sms = FakeSmsSender()
            val dispatcher = dispatcher(settings, alerts, notifications, sms)
            val result = dispatcher.sendTestAlert()
            assertTrue(result.decision.shouldNotify)
            assertEquals(AlertKind.TEST, result.decision.kind)
            assertTrue(result.notificationSent)
            assertEquals("Test alert", notifications.calls.single().first)
            val event = alerts.current().single()
            assertEquals(AlertKind.TEST, event.kind)
            assertTrue(event.delivered)
        }

    @Test
    fun sendSosAlertNotifiesAndPersistsSosEvent() =
        runTest {
            val settings = FakeSettingsRepository()
            val alerts = FakeAlertRepository()
            val notifications = FakeNotificationSender()
            val sms = FakeSmsSender()
            val dispatcher = dispatcher(settings, alerts, notifications, sms)
            val result = dispatcher.sendSosAlert()
            assertEquals(AlertKind.SOS, result.decision.kind)
            assertTrue(result.notificationSent)
            assertEquals("SOS triggered", notifications.calls.single().first)
            assertEquals(AlertKind.SOS, alerts.current().single().kind)
        }

    @Test
    fun unknownStateNotifiesAndPersistsUnknownEvent() =
        runTest {
            val settings = FakeSettingsRepository()
            val alerts = FakeAlertRepository()
            val notifications = FakeNotificationSender()
            val sms = FakeSmsSender()
            val dispatcher = dispatcher(settings, alerts, notifications, sms)
            val result =
                dispatcher.evaluateHealth(
                    previous = snapshot(ProtectionState.PROTECTED),
                    current = snapshot(ProtectionState.UNKNOWN, listOf("force-stopped")),
                )
            assertTrue(result.decision.shouldNotify)
            assertEquals(AlertKind.UNKNOWN, result.decision.kind)
            assertEquals(AlertKind.UNKNOWN, alerts.current().single().kind)
        }

    @Test
    fun missedCheckInReasonUsesMissedCheckInKind() =
        runTest {
            val settings = FakeSettingsRepository()
            val alerts = FakeAlertRepository()
            val notifications = FakeNotificationSender()
            val sms = FakeSmsSender()
            val dispatcher = dispatcher(settings, alerts, notifications, sms)
            val result =
                dispatcher.evaluateHealth(
                    previous = snapshot(ProtectionState.PROTECTED),
                    current = snapshot(ProtectionState.DEGRADED, listOf("last check-in is overdue")),
                )
            assertEquals(AlertKind.MISSED_CHECK_IN, result.decision.kind)
            assertEquals(AlertKind.MISSED_CHECK_IN, alerts.current().single().kind)
        }
}
