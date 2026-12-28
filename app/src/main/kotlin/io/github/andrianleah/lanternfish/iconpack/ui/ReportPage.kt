package io.github.andrianleah.lanternfish.iconpack.ui

import android.content.Context
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.iconpack.R
import io.github.andrianleah.lanternfish.iconpack.report.Report
import io.github.andrianleah.lanternfish.iconpack.report.Reports
import java.time.Instant

/** The side of the card on this page: the longest report, of 89 modules and its margin, has 8 px for each. */
private const val REPORT_CARD_DP = 776

/**
 * The code that takes a [report] to a phone, right [afterCrash] or from About, over the whole screen. [onShown] is said once
 * it has been drawn; the button and Back call [onLeave].
 */
@Composable
internal fun ReportPage(report: Report, afterCrash: Boolean, onShown: () -> Unit, onLeave: () -> Unit) {
    val leave = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        leave.requestFocus()
        // The first frame may still be to come: at the second one it has been drawn.
        repeat(2) { withFrameNanos {} }
        onShown()
    }
    BackHandler(onBack = onLeave)
    val matrix = remember(report) { qrMatrix(report.link) }

    Row(
        Modifier.fillMaxSize().background(PackColors.Background).keepsFocus().padding(horizontal = 120.dp),
        horizontalArrangement = Arrangement.spacedBy(80.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Text(
                stringResource(if (afterCrash) R.string.report_crashed else R.string.report_name),
                style = PackType.ScreenTitle,
                color = PackColors.ContentPrimary,
            )
            Text(
                stringResource(if (report.crashedAt == null) R.string.report_write else R.string.report_read),
                style = PackType.Menu,
                color = PackColors.ContentPrimary,
            )
            Text(note(report, afterCrash), style = PackType.Secondary, color = PackColors.ContentSecondary)
            PillButton(
                stringResource(if (afterCrash) R.string.report_continue else R.string.close),
                onLeave,
                Modifier.padding(top = 16.dp).focusRequester(leave).testTag(PackTags.CLOSE),
            )
        }
        QrCode(matrix, stringResource(R.string.report_qr), Modifier.size(REPORT_CARD_DP.dp).testTag(PackTags.QR))
    }
}

/** What the report is about, and what it never has. */
@Composable
private fun note(report: Report, afterCrash: Boolean): String {
    val context = LocalContext.current
    val at = report.crashedAt
    return when {
        afterCrash -> stringResource(R.string.report_note_crashed)
        at != null -> stringResource(
            R.string.report_note_last,
            context.format(at, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_NO_YEAR),
            context.format(at, DateUtils.FORMAT_SHOW_TIME),
        )
        else -> stringResource(R.string.report_note_none)
    }
}

/** When the last crash was, for the row in About. */
@Composable
internal fun lastCrashOf(at: Instant): String {
    val flags = DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_NO_YEAR or DateUtils.FORMAT_ABBREV_MONTH or DateUtils.FORMAT_SHOW_TIME
    return stringResource(R.string.report_last, LocalContext.current.format(at, flags))
}

private fun Context.format(at: Instant, flags: Int): String = DateUtils.formatDateTime(this, at.toEpochMilli(), flags)

/** From About: the last crash, or, without one, what can be said for any other problem. */
@Composable
internal fun ReportFromAbout(reports: Reports, onClose: () -> Unit) {
    val crash by reports.last.collectAsState()
    val none by produceState<Report?>(null) { value = reports.now() }
    val report = crash ?: none ?: return
    key(report) {
        ReportPage(report, afterCrash = false, onShown = { if (report.crashedAt != null) reports.shown(report) }, onLeave = onClose)
    }
}
