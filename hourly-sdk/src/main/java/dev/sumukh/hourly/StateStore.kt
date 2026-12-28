package dev.sumukh.hourly

import android.content.Context
import android.content.SharedPreferences
import java.util.UUID
import java.util.concurrent.TimeUnit

/** Small local store. No personal data. */
class StateStore private constructor(private val prefs: SharedPreferences) {

    var installId: String
        get() {
            val cur = prefs.getString(K_INSTALL, null)
            if (cur != null) return cur
            val fresh = UUID.randomUUID().toString()
            prefs.edit().putString(K_INSTALL, fresh).apply()
            return fresh
        }
        set(v) = prefs.edit().putString(K_INSTALL, v).apply()

    var lastCheckinAt: Long
        get() = prefs.getLong(K_LAST_CHECKIN, 0L)
        set(v) = prefs.edit().putLong(K_LAST_CHECKIN, v).apply()

    var lastStatus: String?
        get() = prefs.getString(K_LAST_STATUS, null)
        set(v) = prefs.edit().putString(K_LAST_STATUS, v).apply()

    var fingerprint: String?
        get() = prefs.getString(K_FINGERPRINT, null)
        set(v) = prefs.edit().putString(K_FINGERPRINT, v).apply()

    /** Last push-stub interval sent to the observer. -1 means never sent. */
    var pushMs: Long
        get() = prefs.getLong(K_PUSH_MS, -1L)
        set(v) = prefs.edit().putLong(K_PUSH_MS, v).apply()

    var alarmModeStored: String?
        get() = prefs.getString(K_ALARM_MODE, null)
        set(v) = prefs.edit().putString(K_ALARM_MODE, v).apply()

    var workScheduled: Boolean
        get() = prefs.getBoolean(K_WORK_SCHEDULED, false)
        set(v) = prefs.edit().putBoolean(K_WORK_SCHEDULED, v).apply()

    var fgsTimeoutAt: Long
        get() = prefs.getLong(K_FGS_TIMEOUT_AT, 0L)
        set(v) = prefs.edit().putLong(K_FGS_TIMEOUT_AT, v).apply()

    var lastInteractionAt: Long
        get() = prefs.getLong(K_LAST_INTERACTION, 0L)
        set(v) = prefs.edit().putLong(K_LAST_INTERACTION, v).apply()

    fun ensureInitialized() {
        if (fingerprint == null) fingerprint = android.os.Build.FINGERPRINT
        if (lastInteractionAt == 0L) lastInteractionAt = System.currentTimeMillis()
        installId
    }

    fun markFgsTimeout(now: Long) {
        fgsTimeoutAt = now
    }

    fun fgsTimedOutNow(now: Long): Boolean {
        val at = fgsTimeoutAt
        return at > 0 && now - at < TimeUnit.HOURS.toMillis(24)
    }

    fun fgsStarted(now: Long) {
        val day = now / DAY_MS
        if (prefs.getLong(K_FGS_DAY, -1L) != day) {
            prefs.edit().putLong(K_FGS_DAY, day).putLong(K_FGS_USED_MS, 0L).apply()
        }
        prefs.edit().putLong(K_FGS_STARTED_AT, now).apply()
    }

    fun fgsStopped(now: Long) {
        val started = prefs.getLong(K_FGS_STARTED_AT, 0L)
        if (started > 0) {
            val acc = prefs.getLong(K_FGS_USED_MS, 0L) + (now - started).coerceAtLeast(0L)
            prefs.edit().putLong(K_FGS_USED_MS, acc).putLong(K_FGS_STARTED_AT, 0L).apply()
        }
    }

    fun fgsHoursUsed24h(now: Long, running: Boolean): Double {
        val day = now / DAY_MS
        if (prefs.getLong(K_FGS_DAY, -1L) != day) return 0.0
        var total = prefs.getLong(K_FGS_USED_MS, 0L)
        val started = prefs.getLong(K_FGS_STARTED_AT, 0L)
        if (running && started > 0) total += (now - started).coerceAtLeast(0L)
        return total / 3_600_000.0
    }

    companion object {
        private const val DAY_MS = 86_400_000L
        private const val K_INSTALL = "installId"
        private const val K_LAST_CHECKIN = "lastCheckinAt"
        private const val K_LAST_STATUS = "lastStatus"
        private const val K_FINGERPRINT = "fingerprint"
        private const val K_PUSH_MS = "pushMs"
        private const val K_ALARM_MODE = "alarmMode"
        private const val K_WORK_SCHEDULED = "workScheduled"
        private const val K_FGS_TIMEOUT_AT = "fgsTimeoutAt"
        private const val K_LAST_INTERACTION = "lastInteractionAt"
        private const val K_FGS_DAY = "fgsDay"
        private const val K_FGS_USED_MS = "fgsUsedMs"
        private const val K_FGS_STARTED_AT = "fgsStartedAt"

        fun get(ctx: Context): StateStore =
            StateStore(ctx.applicationContext.getSharedPreferences("hourly", Context.MODE_PRIVATE))
    }
}
