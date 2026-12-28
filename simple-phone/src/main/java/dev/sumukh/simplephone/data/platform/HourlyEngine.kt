package dev.sumukh.simplephone.data.platform

import dev.sumukh.hourly.HealthListener
import dev.sumukh.hourly.HourlyManager
import dev.sumukh.hourly.core.Health

/** Internal seam over HourlyManager so the adapter can be unit-tested on the JVM. */
internal interface HourlyEngine {
    fun start()

    fun stop()

    fun wakeNow(source: String)

    fun checkInNow(source: String): Boolean

    fun health(): Health

    fun reasons(): List<String>

    fun lastCheckinAt(): Long

    fun isForegroundServiceRunning(): Boolean

    fun setObserverBaseUrl(url: String)

    fun addHealthListener(listener: HealthListener)

    fun removeHealthListener(listener: HealthListener)

    fun wasForceStopped(): Boolean
}

internal class HourlyManagerEngine(
    private val manager: HourlyManager,
) : HourlyEngine {
    override fun start() = manager.start()

    override fun stop() = manager.stop()

    override fun wakeNow(source: String) = manager.wakeNow(source)

    override fun checkInNow(source: String): Boolean = manager.checkInNow(source)

    override fun health(): Health = manager.health()

    override fun reasons(): List<String> = manager.reasons()

    override fun lastCheckinAt(): Long = manager.lastCheckinAt()

    override fun isForegroundServiceRunning(): Boolean = manager.isForegroundServiceRunning()

    override fun setObserverBaseUrl(url: String) = manager.setObserverBaseUrl(url)

    override fun addHealthListener(listener: HealthListener) = manager.addHealthListener(listener)

    override fun removeHealthListener(listener: HealthListener) = manager.removeHealthListener(listener)

    override fun wasForceStopped(): Boolean = manager.wasForceStopped()
}
