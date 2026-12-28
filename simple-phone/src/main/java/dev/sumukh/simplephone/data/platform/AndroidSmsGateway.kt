package dev.sumukh.simplephone.data.platform

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.telephony.SmsManager
import dev.sumukh.simplephone.core.PlatformActionResult
import dev.sumukh.simplephone.core.PlatformFallbackPolicy
import dev.sumukh.simplephone.core.PlatformIntentFactory
import dev.sumukh.simplephone.core.SmsGateway
import dev.sumukh.simplephone.core.SmsMode

/** Sends SMS with SmsManager when permitted, otherwise opens the SMS compose intent. */
class AndroidSmsGateway(
    private val context: Context,
    private val hasSmsPermission: () -> Boolean = {
        context.checkSelfPermission(Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
    },
    private val smsManagerProvider: () -> SmsManager = { defaultSmsManager(context) },
) : SmsGateway {
    override fun smsMode(): SmsMode = PlatformFallbackPolicy.smsMode(hasSmsPermission())

    override fun send(
        phoneNumber: String,
        message: String,
    ): PlatformActionResult =
        when (PlatformFallbackPolicy.smsMode(hasSmsPermission())) {
            SmsMode.DIRECT_SEND -> sendDirect(phoneNumber, message)
            SmsMode.COMPOSE -> openCompose(phoneNumber, message)
        }

    private fun sendDirect(
        phoneNumber: String,
        message: String,
    ): PlatformActionResult =
        try {
            val smsManager = smsManagerProvider()
            val parts = smsManager.divideMessage(message)
            smsManager.sendMultipartTextMessage(phoneNumber, null, parts, null, null)
            PlatformActionResult(succeeded = true)
        } catch (t: IllegalArgumentException) {
            PlatformActionResult(succeeded = false, message = t.message ?: "Unable to send SMS")
        } catch (t: SecurityException) {
            PlatformActionResult(succeeded = false, message = t.message ?: "SMS permission is missing")
        }

    private fun openCompose(
        phoneNumber: String,
        message: String,
    ): PlatformActionResult {
        val spec = PlatformIntentFactory.smsCompose(phoneNumber, message)
        val intent =
            Intent(spec.action, Uri.fromParts("smsto", phoneNumber, null))
                .putExtra(PlatformIntentFactory.EXTRA_SMS_BODY, message)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            PlatformActionResult(succeeded = true, fallbackUsed = true)
        } catch (t: ActivityNotFoundException) {
            PlatformActionResult(
                succeeded = false,
                fallbackUsed = true,
                message = t.message ?: "Unable to open messaging app",
            )
        } catch (t: SecurityException) {
            PlatformActionResult(
                succeeded = false,
                fallbackUsed = true,
                message = t.message ?: "Unable to open messaging app",
            )
        }
    }

    companion object {
        private fun defaultSmsManager(context: Context): SmsManager =
            if (Build.VERSION.SDK_INT >= 31) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
    }
}
