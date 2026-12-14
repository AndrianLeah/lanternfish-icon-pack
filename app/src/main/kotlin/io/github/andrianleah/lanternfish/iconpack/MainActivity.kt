package io.github.andrianleah.lanternfish.iconpack

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.andrianleah.lanternfish.iconpack.data.InstalledApps
import io.github.andrianleah.lanternfish.iconpack.data.LaunchableApp
import io.github.andrianleah.lanternfish.iconpack.data.PackIndex
import io.github.andrianleah.lanternfish.iconpack.data.missingApps
import io.github.andrianleah.lanternfish.iconpack.ui.PackScreen
import io.github.andrianleah.lanternfish.iconpack.ui.PackSection
import io.github.andrianleah.lanternfish.iconpack.ui.PackTheme
import io.github.andrianleah.lanternfish.iconpack.ui.SectionIcons
import io.github.andrianleah.lanternfish.iconpack.ui.SectionInfo
import io.github.andrianleah.lanternfish.iconpack.ui.SectionToDraw
import io.github.andrianleah.lanternfish.iconpack.ui.SectionUpdates
import io.github.andrianleah.lanternfish.iconpack.ui.rememberCheckedApps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The pack's own screen, opened from the TV's app row or from any launcher. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val version = installedVersion()
        setContent { PackTheme { PackApp(version) } }
    }
}

/** The screen with each section's panel; it opens on Icons. */
@Composable
internal fun PackApp(version: String) {
    var section by rememberSaveable { mutableStateOf(PackSection.ICONS) }
    val context = LocalContext.current
    val index = remember(context) { PackIndex.read(context) }
    val missing = rememberMissingApps(index)
    val checked = rememberCheckedApps()
    LaunchedEffect(missing) {
        if (missing != null) checked.keepOnly(missing.mapTo(HashSet()) { it.packageName })
    }
    PackScreen(section, onSection = { section = it }) { shown ->
        when (shown) {
            PackSection.ICONS -> SectionIcons(index.icons)
            PackSection.TO_DRAW -> SectionToDraw(missing, checked.checked, checked::toggle)
            PackSection.UPDATES -> SectionUpdates(version)
            PackSection.INFO -> SectionInfo(version)
        }
    }
}

/**
 * The installed apps still to draw, read off the main thread each time the pack comes to the front, so an app
 * installed meanwhile shows up; null until the first reading ends.
 */
@Composable
private fun rememberMissingApps(index: PackIndex): List<LaunchableApp>? {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val apps by produceState<List<LaunchableApp>?>(null, context, lifecycle, index) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            value = withContext(Dispatchers.IO) {
                missingApps(InstalledApps.query(context.packageManager), index.covered, context.packageName)
            }
        }
    }
    return apps
}

/** The installed pack's `versionName`, as About and Updates show it. */
internal fun Context.installedVersion(): String {
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(packageName, 0)
    }
    return info.versionName.orEmpty()
}
