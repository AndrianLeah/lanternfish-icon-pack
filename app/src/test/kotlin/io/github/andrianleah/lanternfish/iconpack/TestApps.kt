package io.github.andrianleah.lanternfish.iconpack

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import org.robolectric.Shadows.shadowOf

/**
 * Installs [pkg], labelled [label], in Robolectric's package manager. Each of its [activities] is a class name and
 * the launcher category it answers `MAIN` with, in the order they are declared.
 */
internal fun PackageManager.installApp(pkg: String, label: String, flags: Int = 0, vararg activities: Pair<String, String>) {
    val app = ApplicationInfo().apply {
        packageName = pkg
        this.flags = flags
        nonLocalizedLabel = label
    }
    val shadow = shadowOf(this)
    shadow.installPackage(
        PackageInfo().apply {
            packageName = pkg
            applicationInfo = app
        },
    )
    for ((name, category) in activities) {
        shadow.addOrUpdateActivity(
            ActivityInfo().apply {
                this.name = name
                packageName = pkg
                applicationInfo = app
                exported = true
            },
        )
        shadow.addIntentFilterForActivity(ComponentName(pkg, name), IntentFilter(Intent.ACTION_MAIN).apply { addCategory(category) })
    }
}

/** Uninstalls [pkg] from Robolectric's package manager, as removing the app from the TV would. */
internal fun PackageManager.uninstallApp(pkg: String) {
    val shadow = shadowOf(this)
    @Suppress("DEPRECATION")
    for (activity in getPackageInfo(pkg, PackageManager.GET_ACTIVITIES).activities.orEmpty()) {
        val component = ComponentName(pkg, activity.name)
        // Robolectric keeps the filters apart from the package, and would still resolve them.
        shadow.clearIntentFilterForActivity(component)
        shadow.removeActivity(component)
    }
    shadow.removePackage(pkg)
}
