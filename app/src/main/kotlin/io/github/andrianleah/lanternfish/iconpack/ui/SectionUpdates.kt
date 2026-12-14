package io.github.andrianleah.lanternfish.iconpack.ui

import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.iconpack.R
import io.github.andrianleah.lanternfish.iconpack.update.Release
import io.github.andrianleah.lanternfish.iconpack.update.UpdateState

/**
 * Updates, as the mockup's frames draw it: the status card (the installed version, the state, the release's notes and
 * the step to take) and the row that checks GitHub again. A button that goes away while focused hands focus to that
 * row, so the remote never loses it.
 */
@Composable
internal fun SectionUpdates(
    version: String,
    state: UpdateState,
    onCheck: () -> Unit,
    onInstall: () -> Unit,
    onAllow: () -> Unit,
) {
    val check = remember { FocusRequester() }
    var actionFocused by remember { mutableStateOf(false) }
    val action: Pair<String, () -> Unit>? = when (state) {
        is UpdateState.Available -> stringResource(R.string.updates_install) to onInstall
        is UpdateState.DownloadFailed, is UpdateState.InstallFailed -> stringResource(R.string.updates_try_again) to onInstall
        is UpdateState.NeedsPermission -> stringResource(R.string.updates_allow_button) to onAllow
        else -> null
    }
    // Read now, while the button is still there: once it leaves, its focus is cleared before any effect runs.
    val leaving = action == null && actionFocused
    LaunchedEffect(action == null) {
        if (leaving) {
            actionFocused = false
            check.requestFocus()
        }
    }

    PackPanel(
        title = stringResource(R.string.section_updates),
        description = stringResource(R.string.updates_description),
    ) {
        Column(
            Modifier
                .width(1080.dp)
                .background(PackColors.SurfaceContainer, RoundedCornerShape(24.dp))
                .padding(horizontal = 32.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(stringResource(R.string.updates_installed, version), style = PackType.Menu, color = PackColors.ContentPrimary)
            stateLine(state)?.let { Text(it, style = PackType.Secondary, color = PackColors.ContentSecondary) }
            when (state) {
                is UpdateState.Available, is UpdateState.Downloading, is UpdateState.DownloadFailed -> state.release()?.notes?.takeIf { it.isNotEmpty() }?.let { notes ->
                    Spacer(Modifier.height(12.dp))
                    notes.forEach { Note(it) }
                }
                is UpdateState.NeedsPermission -> {
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.updates_allow_hint), style = PackType.Secondary, color = PackColors.ContentSecondary)
                }
                else -> Unit
            }
            if (state is UpdateState.Downloading) {
                Spacer(Modifier.height(16.dp))
                Progress(if (state.total > 0) (state.bytes.toFloat() / state.total).coerceIn(0f, 1f) else 0f)
            }
            action?.let { (label, onClick) ->
                Spacer(Modifier.height(12.dp))
                PillButton(
                    label,
                    onClick,
                    modifier = Modifier.testTag(PackTags.UPDATE_ACTION).onFocusChanged { actionFocused = it.isFocused },
                )
            }
        }
        CheckRow(
            label = stringResource(if (state is UpdateState.CheckFailed) R.string.updates_try_again else R.string.updates_check),
            enabled = state !is UpdateState.Checking && state !is UpdateState.Downloading && state !is UpdateState.Installing,
            onClick = onCheck,
            modifier = Modifier.focusRequester(check).testTag(PackTags.CHECK),
        )
    }
}

private fun UpdateState.release(): Release? = when (this) {
    is UpdateState.Available -> release
    is UpdateState.Downloading -> release
    is UpdateState.DownloadFailed -> release
    is UpdateState.NeedsPermission -> release
    is UpdateState.Installing -> release
    is UpdateState.InstallFailed -> release
    else -> null
}

/** The card's second line; none before the first check. */
@Composable
private fun stateLine(state: UpdateState): String? {
    val context = LocalContext.current
    return when (state) {
        UpdateState.NotChecked -> null
        UpdateState.Checking -> stringResource(R.string.updates_checking)
        UpdateState.UpToDate -> stringResource(R.string.updates_up_to_date)
        UpdateState.CheckFailed -> stringResource(R.string.updates_check_failed)
        is UpdateState.Available -> stringResource(R.string.updates_available, state.release.version.toString())
        is UpdateState.Downloading -> stringResource(
            R.string.updates_downloading,
            state.release.version.toString(),
            Formatter.formatShortFileSize(context, state.bytes),
            Formatter.formatShortFileSize(context, state.total),
        )
        is UpdateState.DownloadFailed -> stringResource(R.string.updates_download_failed)
        is UpdateState.NeedsPermission -> stringResource(R.string.updates_allow)
        is UpdateState.Installing -> stringResource(R.string.updates_installing, state.release.version.toString())
        is UpdateState.InstallFailed -> stringResource(R.string.updates_install_failed)
    }
}

/** One line of the release's notes, its bullet hanging. */
@Composable
private fun Note(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("•", style = PackType.Secondary, color = PackColors.ContentSecondary)
        Text(text, style = PackType.Secondary, color = PackColors.ContentSecondary)
    }
}

/** The download's bar: the card's inner width, 8 tall, the done part in the primary ink. */
@Composable
private fun Progress(fraction: Float) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(8.dp)
            .background(PackColors.SurfaceShape, CircleShape)
            .testTag(PackTags.PROGRESS),
    ) {
        Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(PackColors.ContentPrimary, CircleShape))
    }
}

/** Lanternfish's setting row of kind Value with only a label and the chevron; faded and inert while [enabled] is off. */
@Composable
private fun CheckRow(label: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    FlatSurface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        container = stateTile(focused),
        content = stateOnMenu(focused),
        interactionSource = interaction,
        enabled = enabled,
        modifier = modifier.width(1080.dp).height(74.dp).alpha(if (enabled) 1f else DISABLED_ALPHA),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(PaddingValues(start = 32.dp, end = 28.dp)).align(Alignment.CenterStart),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = PackType.Menu, color = stateOnMenu(focused), maxLines = 1, modifier = Modifier.weight(1f))
            Icon(ImageVector.vectorResource(R.drawable.ic_ui_chevron), contentDescription = null, tint = stateOnTile(focused), modifier = Modifier.size(28.dp))
        }
    }
}
