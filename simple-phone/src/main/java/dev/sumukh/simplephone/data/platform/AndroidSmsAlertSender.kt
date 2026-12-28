package dev.sumukh.simplephone.data.platform

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import android.util.Log
import dev.sumukh.simplephone.core.SmsAlertSender

/** Sends caregiver alert SMS when SEND_SMS is granted. */
class AndroidSmsAlertSender(
    private val context: Context,
    private val hasSmsPermission: () -> Boolean = {
        context.checkSelfPermission(Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
    },
) : SmsAlertSender {
    override fun sendAlert(
        phoneNumber: String,
        message: String,
    ): Boolean {
        if (!hasSmsPermission()) return false
        return try {
            val smsManager =
                if (Build.VERSION.SDK_INT >= 31) {
                    context.getSystemService(SmsManager::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    SmsManager.getDefault()
                }
            val parts = smsManager.divideMessage(message)
            smsManager.sendMultipartTextMessage(phoneNumber, null, parts, null, null)
            true
        } catch (t: IllegalArgumentException) {
            Log.w(TAG, "alert SMS could not be sent", t)
            false
        } catch (t: SecurityException) {
            Log.w(TAG, "alert SMS permission denied", t)
            false
        }
    }

    companion object {
        private const val TAG = "SimplePhoneSmsAlert"
    }
}
