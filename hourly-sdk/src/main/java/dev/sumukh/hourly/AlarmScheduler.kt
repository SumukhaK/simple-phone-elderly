package dev.sumukh.hourly

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.sumukh.hourly.core.AlarmMode

/**
 * Alarm chain. Uses setExactAndAllowWhileIdle only when the platform allows exact alarms,
 * otherwise setAndAllowWhileIdle. Never uses setAlarmClock (Honor flags frequent alarm-clock use).
 */
object AlarmScheduler {
    private const val RC = 42

    fun ensure(ctx: Context, mode: AlarmMode, intervalMs: Long) {
        if (mode == AlarmMode.NONE || intervalMs <= 0) {
            cancel(ctx)
            return
        }
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val store = StateStore.get(ctx)
        val intent = Intent(ctx, AlarmReceiver::class.java)
        val existing = PendingIntent.getBroadcast(
            ctx, RC, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (existing != null && store.alarmModeStored == mode.name) return
        if (existing != null) am.cancel(existing)

        val effective = if (mode == AlarmMode.EXACT_ALLOW_WHILE_IDLE && am.canScheduleExactAlarms()) {
            AlarmMode.EXACT_ALLOW_WHILE_IDLE
        } else {
            AlarmMode.INEXACT_ALLOW_WHILE_IDLE
        }
        val pi = PendingIntent.getBroadcast(
            ctx, RC, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val at = System.currentTimeMillis() + intervalMs
        if (effective == AlarmMode.EXACT_ALLOW_WHILE_IDLE) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
        store.alarmModeStored = effective.name
    }

    fun cancel(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(
            ctx, RC, Intent(ctx, AlarmReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) am.cancel(pi)
        StateStore.get(ctx).alarmModeStored = null
    }

    fun onFired(ctx: Context) {
        StateStore.get(ctx).alarmModeStored = null
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext
        AlarmScheduler.onFired(app)
        val pending = goAsync()
        Thread {
            try {
                Engine.wake(app, "alarm")
            } finally {
                pending.finish()
            }
        }.start()
    }
}
