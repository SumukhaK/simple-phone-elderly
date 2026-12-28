package dev.sumukh.simplephone.data.platform

import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import dev.sumukh.simplephone.core.RoleGateway

/** Checks and requests the default home role on API 29+. */
class AndroidRoleGateway(
    private val context: Context,
) : RoleGateway {
    override fun isDefaultHome(): Boolean {
        if (Build.VERSION.SDK_INT < 29) return true
        val roleManager = context.getSystemService(RoleManager::class.java)
        return roleManager?.isRoleHeld(RoleManager.ROLE_HOME) ?: false
    }

    override fun requestDefaultHome() {
        if (Build.VERSION.SDK_INT < 29) return
        val roleManager = context.getSystemService(RoleManager::class.java) ?: return
        val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (t: ActivityNotFoundException) {
            Log.w(TAG, "home role request unavailable", t)
        } catch (t: SecurityException) {
            Log.w(TAG, "home role request denied", t)
        }
    }

    companion object {
        private const val TAG = "SimplePhoneRole"
    }
}
