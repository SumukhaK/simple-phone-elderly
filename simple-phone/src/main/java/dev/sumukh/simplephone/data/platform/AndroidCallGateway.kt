package dev.sumukh.simplephone.data.platform

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import dev.sumukh.simplephone.core.CallGateway
import dev.sumukh.simplephone.core.CallMode
import dev.sumukh.simplephone.core.PlatformActionResult
import dev.sumukh.simplephone.core.PlatformFallbackPolicy
import dev.sumukh.simplephone.core.PlatformIntentFactory

/** Places a call with ACTION_CALL when permitted, otherwise opens ACTION_DIAL. */
class AndroidCallGateway(
    private val context: Context,
    private val hasCallPermission: () -> Boolean = {
        context.checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
    },
) : CallGateway {
    override fun callMode(): CallMode = PlatformFallbackPolicy.callMode(hasCallPermission())

    override fun call(phoneNumber: String): PlatformActionResult {
        val spec = PlatformIntentFactory.call(phoneNumber, hasCallPermission())
        val intent =
            Intent(spec.action, Uri.fromParts("tel", phoneNumber, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            PlatformActionResult(succeeded = true, fallbackUsed = spec.action == PlatformIntentFactory.ACTION_DIAL)
        } catch (t: ActivityNotFoundException) {
            PlatformActionResult(
                succeeded = false,
                fallbackUsed = spec.action == PlatformIntentFactory.ACTION_DIAL,
                message = t.message ?: "Unable to open dialer",
            )
        } catch (t: SecurityException) {
            PlatformActionResult(
                succeeded = false,
                fallbackUsed = spec.action == PlatformIntentFactory.ACTION_DIAL,
                message = t.message ?: "Call permission is missing",
            )
        }
    }
}
