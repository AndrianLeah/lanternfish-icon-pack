package io.github.andrianleah.lanternfish.iconpack.data

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build

/**
 * An app the TV can launch: its package, its own label, the activity a launcher opens, and whether it came with the
 * system ([isSystem]) and has been updated since ([isUpdatedSystem]).
 */
data class LaunchableApp(
    val packageName: String,
    val label: String,
    val activity: String,
    val isSystem: Boolean,
    val isUpdatedSystem: Boolean,
)

/** The apps the TV can launch, read with Lanternfish's rule; the pack's `<queries>` lets it see them. */
object InstalledApps {
    /**
     * One entry per package: its first `LEANBACK_LAUNCHER` activity, or for a package with none, its first
     * `LAUNCHER` activity. It reads other packages' labels, so call it off the main thread.
     */
    fun query(pm: PackageManager): List<LaunchableApp> {
        val leanback = pm.launchers(Intent.CATEGORY_LEANBACK_LAUNCHER).distinctBy { it.activityInfo.packageName }
        val leanbackPackages = leanback.mapTo(HashSet()) { it.activityInfo.packageName }
        val phone = pm.launchers(Intent.CATEGORY_LAUNCHER)
            .filter { it.activityInfo.packageName !in leanbackPackages }
            .distinctBy { it.activityInfo.packageName }
        return (leanback + phone).map { it.toApp(pm) }
    }

    private fun PackageManager.launchers(category: String): List<ResolveInfo> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            queryIntentActivities(intent, 0)
        }
    }

    private fun ResolveInfo.toApp(pm: PackageManager): LaunchableApp {
        val flags = activityInfo.applicationInfo.flags
        return LaunchableApp(
            packageName = activityInfo.packageName,
            label = loadLabel(pm).toString(),
            activity = activityInfo.name,
            isSystem = flags and ApplicationInfo.FLAG_SYSTEM != 0,
            isUpdatedSystem = flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0,
        )
    }
}
