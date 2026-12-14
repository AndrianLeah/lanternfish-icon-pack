package io.github.andrianleah.lanternfish.iconpack.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.iconpack.R

/**
 * Updates: for now only the installed version, in the mockup's status card. Checking GitHub's releases and
 * installing come with the updater, which adds the card's state line and the row that checks for updates.
 */
@Composable
internal fun SectionUpdates(version: String) {
    PackPanel(
        title = stringResource(R.string.section_updates),
        description = stringResource(R.string.updates_description),
    ) {
        Box(
            Modifier
                .width(1080.dp)
                .background(PackColors.SurfaceContainer, RoundedCornerShape(24.dp))
                .padding(horizontal = 32.dp, vertical = 28.dp),
        ) {
            Text(stringResource(R.string.updates_installed, version), style = PackType.Menu, color = PackColors.ContentPrimary)
        }
    }
}
