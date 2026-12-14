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
    "Rakuten TV" to "tv.wuaki.apptv/tv.rakuten.feature.splash.presentation.SplashActivity",
    "Tubi: Free Movies & TV" to "com.tubitv/com.tubitv.activities.MainActivity",
    "MUBI" to "com.mubi/com.mubi.ui.splash.SplashScreenActivity",
    "Red Bull TV" to "com.nousguide.android.rbtv/com.nousguide.android.rbtv.ui.tv.TvMainActivity",
    "ARTE" to "tv.arte.plus7/tv.arte.plus7.leanback.presentation.main.MainActivity",
    "Viki" to "com.viki.android/com.viki.android.ui.tv.splash.TvSplashActivity",
    "TIMVISION" to "it.telecomitalia.timvision.tv/it.telecomitalia.timvision.tv.ui.launcher.LauncherActivity",
    "Euronews" to "com.euronews.express/com.euronews.express.ui.tv.splash.SplashActivity",
    "Haystack News" to "com.haystack.android/com.haystack.android.tv.ui.splash.SplashActivity",
    "Zattoo: Live TV" to "com.zattoo.player/com.zattoo.android.tv.ui.splash.SplashActivity",
).map { (label, component) ->
    val (pkg, activity) = component.split("/")
    LaunchableApp(pkg, label, activity, isSystem = false, isUpdatedSystem = false)
}
