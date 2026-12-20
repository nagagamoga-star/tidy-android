package com.naga.tidy.data

import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Process
import android.os.storage.StorageManager

/**
 * Per-app storage sizes via StorageStatsManager. This needs the special
 * "Usage access" permission (PACKAGE_USAGE_STATS); without it every query
 * throws and the UI shows a grant-access card.
 *
 * Note: this reports sizes only. Android does not let one app clear another
 * app's cache or delete its files (e.g. CODM's data in Android/data), so
 * the UI deep-links to each app's system storage page instead.
 *
 * Android 11+ hides most installed packages unless the manifest declares
 * matching <queries>. Tidy asks for launcher apps and Call of Duty: Mobile
 * so the Apps screen can see them.
 */
object AppStats {

    const val CODM_PACKAGE = "com.activision.callofduty.shooter"

    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /**
     * All user-facing apps with storage stats, largest cache first.
     * Call from a background thread. Returns empty list without usage access.
     */
    fun loadApps(context: Context): List<AppStorage> {
        if (!hasUsageAccess(context)) return emptyList()
        val statsManager =
            context.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager
        val pm = context.packageManager
        val user = Process.myUserHandle()

        val packages = visiblePackages(pm)
        val result = ArrayList<AppStorage>()
        for (packageName in packages) {
            val info = try {
                pm.getApplicationInfo(packageName, 0)
            } catch (e: Exception) {
                continue
            }

            // Skip pure system apps with no launcher presence noise, but keep
            // updated system apps and anything with meaningful cache.
            val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdatedSystem =
                (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            if (isSystem && !isUpdatedSystem && info.packageName != CODM_PACKAGE) continue

            try {
                val stats = statsManager.queryStatsForPackage(
                    StorageManager.UUID_DEFAULT,
                    info.packageName,
                    user
                )
                val label = pm.getApplicationLabel(info).toString()
                result.add(
                    AppStorage(
                        label = label,
                        packageName = info.packageName,
                        appBytes = stats.appBytes,
                        dataBytes = stats.dataBytes,
                        cacheBytes = stats.cacheBytes
                    )
                )
            } catch (e: Exception) {
                // Package vanished or stats unavailable; skip it.
            }
        }
        return result.sortedByDescending { it.cacheBytes }
    }

    /**
     * Launcher apps plus CODM. Relies on the manifest <queries> block so
     * Android 11+ package visibility does not hide them.
     */
    internal fun visiblePackages(pm: PackageManager): Set<String> {
        val packages = LinkedHashSet<String>()
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        try {
            pm.queryIntentActivities(launcher, 0).forEach { resolve ->
                packages.add(resolve.activityInfo.packageName)
            }
        } catch (_: Exception) {
        }
        packages.add(CODM_PACKAGE)
        try {
            pm.getInstalledApplications(0).forEach { info ->
                packages.add(info.packageName)
            }
        } catch (_: Exception) {
        }
        return packages
    }
}
