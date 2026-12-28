package dev.sumukh.simplephone.data.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import android.util.Log
import dev.sumukh.simplephone.core.AllowedApp
import dev.sumukh.simplephone.core.AppLauncher

/** Lists launchable apps via MAIN/LAUNCHER queries and launches allowlisted packages. */
class AndroidAppLauncher(
    private val context: Context,
) : AppLauncher {
    override fun launchableApps(): List<AllowedApp> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val activities = context.packageManager.queryIntentActivities(intent, 0)
        return activities
            .map { resolveInfo -> toAllowedApp(resolveInfo) }
            .filter { it.packageName != context.packageName }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
            .mapIndexed { index, app -> app.copy(order = index) }
    }

    private fun toAllowedApp(resolveInfo: ResolveInfo): AllowedApp {
        val packageName = resolveInfo.activityInfo.packageName
        return AllowedApp(
            packageName = packageName,
            label = resolveInfo.loadLabel(context.packageManager).toString(),
        )
    }

    override fun launch(packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        return try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (t: ActivityNotFoundException) {
            Log.w(TAG, "app not found: $packageName", t)
            false
        } catch (t: SecurityException) {
            Log.w(TAG, "app launch denied: $packageName", t)
            false
        }
    }

    companion object {
        private const val TAG = "SimplePhoneApps"
    }
}
