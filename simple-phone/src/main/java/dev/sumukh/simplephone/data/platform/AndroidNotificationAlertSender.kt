package dev.sumukh.simplephone.data.platform

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.util.Log
import dev.sumukh.simplephone.core.NotificationAlertSender

/** Posts caregiver alerts as high-priority notifications. */
class AndroidNotificationAlertSender(
    private val context: Context,
) : NotificationAlertSender {
    override fun send(
        title: String,
        body: String,
    ): Boolean =
        try {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH),
            )
            val notification =
                Notification
                    .Builder(context, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_dialog_alert)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(Notification.BigTextStyle().bigText(body))
                    .build()
            manager.notify(NOTIFICATION_ID, notification)
            true
        } catch (t: SecurityException) {
            Log.w(TAG, "notification permission denied", t)
            false
        } catch (t: IllegalArgumentException) {
            Log.w(TAG, "notification could not be built", t)
            false
        }

    companion object {
        private const val TAG = "SimplePhoneNotify"
        private const val CHANNEL_ID = "caregiver_alerts"
        private const val CHANNEL_NAME = "Caregiver alerts"
        private const val NOTIFICATION_ID = 3001
    }
}
