package dev.sumukh.simplephone.data.platform

import dev.sumukh.simplephone.core.AlertDecision
import dev.sumukh.simplephone.core.AlertEvent
import dev.sumukh.simplephone.core.AlertKind
import dev.sumukh.simplephone.core.AlertPolicy
import dev.sumukh.simplephone.core.AlertRepository
import dev.sumukh.simplephone.core.CaregiverSettings
import dev.sumukh.simplephone.core.NotificationAlertSender
import dev.sumukh.simplephone.core.ProtectionSnapshot
import dev.sumukh.simplephone.core.ProtectionState
import dev.sumukh.simplephone.core.SettingsRepository
import dev.sumukh.simplephone.core.SmsAlertSender
import kotlinx.coroutines.flow.first

/** Result of one alert evaluation or dispatch attempt. */
data class AlertDispatchResult(
    val decision: AlertDecision,
    val event: AlertEvent? = null,
    val notificationSent: Boolean = false,
    val smsSent: Boolean = false,
) {
    val delivered: Boolean
        get() = notificationSent || smsSent
}

/** Evaluates caregiver alert policy, sends notification/SMS and persists AlertEvent. */
class AlertDispatcher(
    private val settingsRepository: SettingsRepository,
    private val alertRepository: AlertRepository,
    private val notificationSender: NotificationAlertSender,
    private val smsSender: SmsAlertSender,
    private val clock: () -> Long = System::currentTimeMillis,
    private val notifyOnRecovery: Boolean = false,
) {
    suspend fun evaluateHealth(
        previous: ProtectionSnapshot?,
        current: ProtectionSnapshot,
    ): AlertDispatchResult {
        val settings = settingsRepository.settings.first()
        val lastAlert = alertRepository.latest()
        val now = clock()
        val decision =
            AlertPolicy.evaluate(
                previous = previous,
                current = current,
                lastAlert = lastAlert,
                now = now,
                cooldownMinutes = settings.alertCooldownMinutes,
                notifyOnRecovery = notifyOnRecovery,
            )
        return dispatch(
            decision = decision,
            settings = settings,
            state = current.state,
            reasons = current.reasons,
            now = now,
        )
    }

    suspend fun sendSosAlert(): AlertDispatchResult {
        val now = clock()
        val decision = AlertPolicy.forSos(now)
        return dispatch(
            decision = decision,
            settings = settingsRepository.settings.first(),
            state = null,
            reasons = listOf(decision.reason),
            now = now,
        )
    }

    suspend fun sendTestAlert(): AlertDispatchResult {
        val now = clock()
        val decision = AlertPolicy.forTest(now)
        return dispatch(
            decision = decision,
            settings = settingsRepository.settings.first(),
            state = null,
            reasons = listOf(decision.reason),
            now = now,
        )
    }

    private suspend fun dispatch(
        decision: AlertDecision,
        settings: CaregiverSettings,
        state: ProtectionState?,
        reasons: List<String>,
        now: Long,
    ): AlertDispatchResult {
        val kind = decision.kind
        if (!decision.shouldNotify || kind == null) {
            return AlertDispatchResult(decision = decision)
        }
        val title = titleFor(kind)
        val body = decision.reason.ifBlank { defaultBodyFor(kind) }
        val notificationSent = notificationSender.send(title = title, body = body)
        val smsSent = sendSmsIfConfigured(settings, body)
        val delivered = notificationSent || smsSent
        val event =
            AlertEvent(
                at = now,
                kind = kind,
                state = state,
                reasons = reasons,
                delivered = delivered,
            )
        alertRepository.add(event)
        return AlertDispatchResult(
            decision = decision,
            event = event,
            notificationSent = notificationSent,
            smsSent = smsSent,
        )
    }

    private fun sendSmsIfConfigured(
        settings: CaregiverSettings,
        body: String,
    ): Boolean {
        val phone = settings.caregiverPhoneNumber?.trim().orEmpty()
        if (!settings.caregiverAlertSmsEnabled || phone.isEmpty()) return false
        return smsSender.sendAlert(phoneNumber = phone, message = "Simple Phone alert: $body")
    }

    private fun titleFor(kind: AlertKind): String =
        when (kind) {
            AlertKind.DEGRADED, AlertKind.UNKNOWN, AlertKind.MISSED_CHECK_IN -> "Protection needs attention"
            AlertKind.SOS -> "SOS triggered"
            AlertKind.TEST -> "Test alert"
            AlertKind.RECOVERY -> "Protection restored"
        }

    private fun defaultBodyFor(kind: AlertKind): String =
        when (kind) {
            AlertKind.DEGRADED -> "Protection is degraded"
            AlertKind.UNKNOWN -> "Protection is unknown"
            AlertKind.MISSED_CHECK_IN -> "Last check-in is overdue"
            AlertKind.SOS -> "SOS was triggered"
            AlertKind.TEST -> "Test alert"
            AlertKind.RECOVERY -> "Protection recovered to PROTECTED"
        }
}
