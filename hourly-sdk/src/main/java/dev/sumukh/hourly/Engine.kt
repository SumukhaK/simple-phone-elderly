package dev.sumukh.hourly

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import dev.sumukh.hourly.core.AlarmMode
import dev.sumukh.hourly.core.CheckInPolicy
import dev.sumukh.hourly.core.Health
import dev.sumukh.hourly.core.Layer
import dev.sumukh.hourly.core.Plan
import dev.sumukh.hourly.core.Strategy
import dev.sumukh.hourly.core.VersionRules

/** Runs one wake: observe state, plan, apply layers, report truth, check in if due. */
object Engine {
    private const val TAG = "Hourly"

    /** Whether the foreground-service loop does periodic check-ins (set from the latest plan). */
    @Volatile
    var fgsLoopCheckin: Boolean = true

    @Synchronized
    fun wake(context: Context, source: String, fromBoot: Boolean = false) {
        val app = context.applicationContext
        try {
            runWake(app, source, fromBoot)
        } catch (t: Throwable) {
            Log.e(TAG, "wake failed: $source", t)
        }
    }

    /** Force a check-in now regardless of the duty gate. Never throws. */
    @Synchronized
    fun forceCheckIn(
        context: Context,
        source: String,
    ): Boolean {
        val app = context.applicationContext
        return try {
            val store = StateStore.get(app)
            store.ensureInitialized()
            if (ObserverClient.checkin(store.installId, source)) {
                store.lastCheckinAt = System.currentTimeMillis()
                val state = PlatformProbe.read(app, false, HourlyService.isRunning)
                val assessment = Strategy.assess(state, AppConfig.duty)
                notifyHealth(store, assessment.health, assessment.reasons)
                true
            } else {
                false
            }
        } catch (t: Throwable) {
            Log.e(TAG, "force check-in failed: $source", t)
            false
        }
    }

    private fun runWake(app: Context, source: String, fromBoot: Boolean) {
        val store = StateStore.get(app)
        store.ensureInitialized()
        val duty = AppConfig.duty
        val runningFgs = HourlyService.isRunning

        ObserverClient.wake(source)
        val state = PlatformProbe.read(app, fromBoot, runningFgs)
        val assessment = Strategy.assess(state, duty)

        if (!VersionRules.isSupportedApi(state.apiLevel)) {
            if (state.apiLevel < 34) {
                reportStatus(store, Health.UNSUPPORTED.name, assessment.reasons)
                notifyHealth(store, Health.UNSUPPORTED, assessment.reasons)
                notifyUnsupported(app)
                stopEverything(app, store)
            } else {
                reportStatus(store, assessment.status, assessment.reasons)
                notifyHealth(store, assessment.health, assessment.reasons)
            }
            return
        }

        val plan = Strategy.plan(state, duty)

        // Detect update-related changes on every wake, then store the new value.
        if (state.fingerprintChanged) store.fingerprint = Build.FINGERPRINT

        applyPlan(app, store, plan, fromBoot)
        val statusValue = assessment.status + "|" + assessment.reasons.joinToString("; ")
        val statusChanged = store.lastStatus?.isNotEmpty() == true && store.lastStatus != statusValue
        reportStatus(store, assessment.status, assessment.reasons)
        notifyHealth(store, assessment.health, assessment.reasons)

        val now = System.currentTimeMillis()
        val last = store.lastCheckinAt
        // Check in at once when the reported health changes (for example recovery after a stop),
        // so the outside observer sees the recovery at the real wake time.
        val due = CheckInPolicy.shouldCheckIn(last, now, duty.intervalMs, duty.toleranceMs, statusChanged)
        if (due) {
            if (ObserverClient.checkin(store.installId, source)) {
                store.lastCheckinAt = System.currentTimeMillis()
                notifyHealth(store, assessment.health, assessment.reasons)
            }
        }
    }

    private fun applyPlan(app: Context, store: StateStore, plan: Plan, fromBoot: Boolean) {
        fgsLoopCheckin = plan.fgsLoopCheckin
        val wantFgs = !fromBoot && plan.fgsAllowed && Layer.FOREGROUND_SERVICE in plan.layers
        if (wantFgs) {
            if (!HourlyService.isRunning) startFgs(app)
        } else if (HourlyService.isRunning && !fromBoot) {
            // A boot broadcast must not stop a foreground service the user already started.
            HourlyService.stop(app)
        }

        if (Layer.ALARM in plan.layers && plan.alarmMode != AlarmMode.NONE && plan.alarmIntervalMs > 0) {
            AlarmScheduler.ensure(app, plan.alarmMode, plan.alarmIntervalMs)
        } else {
            AlarmScheduler.cancel(app)
        }

        if (Layer.WORKMANAGER in plan.layers && plan.workIntervalMs > 0) {
            WorkScheduler.ensure(app, plan.workIntervalMs)
        } else {
            WorkScheduler.cancel(app)
        }

        val pushMs = if (Layer.PUSH_STUB in plan.layers) plan.pushIntervalMs else 0L
        if (store.pushMs != pushMs) {
            if (ObserverClient.configurePush(pushMs)) store.pushMs = pushMs
        }
    }

    private fun reportStatus(store: StateStore, state: String, reasons: List<String>) {
        val value = state + "|" + reasons.joinToString("; ")
        if (store.lastStatus != value) {
            if (ObserverClient.status(state, reasons)) store.lastStatus = value
        }
    }

    private fun notifyHealth(store: StateStore, health: Health, reasons: List<String>) {
        HealthListeners.notifyChanged(
            health = health,
            reasons = reasons,
            lastCheckinAt = store.lastCheckinAt,
            fgsRunning = HourlyService.isRunning,
        )
    }

    private fun startFgs(app: Context) {
        try {
            app.startForegroundService(Intent(app, HourlyService::class.java))
        } catch (t: Throwable) {
            // Background foreground-service start can be refused by the platform. That is a fact to report, not hide.
            Log.w(TAG, "foreground service start refused: ${t.javaClass.simpleName}")
        }
    }

    private fun stopEverything(app: Context, store: StateStore) {
        if (HourlyService.isRunning) HourlyService.stop(app)
        AlarmScheduler.cancel(app)
        WorkScheduler.cancel(app)
        if (store.pushMs != 0L) {
            if (ObserverClient.configurePush(0)) store.pushMs = 0L
        }
    }

    private fun notifyUnsupported(app: Context) {
        try {
            val nm = app.getSystemService(NotificationManager::class.java)
            val channelId = "hourly_status"
            nm.createNotificationChannel(
                NotificationChannel(channelId, "Check-in status", NotificationManager.IMPORTANCE_DEFAULT),
            )
            val notif = Notification.Builder(app, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("Unsupported")
                .setContentText("Hourly check-in needs Android 14 or newer")
                .build()
            nm.notify(2002, notif)
        } catch (t: Throwable) {
            Log.w(TAG, "could not post unsupported notification", t)
        }
    }
}
