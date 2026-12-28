package dev.sumukh.simplephone.data.platform

import dev.sumukh.hourly.HealthListener
import dev.sumukh.hourly.HourlyManager
import dev.sumukh.hourly.core.Health
import dev.sumukh.simplephone.core.EngineGateway
import dev.sumukh.simplephone.core.HealthListenerCallback
import dev.sumukh.simplephone.core.ProtectionState
import java.util.concurrent.ConcurrentHashMap

/** Wraps HourlyManager behind the app's EngineGateway interface. */
class HourlyManagerAdapter internal constructor(
    private val engine: HourlyEngine,
) : EngineGateway {
    constructor(manager: HourlyManager) : this(HourlyManagerEngine(manager))

    private val listeners = ConcurrentHashMap<HealthListenerCallback, HealthListener>()

    override fun start() = engine.start()

    override fun stop() = engine.stop()

    override fun wakeNow(source: String) = engine.wakeNow(source)

    override fun checkInNow(source: String): Boolean = engine.checkInNow(source)

    override fun health(): ProtectionState = engine.health().toProtectionState()

    override fun reasons(): List<String> = engine.reasons()

    override fun lastCheckinAt(): Long = engine.lastCheckinAt()

    override fun isForegroundServiceRunning(): Boolean = engine.isForegroundServiceRunning()

    override fun setObserverBaseUrl(url: String) = engine.setObserverBaseUrl(url)

    override fun wasForceStopped(): Boolean = engine.wasForceStopped()

    override fun addHealthListener(listener: HealthListenerCallback) {
        val sdkListener =
            HealthListener { health, reasons, lastCheckinAt, fgsRunning ->
                listener.onHealthChanged(health.toProtectionState(), reasons, lastCheckinAt, fgsRunning)
            }
        listeners[listener] = sdkListener
        engine.addHealthListener(sdkListener)
    }

    override fun removeHealthListener(listener: HealthListenerCallback) {
        listeners.remove(listener)?.let { engine.removeHealthListener(it) }
    }

    private fun Health.toProtectionState(): ProtectionState =
        when (this) {
            Health.PROTECTED -> ProtectionState.PROTECTED
            Health.DEGRADED -> ProtectionState.DEGRADED
            Health.UNKNOWN -> ProtectionState.UNKNOWN
            Health.UNSUPPORTED -> ProtectionState.UNSUPPORTED
        }
}
