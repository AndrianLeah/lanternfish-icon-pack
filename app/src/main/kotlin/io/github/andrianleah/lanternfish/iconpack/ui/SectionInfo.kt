package io.github.andrianleah.lanternfish.iconpack.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.iconpack.R
import java.time.Instant

/**
 * About: the pack and its version, the licence, the repository, and the row that opens the report of the [lastCrash], or of
 * any other problem. [reporting] while that is open.
 */
@Composable
internal fun SectionInfo(version: String, lastCrash: Instant?, reporting: Boolean, onReport: () -> Unit) {
    val report = remember { FocusRequester() }
    var wasReporting by remember { mutableStateOf(false) }
    // The report took focus from its row, which has it back.
    LaunchedEffect(reporting) {
        if (wasReporting && !reporting) report.requestFocus()
        wasReporting = reporting
    }
    PackPanel(
        title = stringResource(R.string.section_info),
        description = stringResource(R.string.info_description),
    ) {
        InfoRow(stringResource(R.string.app_name), stringResource(R.string.info_version, version))
        InfoRow(stringResource(R.string.info_licence), stringResource(R.string.info_licence_value))
        InfoRow(stringResource(R.string.info_source), stringResource(R.string.info_source_value))
        ValueRow(
            stringResource(R.string.report_name),
            onReport,
            Modifier.focusRequester(report).testTag(PackTags.REPORT),
            value = lastCrash?.let { lastCrashOf(it) },
        )
        Spacer(Modifier.height(4.dp))
        PanelDescription(stringResource(R.string.info_trademarks))
    }
}

/** Lanternfish's setting row of kind Info: a label and its value, which nothing can focus. */
@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        Modifier
            .width(1080.dp)
            .height(74.dp)
            .background(stateTile(focused = false), RoundedCornerShape(24.dp))
            .padding(PaddingValues(start = 32.dp, top = 20.dp, end = 28.dp, bottom = 20.dp))
            // Read as one line: the label, then its value.
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = PackType.Menu, color = stateOnMenu(focused = false), maxLines = 1, modifier = Modifier.weight(1f))
        Text(value, style = PackType.Secondary, color = stateOnTile(focused = false), maxLines = 1)
    }
}
