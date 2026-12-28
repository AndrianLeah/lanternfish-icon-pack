package io.github.andrianleah.lanternfish.iconpack

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.andrianleah.lanternfish.iconpack.data.InstalledApps
import io.github.andrianleah.lanternfish.iconpack.data.LaunchableApp
import io.github.andrianleah.lanternfish.iconpack.data.PackIndex
import io.github.andrianleah.lanternfish.iconpack.data.missingApps
import io.github.andrianleah.lanternfish.iconpack.report.Reports
import io.github.andrianleah.lanternfish.iconpack.ui.BeforeAll
import io.github.andrianleah.lanternfish.iconpack.ui.PackScreen
import io.github.andrianleah.lanternfish.iconpack.ui.PackSection
import io.github.andrianleah.lanternfish.iconpack.ui.PackTheme
import io.github.andrianleah.lanternfish.iconpack.ui.ReportFromAbout
import io.github.andrianleah.lanternfish.iconpack.ui.RequestSheet
import io.github.andrianleah.lanternfish.iconpack.ui.SectionIcons
import io.github.andrianleah.lanternfish.iconpack.ui.SectionInfo
import io.github.andrianleah.lanternfish.iconpack.ui.SectionToDraw
import io.github.andrianleah.lanternfish.iconpack.ui.SectionUpdates
import io.github.andrianleah.lanternfish.iconpack.ui.rememberCheckedApps
import io.github.andrianleah.lanternfish.iconpack.update.ApkDownloader
import io.github.andrianleah.lanternfish.iconpack.update.GitHubReleases
import io.github.andrianleah.lanternfish.iconpack.update.UpdateInstaller
import io.github.andrianleah.lanternfish.iconpack.update.UpdateState
import io.github.andrianleah.lanternfish.iconpack.update.Updater
import io.github.andrianleah.lanternfish.iconpack.update.Version
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The pack's own screen, opened from the TV's app row or from any launcher. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as IconPackApp
        val reports = app.reports
        setContent {
            PackTheme {
                BeforeAll(reports) {
                    val version = remember { installedVersion() }
                    val updater = remember { updater(version) }
                    PackApp(version, updater, reports, onSection = { app.run.section(it.inReport) })
                }
            }
        }
    }

    /** It checks when the screen comes to the front (PackApp): the pack runs nothing in the background. */
    private fun updater(version: String) = Updater(
        GitHubReleases("LanternfishIconPack/$version"),
        Version.parse(version) ?: Version(0, 0, 0),
        ApkDownloader(File(cacheDir, "updates")),
        UpdateInstaller(this),
        lifecycleScope,
    )
}

/**
 * The screen with each section's panel; it opens on Icons. [updater] drives Updates (none in tests that don't need it:
 * the section then shows the version only) and [reports] what About reports. [onSection] hears of each section that shows.
 * [installedApps] reads the apps the TV can launch, the system's own list
 * unless a test says otherwise.
 */
@Composable
internal fun PackApp(
    version: String,
    updater: Updater? = null,
    reports: Reports? = null,
    onSection: (PackSection) -> Unit = {},
    installedApps: (PackageManager) -> List<LaunchableApp> = InstalledApps::query,
) {
    var section by rememberSaveable { mutableStateOf(PackSection.ICONS) }
    val context = LocalContext.current
    val index = remember(context) { PackIndex.read(context) }
    val missing = rememberMissingApps(index, installedApps)
    val checked = rememberCheckedApps()
    LaunchedEffect(missing) {
        if (missing != null) checked.keepOnly(missing.mapTo(HashSet()) { it.packageName })
    }
    // What a request names: the checked apps, in the list's order. The sheet closes when none is left.
    val chosen = missing.orEmpty().filter { it.packageName in checked.checked }
    var requesting by remember { mutableStateOf(false) }
    val sheetOpen = requesting && chosen.isNotEmpty()
    LaunchedEffect(sheetOpen) { if (!sheetOpen) requesting = false }
    var reporting by remember { mutableStateOf(false) }
    LaunchedEffect(section) { onSection(section) }
    val update = updater?.state?.collectAsState()?.value ?: UpdateState.NotChecked
    // Each time the pack comes to the front: a check when the last is old, or a step back from the system's screens.
    LifecycleResumeEffect(updater) {
        updater?.onResume()
        onPauseOrDispose {}
    }

    PackScreen(
        section,
        onSection = { section = it },
        overlay = {
            if (sheetOpen) RequestSheet(chosen, onClose = { requesting = false })
            if (reporting && reports != null) ReportFromAbout(reports, onClose = { reporting = false })
        },
        badges = if (update.hasRelease()) setOf(PackSection.UPDATES) else emptySet(),
    ) { shown ->
        when (shown) {
            PackSection.ICONS -> SectionIcons(index.icons)
            PackSection.TO_DRAW -> SectionToDraw(
                apps = missing,
                checked = checked.checked,
                onToggle = checked::toggle,
                refused = checked.refused,
                requesting = sheetOpen,
                onRequest = { requesting = chosen.isNotEmpty() },
                focusSidebar = { focusSidebar() },
            )
            PackSection.UPDATES -> SectionUpdates(
                version,
                update,
                onCheck = { updater?.check() },
                onInstall = { updater?.install() },
                onAllow = {
                    updater?.permissionSettings()?.let { settings ->
                        runCatching { context.startActivity(settings) }.onFailure { Log.w(TAG, "Couldn't open the install setting", it) }
                    }
                },
            )
            PackSection.INFO -> SectionInfo(
                version,
                lastCrash = reports?.last?.collectAsState()?.value?.crashedAt,
                reporting = reporting,
                onReport = { reporting = reports != null },
            )
        }
    }
}

/**
 * The installed apps still to draw, read off the main thread each time the pack comes to the front, so an app
 * installed meanwhile shows up; null until the first reading ends. A reading that fails, as when the system's package
 * service dies, keeps the last list.
 */
@Composable
private fun rememberMissingApps(index: PackIndex, installedApps: (PackageManager) -> List<LaunchableApp>): List<LaunchableApp>? {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val read by rememberUpdatedState(installedApps)
    val apps by produceState<List<LaunchableApp>?>(null, context, lifecycle, index) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val missing = withContext(Dispatchers.IO) {
                runCatching { missingApps(read(context.packageManager), index.covered, context.packageName) }
                    .onFailure { Log.w(TAG, "Couldn't read the installed apps", it) }
                    .getOrNull()
            }
            if (missing != null) value = missing
        }
    }
    return apps
}

private const val TAG = "LanternfishIconPack"

/** A newer version is out and not installed yet: Updates shows its dot. */
private fun UpdateState.hasRelease(): Boolean = when (this) {
    is UpdateState.Available, is UpdateState.Downloading, is UpdateState.DownloadFailed,
    is UpdateState.NeedsPermission, is UpdateState.Installing, is UpdateState.InstallFailed -> true
    else -> false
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
