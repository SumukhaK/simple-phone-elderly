package dev.sumukh.simplephone.core

import kotlinx.serialization.Serializable

/** Truthful protection state shown to the parent and caregiver. */
@Serializable
enum class ProtectionState {
    PROTECTED,
    DEGRADED,
    UNKNOWN,
    UNSUPPORTED,
}

/** Snapshot of the engine's protection state at a point in time. */
@Serializable
data class ProtectionSnapshot(
    val state: ProtectionState,
    val reasons: List<String> = emptyList(),
    val lastCheckInAt: Long? = null,
    val nextExpectedAt: Long? = null,
    val foregroundServiceRunning: Boolean = false,
    val observedAt: Long = 0L,
)

/** A favourite or emergency contact. */
@Serializable
data class Contact(
    val id: String,
    val name: String,
    val phoneNumber: String,
    val photoUri: String? = null,
    val isEmergency: Boolean = false,
    val priority: Int = 0,
)

/** A locally stored record of a sent SMS. */
@Serializable
data class SentMessage(
    val id: Long = 0L,
    val at: Long,
    val contactId: String,
    val contactName: String,
    val phoneNumber: String,
    val body: String,
    val deliveredDirectly: Boolean,
)

/** A caregiver-approved app shown on the Apps screen. */
@Serializable
data class AllowedApp(
    val packageName: String,
    val label: String,
    val order: Int = 0,
)

/** Caregiver-configurable settings. PIN material is stored separately. */
@Serializable
data class CaregiverSettings(
    val languageTag: String = "en",
    val fontScale: Float = 1.0f,
    val emergencyNumber: String = "112",
    val observerUrl: String? = null,
    val caregiverAlertSmsEnabled: Boolean = false,
    val caregiverPhoneNumber: String? = null,
    val alertCooldownMinutes: Int = 60,
    val setupCompleted: Boolean = false,
)

/** Where a check-in came from. */
@Serializable
enum class CheckInSource {
    MANUAL,
    ENGINE,
    BOOT,
    ALARM,
    WORK,
    FGS,
}

/** A local check-in record. */
@Serializable
data class CheckInRecord(
    val id: Long = 0L,
    val at: Long,
    val source: CheckInSource,
    val deliveredToObserver: Boolean,
)

/** Pure SOS state machine states. */
sealed interface SosState {
    data object Idle : SosState

    data class Countdown(
        val secondsRemaining: Int,
        val testMode: Boolean = false,
    ) : SosState

    data class Calling(
        val contact: Contact,
        val testMode: Boolean = false,
    ) : SosState

    data class SmsSent(
        val contacts: List<Contact>,
        val locationIncluded: Boolean,
        val testMode: Boolean = false,
    ) : SosState

    data class Completed(
        val callAttempted: Boolean,
        val smsAttempted: Boolean,
        val testMode: Boolean = false,
    ) : SosState

    data object Cancelled : SosState

    data class Failed(
        val reason: String,
    ) : SosState
}

/** Persisted SOS phase for process-death resume. */
@Serializable
enum class SosPhase {
    COUNTDOWN,
    DISPATCHING,
    COMPLETED,
    CANCELLED,
    FAILED,
}

/** Persisted SOS session used to resume after process death. */
@Serializable
data class SosSession(
    val startedAt: Long,
    val phase: SosPhase,
    val secondsRemaining: Int = 0,
    val testMode: Boolean = false,
)

/** Kinds of caregiver alerts. */
@Serializable
enum class AlertKind {
    DEGRADED,
    UNKNOWN,
    MISSED_CHECK_IN,
    SOS,
    TEST,
    RECOVERY,
}

/** A persisted caregiver alert decision/delivery attempt. */
@Serializable
data class AlertEvent(
    val id: Long = 0L,
    val at: Long,
    val kind: AlertKind,
    val state: ProtectionState? = null,
    val reasons: List<String> = emptyList(),
    val delivered: Boolean = false,
)

/** The pure policy's decision for one evaluation. */
@Serializable
data class AlertDecision(
    val shouldNotify: Boolean = false,
    val kind: AlertKind? = null,
    val reason: String = "",
)

/** Linear setup wizard steps. */
@Serializable
enum class SetupStep {
    WELCOME,
    LANGUAGE,
    PERMISSIONS,
    CONTACTS,
    APPS,
    PIN,
    CHECK_IN,
    VERIFY,
    DONE,
}

/** Persisted setup progress. */
@Serializable
data class SetupState(
    val step: SetupStep = SetupStep.WELCOME,
    val completedSteps: Set<SetupStep> = emptySet(),
)

/** One OEM-specific guidance step. Guidance only; never changes engine truth. */
data class OemStep(
    val title: String,
    val description: String,
    val settingsAction: String? = null,
)

/** Device profile used to select OEM guidance. */
interface DeviceProfile {
    val manufacturer: String
    val model: String
    val androidApi: Int
    val oemGuidance: List<OemStep>
}
