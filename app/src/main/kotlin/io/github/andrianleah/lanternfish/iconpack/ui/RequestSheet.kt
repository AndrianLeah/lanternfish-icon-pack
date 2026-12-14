package io.github.andrianleah.lanternfish.iconpack.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.iconpack.R
import io.github.andrianleah.lanternfish.iconpack.data.LaunchableApp
import io.github.andrianleah.lanternfish.iconpack.data.requestUrl
import io.nayuki.qrcodegen.DataTooLongException

/** As Lanternfish's `PickerSheet`: rounded on the side that faces the screen. */
private val SheetShape = RoundedCornerShape(topStart = 32.dp, bottomStart = 32.dp)

private val SheetWidth = 620.dp

/**
 * The request's sheet, from the right over the dimmed screen, laid out as Lanternfish's picker sheets: how many icons
 * [apps] asks for, how to scan, the QR code of their request, and Close. Focus starts on Close and stays in the sheet;
 * Close and Back call [onClose].
 */
@Composable
internal fun RequestSheet(apps: List<LaunchableApp>, onClose: () -> Unit) {
    val close = remember { FocusRequester() }
    var shown by remember { mutableStateOf(false) }
    // As Lanternfish's LauncherMotion.spring(): a little overshoot.
    val slide by animateDpAsState(if (shown) 0.dp else SheetWidth, spring(dampingRatio = 0.8f, stiffness = 380f), label = "slide")
    LaunchedEffect(Unit) {
        shown = true
        close.requestFocus()
    }
    // The screen sends every Back to the activity's dispatcher, whose newest handler is this one while the sheet is open.
    BackHandler(onBack = onClose)

    // Null when even the largest code can't hold the request, as with ten long labels in Chinese. Only that is caught.
    val matrix = remember(apps) {
        val url = requestUrl(apps)
        try {
            qrMatrix(url)
        } catch (_: DataTooLongException) {
            null
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .testTag(PackTags.REQUEST_SHEET)
            .focusProperties { onExit = { if (requestedFocusDirection in DpadDirections) cancelFocusChange() } }
            .focusGroup(),
    ) {
        Column(
            Modifier
                .align(Alignment.CenterEnd)
                .offset(x = slide)
                .width(SheetWidth)
                .fillMaxHeight()
                .dropShadow(SheetShape, Shadow(radius = 80.dp, color = Color.Black.copy(alpha = 0.8f), offset = DpOffset((-24).dp, 0.dp)))
                .background(PackColors.SurfaceContainerHigh, SheetShape)
                .padding(start = 40.dp, top = 96.dp, end = 40.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                pluralStringResource(R.plurals.request_title, apps.size, apps.size),
                style = PackType.SectionTitle,
                color = PackColors.ContentPrimary,
            )
            Text(stringResource(R.string.request_scan), style = PackType.Secondary, color = PackColors.ContentSecondary)
            Spacer(Modifier.height(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(32.dp)) {
                if (matrix != null) {
                    QrCode(matrix, stringResource(R.string.request_qr), Modifier.size(QR_CARD_DP.dp).testTag(PackTags.QR))
                } else {
                    Text(stringResource(R.string.request_too_long), style = PackType.Menu, color = PackColors.ContentPrimary)
                }
                PillButton(
                    label = stringResource(R.string.request_close),
                    onClick = onClose,
                    modifier = Modifier.focusRequester(close).testTag(PackTags.CLOSE),
                )
            }
        }
    }
}
