package dev.sumukh.hourly

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Re-arms after reboot, app update, and clock changes.
 * On Android 15+ the plan itself forbids starting a dataSync foreground service from boot;
 * alarms and WorkManager carry the app until a later wake.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext
        val action = intent?.action
        val fromBoot = action == Intent.ACTION_BOOT_COMPLETED
        // On a real reboot the system clears pending alarms; AlarmScheduler.ensure sees no
        // pending intent and schedules a fresh one. Do not clear the stored alarm mode here:
        // a late boot/time broadcast must not push the pending alarm forward.
        // WorkManager restores its own jobs after reboot; reset only on BOOT_COMPLETED.
        if (fromBoot) WorkScheduler.reset(app)
        val pending = goAsync()
        Thread {
            try {
                Engine.wake(app, "boot", fromBoot)
            } finally {
                pending.finish()
            }
        }.start()
    }
}

/** Local stand-in for a high-priority push wake-up. Sent by the harness stub sender only. */
class PushStubReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext
        val pending = goAsync()
        Thread {
            try {
                Engine.wake(app, "push")
            } finally {
                pending.finish()
            }
        }.start()
    }
}
