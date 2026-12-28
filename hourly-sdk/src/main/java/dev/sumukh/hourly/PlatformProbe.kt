package dev.sumukh.hourly

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import dev.sumukh.hourly.core.Bucket
import dev.sumukh.hourly.core.PlatformState

/** Reads only documented public APIs. Unknown values stay conservative. */
object PlatformProbe {

    fun read(ctx: Context, fromBoot: Boolean, runningFgs: Boolean): PlatformState {
        val store = StateStore.get(ctx)
        val power = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
        val alarm = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val activity = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val usage = ctx.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()

        // UsageStatsManager.getAppStandbyBucket() (API 28+). Values from AppStandbyManager.
        val bucketValue = if (Build.VERSION.SDK_INT >= 28) usage.appStandbyBucket else 10
        val bucket = when {
            bucketValue <= 10 -> Bucket.ACTIVE
            bucketValue == 20 -> Bucket.WORKING_SET
            bucketValue == 30 -> Bucket.FREQUENT
            bucketValue == 40 -> Bucket.RARE
            else -> Bucket.RESTRICTED
        }

        val exactAllowed = if (Build.VERSION.SDK_INT >= 31) alarm.canScheduleExactAlarms() else true
        val last = store.lastCheckinAt
        val storedFp = store.fingerprint

        return PlatformState(
            apiLevel = Build.VERSION.SDK_INT,
            bucket = bucket,
            dozing = power.isDeviceIdleMode,
            backgroundRestricted = activity.isBackgroundRestricted,
            exactAlarmAllowed = exactAllowed,
            batteryExempt = power.isIgnoringBatteryOptimizations(ctx.packageName),
            // No documented public API tells the current process that it was force-stopped.
            // Outside detection covers that state, and the app never claims recovery from it.
            forceStopped = false,
            fgsTimedOut = store.fgsTimedOutNow(now),
            fgsHoursUsed24h = store.fgsHoursUsed24h(now, runningFgs),
            startedFromBoot = fromBoot,
            fingerprintChanged = storedFp != null && storedFp != Build.FINGERPRINT,
            lastCheckinAgeMs = if (last == 0L) 0L else now - last,
        )
    }
}
