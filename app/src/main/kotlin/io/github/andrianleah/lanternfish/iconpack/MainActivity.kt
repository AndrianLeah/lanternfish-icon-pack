package io.github.andrianleah.lanternfish.iconpack

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import io.github.andrianleah.lanternfish.iconpack.ui.PackPanel
import io.github.andrianleah.lanternfish.iconpack.ui.PackScreen
import io.github.andrianleah.lanternfish.iconpack.ui.PackSection
import io.github.andrianleah.lanternfish.iconpack.ui.PackTheme
import io.github.andrianleah.lanternfish.iconpack.ui.SectionInfo
import io.github.andrianleah.lanternfish.iconpack.ui.SectionUpdates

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
    PackScreen(section, onSection = { section = it }) { shown ->
        when (shown) {
            PackSection.ICONS ->
                PackPanel(stringResource(R.string.section_icons), stringResource(R.string.icons_description)) {}
            PackSection.TO_DRAW ->
                PackPanel(stringResource(R.string.section_to_draw), stringResource(R.string.to_draw_description)) {}
            PackSection.UPDATES -> SectionUpdates(version)
            PackSection.INFO -> SectionInfo(version)
        }
    }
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
