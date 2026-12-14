package io.github.andrianleah.lanternfish.iconpack.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.iconpack.R
import io.github.andrianleah.lanternfish.iconpack.data.PackIcon

private const val COLUMNS = 5
private val TileWidth = 204.dp

/** As Lanternfish's `Dimens.Gap`. */
private val Gap = 14.dp

/** Icons: the pack's icons in Lanternfish's grid, five to a row, each tile with the name of its app. */
@Composable
internal fun SectionIcons(icons: List<PackIcon>) {
    PackPanel(
        title = stringResource(R.string.section_icons),
        description = stringResource(R.string.icons_description),
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(COLUMNS),
            modifier = Modifier.width(TileWidth * COLUMNS + Gap * (COLUMNS - 1)),
            contentPadding = PaddingValues(bottom = 40.dp),
            horizontalArrangement = Arrangement.spacedBy(Gap),
            verticalArrangement = Arrangement.spacedBy(Gap),
        ) {
            items(icons, key = { it.stem }) { icon ->
                GridTile(
                    label = icon.name,
                    glyph = ImageVector.vectorResource(icon.drawable),
                    modifier = Modifier.testTag(PackTags.icon(icon.stem)),
                )
            }
        }
    }
}

/**
 * Lanternfish's grid tile with a glyph: the icon tinted grey over its name, dark on light when focused. There is
 * nothing to open, so OK does nothing.
 */
@Composable
private fun GridTile(label: String, glyph: ImageVector, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    FlatSurface(
        onClick = {},
        shape = RoundedCornerShape(28.dp),
        container = stateTile(focused),
        content = stateOnTile(focused),
        interactionSource = interaction,
        modifier = modifier.size(TileWidth, 196.dp),
    ) {
        Column(
            Modifier.fillMaxSize().padding(PaddingValues(start = 12.dp, top = 34.dp, end = 12.dp, bottom = 24.dp)),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = rememberVectorPainter(glyph),
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                colorFilter = ColorFilter.tint(stateLine(focused)),
            )
            Text(
                label,
                style = PackType.Tile,
                color = stateOnTile(focused),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
