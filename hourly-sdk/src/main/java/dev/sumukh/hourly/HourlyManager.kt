package dev.sumukh.hourly

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import dev.sumukh.hourly.core.Health

/**
 * Public façade of the hourly check-in library.
 *
 * Call [HourlyManager.get] with any Context. The library has no UI.
 * The host app must declare the permissions from the library manifest
 * (they merge into the host manifest automatically).
 */
class HourlyManager private constructor(context: Context) {

    private val app: Context = context.applicationContext

    /** Start the hourly check-in. Safe to call more than once. */
    fun start() {
        val store = StateStore.get(app)
        store.ensureInitialized()
        store.lastInteractionAt = System.currentTimeMillis()
        Engine.wake(app, "start")
    }

    /** Stop all wake sources and the foreground service. */
    fun stop() {
        HourlyService.stop(app)
        AlarmScheduler.cancel(app)
        WorkScheduler.cancel(app)
        ObserverClient.configurePush(0L)
    }

    /** Run one wake step now (observe, plan, apply, report, check in if due). */
    fun wakeNow(source: String = "manual") {
        Engine.wake(app, source)
    }

    /** Force a check-in now regardless of the duty gate. Returns true when the observer accepted it. */
    fun checkInNow(source: String = "manual"): Boolean = Engine.forceCheckIn(app, source)

    /** Register a listener for health and check-in changes. */
    fun addHealthListener(listener: HealthListener) {
        HealthListeners.add(listener)
    }

    /** Remove a previously registered health listener. */
    fun removeHealthListener(listener: HealthListener) {
        HealthListeners.remove(listener)
    }

    /** True when the platform reports the last process start was a force-stop (API 35+). */
    fun wasForceStopped(): Boolean {
        if (Build.VERSION.SDK_INT < 35) return false
        return try {
            val activity = app.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            activity?.getHistoricalProcessStartReasons(0)?.firstOrNull()?.wasForceStopped() == true
        } catch (t: Throwable) {
            false
        }
    }

    /** Current reported health: PROTECTED, DEGRADED, UNKNOWN or UNSUPPORTED. */
    fun health(): Health {
        val state = PlatformProbe.read(app, false, HourlyService.isRunning)
        return dev.sumukh.hourly.core.Strategy.assess(state, AppConfig.duty).health
    }

    /** Reasons for the current health value. Empty when PROTECTED. */
    fun reasons(): List<String> {
        val state = PlatformProbe.read(app, false, HourlyService.isRunning)
        return dev.sumukh.hourly.core.Strategy.assess(state, AppConfig.duty).reasons
    }

    /** True when the dataSync foreground service is running. */
    fun isForegroundServiceRunning(): Boolean = HourlyService.isRunning

    /** Time of the last successful check-in, in epoch milliseconds. 0 means never. */
    fun lastCheckinAt(): Long = StateStore.get(app).lastCheckinAt

    /** Random install id. The library stores no personal data. */
    fun installId(): String = StateStore.get(app).installId

    /** Set the base URL of the status observer, for example http://127.0.0.1:8787. */
    fun setObserverBaseUrl(url: String) {
        AppConfig.observerBase = url.trimEnd('/')
    }

    companion object {
        fun get(context: Context): HourlyManager = HourlyManager(context)
    }
}
