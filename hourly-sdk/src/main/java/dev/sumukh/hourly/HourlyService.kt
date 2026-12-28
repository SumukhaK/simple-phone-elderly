package dev.sumukh.hourly

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder

/**
 * dataSync foreground service. Keeps the process alive and runs the in-process check-in loop.
 * On Android 15+ it honors the documented 6h/24h dataSync limit through onTimeout().
 */
class HourlyService : Service() {

    private var worker: Thread? = null
    @Volatile
    private var looping = false

    override fun onCreate() {
        super.onCreate()
        createChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIF_ID, notification)
        }
        isRunning = true
        StateStore.get(this).fgsStarted(System.currentTimeMillis())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        Thread { Engine.wake(applicationContext, "service_start") }.start()
        startLoop()
        return START_STICKY
    }

    private fun startLoop() {
        if (looping) return
        looping = true
        val interval = AppConfig.duty.intervalMs.coerceAtLeast(1_000L)
        worker = Thread {
            while (looping) {
                try {
                    Thread.sleep(interval)
                } catch (e: InterruptedException) {
                    break
                }
                if (!looping) break
                if (Engine.fgsLoopCheckin) Engine.wake(applicationContext, "fgs")
            }
        }.also {
            it.isDaemon = true
            it.name = "hourly-fgs-loop"
            it.start()
        }
    }

    /** Android 15+ dataSync foreground-service time limit reached. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        StateStore.get(this).markFgsTimeout(System.currentTimeMillis())
        Engine.wake(applicationContext, "fgs_timeout")
        stopSelf()
    }

    override fun onDestroy() {
        looping = false
        worker?.interrupt()
        isRunning = false
        StateStore.get(this).fgsStopped(System.currentTimeMillis())
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Hourly check-in", NotificationManager.IMPORTANCE_LOW),
        )
    }

    private fun buildNotification(): Notification {
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_sync)
            .setContentTitle("Hourly check-in")
            .setContentText("Keeping the hourly check-in")
            .setOngoing(true)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "hourly_fgs"
        const val NOTIF_ID = 1001
        const val ACTION_STOP = "dev.sumukh.hourly.action.STOP_FGS"

        @Volatile
        var isRunning: Boolean = false
            private set

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, HourlyService::class.java))
        }
    }
}
