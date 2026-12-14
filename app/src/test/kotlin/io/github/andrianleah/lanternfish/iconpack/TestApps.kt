package io.github.andrianleah.lanternfish.iconpack

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import io.github.andrianleah.lanternfish.iconpack.data.LaunchableApp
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

/**
 * Ten TV apps as a real request would name them: store-style labels, and package and activity names as long as the
 * real ones, about 100 bytes a line in the request's `apps` field. None is one the pack already has an icon for, so
 * the To draw list shows all ten.
 */
internal val realisticTenApps: List<LaunchableApp> = listOf(
    "Paramount+" to "com.cbs.ott/com.cbs.app.tv.ui.activity.SplashActivity",
    "Netflix" to "com.netflix.ninja/com.netflix.ninja.MainActivity",
    "Disney+" to "com.disney.disneyplus/com.bamtechmedia.dominguez.main.MainActivity",
    "Plex: Stream Movies & TV" to "com.plexapp.android/com.plexapp.plex.activities.SplashActivity",
    "Kodi" to "org.xbmc.kodi/org.xbmc.kodi.Splash",
    "Apple TV" to "com.apple.atve.androidtv.appletv/com.apple.atve.androidtv.appletv.MainActivity",
    "RaiPlay" to "it.rainet.androidtv/it.rainet.androidtv.ui.splash.view.SplashScreenActivity",
    "Mediaset Infinity TV" to "it.mediaset.infinitytv/it.mediaset.infinitytv.android.ui.launcher.LauncherActivity",
    "DAZN: Watch Live Sports" to "com.dazn/com.dazn.startup.implementation.splash.presentation.view.SplashActivity",
    "Crunchyroll" to "com.crunchyroll.crunchyroid/com.crunchyroll.startup.ui.StartupActivity",
).map { (label, component) ->
    val (pkg, activity) = component.split("/")
    LaunchableApp(pkg, label, activity, isSystem = false, isUpdatedSystem = false)
}
