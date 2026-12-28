package dev.sumukh.simplephone.core

/** Result of a platform action such as a call or SMS. */
data class PlatformActionResult(
    val succeeded: Boolean,
    val fallbackUsed: Boolean = false,
    val message: String = "",
)

/** Callback for engine health and check-in changes. */
fun interface HealthListenerCallback {
    fun onHealthChanged(
        state: ProtectionState,
        reasons: List<String>,
        lastCheckinAt: Long,
        fgsRunning: Boolean,
    )
}

/** Engine facade used by the app. */
interface EngineGateway {
    fun start()

    fun stop()

    fun wakeNow(source: String = "manual")

    fun checkInNow(source: String = "manual"): Boolean

    fun health(): ProtectionState

    fun reasons(): List<String>

    fun lastCheckinAt(): Long

    fun isForegroundServiceRunning(): Boolean

    fun setObserverBaseUrl(url: String)

    fun addHealthListener(listener: HealthListenerCallback)

    fun removeHealthListener(listener: HealthListenerCallback)

    fun wasForceStopped(): Boolean
}

/** Places a phone call, falling back to the dialer when permission is missing. */
interface CallGateway {
    fun call(phoneNumber: String): PlatformActionResult

    fun callMode(): CallMode
}

/** Sends an SMS, falling back to the SMS compose intent when permission is missing. */
interface SmsGateway {
    fun send(
        phoneNumber: String,
        message: String,
    ): PlatformActionResult

    fun smsMode(): SmsMode
}

/** Reads device contacts when permission is granted; manual entry is always available. */
interface ContactsGateway {
    fun loadContacts(): List<Contact>
}

/** One-shot location lookup; optional. */
interface LocationGateway {
    suspend fun currentLocation(): String?
}

/** Lists launchable apps and launches an allowlisted app. */
interface AppLauncher {
    fun launchableApps(): List<AllowedApp>

    fun launch(packageName: String): Boolean
}

/** Permissions shown in the caregiver checklist. */
enum class AppPermission {
    NOTIFICATIONS,
    EXACT_ALARM,
    BATTERY_OPTIMIZATION,
    CALL_PHONE,
    SEND_SMS,
    CONTACTS,
    LOCATION,
}

/** Checks runtime permissions and opens the relevant system settings screen. */
interface PermissionGateway {
    fun isGranted(permission: AppPermission): Boolean

    fun openSettings(permission: AppPermission)
}

/** Checks and requests the default home role. */
interface RoleGateway {
    fun isDefaultHome(): Boolean

    fun requestDefaultHome()
}

/** Sends caregiver alerts as notifications. */
interface NotificationAlertSender {
    fun send(
        title: String,
        body: String,
    ): Boolean
}

/** Sends caregiver alerts as SMS. */
interface SmsAlertSender {
    fun sendAlert(
        phoneNumber: String,
        message: String,
    ): Boolean
}

/** How a call should be placed. */
enum class CallMode {
    DIRECT_CALL,
    DIALER,
}

/** How an SMS should be sent. */
enum class SmsMode {
    DIRECT_SEND,
    COMPOSE,
}

/** Pure permission fallback decisions. */
object PlatformFallbackPolicy {
    fun callMode(hasCallPermission: Boolean): CallMode = if (hasCallPermission) CallMode.DIRECT_CALL else CallMode.DIALER

    fun smsMode(hasSmsPermission: Boolean): SmsMode = if (hasSmsPermission) SmsMode.DIRECT_SEND else SmsMode.COMPOSE
}

/** Pure intent description used to build Android intents and test them on the JVM. */
data class IntentSpec(
    val action: String,
    val dataUri: String? = null,
    val extras: Map<String, String> = emptyMap(),
)

/** Pure intent construction for calls and SMS fallbacks. */
object PlatformIntentFactory {
    const val ACTION_CALL = "android.intent.action.CALL"
    const val ACTION_DIAL = "android.intent.action.DIAL"
    const val ACTION_SENDTO = "android.intent.action.SENDTO"
    const val EXTRA_SMS_BODY = "sms_body"

    fun call(
        phoneNumber: String,
        hasCallPermission: Boolean,
    ): IntentSpec =
        when (PlatformFallbackPolicy.callMode(hasCallPermission)) {
            CallMode.DIRECT_CALL -> IntentSpec(action = ACTION_CALL, dataUri = "tel:$phoneNumber")
            CallMode.DIALER -> IntentSpec(action = ACTION_DIAL, dataUri = "tel:$phoneNumber")
        }

    fun smsCompose(
        phoneNumber: String,
        message: String,
    ): IntentSpec =
        IntentSpec(
            action = ACTION_SENDTO,
            dataUri = "smsto:$phoneNumber",
            extras = mapOf(EXTRA_SMS_BODY to message),
        )
}
