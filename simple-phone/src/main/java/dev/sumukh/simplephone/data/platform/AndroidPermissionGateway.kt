package dev.sumukh.simplephone.data.platform

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import dev.sumukh.simplephone.core.AppPermission
import dev.sumukh.simplephone.core.PermissionGateway

/** Checks runtime permissions and opens the matching system settings screen. */
class AndroidPermissionGateway(
    private val context: Context,
) : PermissionGateway {
    override fun isGranted(permission: AppPermission): Boolean =
        when (permission) {
            AppPermission.NOTIFICATIONS -> notificationsEnabled()
            AppPermission.EXACT_ALARM -> exactAlarmsAllowed()
            AppPermission.BATTERY_OPTIMIZATION -> batteryOptimizationIgnored()
            AppPermission.CALL_PHONE -> hasPermission(Manifest.permission.CALL_PHONE)
            AppPermission.SEND_SMS -> hasPermission(Manifest.permission.SEND_SMS)
            AppPermission.CONTACTS -> hasPermission(Manifest.permission.READ_CONTACTS)
            AppPermission.LOCATION ->
                hasPermission(Manifest.permission.ACCESS_FINE_LOCATION) ||
                    hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
        }

    override fun openSettings(permission: AppPermission) {
        val intent =
            when (permission) {
                AppPermission.NOTIFICATIONS ->
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                AppPermission.EXACT_ALARM ->
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri())
                AppPermission.BATTERY_OPTIMIZATION ->
                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                AppPermission.CALL_PHONE,
                AppPermission.SEND_SMS,
                AppPermission.CONTACTS,
                AppPermission.LOCATION,
                -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri())
            }
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (t: ActivityNotFoundException) {
            Log.w(TAG, "settings screen not found for $permission", t)
        } catch (t: SecurityException) {
            Log.w(TAG, "settings screen denied for $permission", t)
        }
    }

    private fun notificationsEnabled(): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        return manager?.areNotificationsEnabled() ?: true
    }

    private fun exactAlarmsAllowed(): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        val manager = context.getSystemService(AlarmManager::class.java)
        return manager?.canScheduleExactAlarms() ?: false
    }

    private fun batteryOptimizationIgnored(): Boolean {
        val manager = context.getSystemService(PowerManager::class.java)
        return manager?.isIgnoringBatteryOptimizations(context.packageName) ?: false
    }

    private fun hasPermission(permission: String): Boolean = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    private fun packageUri(): Uri = Uri.parse("package:${context.packageName}")

    companion object {
        private const val TAG = "SimplePhonePermissions"
    }
}
