package io.github.andrianleah.lanternfish.iconpack.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.andrianleah.lanternfish.iconpack.report.Report
import io.github.andrianleah.lanternfish.iconpack.report.Reports

/**
 * The [pack], and before it, where one is waiting, the report of a crash that hasn't been shown. Until it is left nothing of
 * the pack begins: what crashed may be what comes first. With nothing to look for the pack is there at once.
 */
@Composable
internal fun BeforeAll(reports: Reports, pack: @Composable () -> Unit) {
    // Neither is saved: a screen that Android brings back after another crash looks again.
    var looking by remember { mutableStateOf(reports.waiting) }
    var report by remember { mutableStateOf<Report?>(null) }
    val crash = report
    when {
        // The window is black until then.
        looking -> LaunchedEffect(Unit) {
            report = reports.toShow()
            looking = false
        }
        crash != null -> Box(backToHandlers()) {
            ReportPage(
                crash,
                afterCrash = true,
                onShown = { reports.shown(crash) },
                onLeave = {
                    reports.left(crash)
                    report = null
                },
            )
        }
        else -> pack()
    }
}
