package dev.sumukh.hourly

import dev.sumukh.hourly.core.Duty

/** Library build configuration. Timings come from BuildConfig properties. */
object AppConfig {
    val duty = Duty(
        intervalMs = BuildConfig.DUTY_INTERVAL_MS,
        toleranceMs = BuildConfig.DUTY_TOLERANCE_MS,
        detectionLimitMs = BuildConfig.DUTY_DETECTION_MS,
    )

    const val PACKAGE = "dev.sumukh.hourly"
    const val PUSH_ACTION = "dev.sumukh.hourly.action.PUSH_STUB"

    /** Base URL of the status observer. Change it with HourlyManager.setObserverBaseUrl(). */
    @Volatile
    var observerBase: String = "http://127.0.0.1:8787"
}
