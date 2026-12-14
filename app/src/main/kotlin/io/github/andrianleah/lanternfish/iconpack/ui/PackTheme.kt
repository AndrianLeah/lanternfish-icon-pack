package io.github.andrianleah.lanternfish.iconpack.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme
import io.github.andrianleah.lanternfish.iconpack.R
import kotlin.math.min

/*
 * The look of Lanternfish Launcher's settings, copied from its design system (`ColorTokens`, `LauncherColors`,
 * `LauncherType`, `LauncherTheme`) as far as the pack's screen uses it. Keep the values in step with the launcher.
 */

/** Lanternfish's colour tokens. */
internal object PackColors {
    val Background = Color(0xFF000000)
    val SurfaceContainer = Color(0xFF121214)
    val SurfaceContainerHigh = Color(0xFF141416)
    val SurfaceShape = Color(0xFF26262A)
    val ContentPrimary = Color(0xFFEDEDF0)
    val ContentSecondary = Color(0xFF8E8E96)
    val ContentIcon = Color(0xFFB4B4BC)
    val FocusSurface = Color(0xFFEDEDF0)
    val FocusOnSurface = Color(0xFF111113)
}

private fun pick(focused: Boolean, rest: Color, focus: Color) = if (focused) focus else rest

/** A tile's or a row's fill. */
internal fun stateTile(focused: Boolean) = pick(focused, PackColors.SurfaceContainer, PackColors.FocusSurface)

/** A tile's or a row's secondary text. */
internal fun stateOnTile(focused: Boolean) = pick(focused, PackColors.ContentSecondary, PackColors.FocusOnSurface)

/** A glyph on a tile or a row. */
internal fun stateLine(focused: Boolean) = pick(focused, PackColors.ContentIcon, PackColors.FocusOnSurface)

/** A menu item's or a row's main text and icon. */
internal fun stateOnMenu(focused: Boolean) = pick(focused, PackColors.ContentPrimary, PackColors.FocusOnSurface)

/** Lanternfish's type: Bricolage Grotesque for titles, Rethink Sans for the rest. Fonts under the OFL. */
internal object PackType {
    private val RethinkSans = FontFamily(
        Font(R.font.rethink_sans_medium, FontWeight.Medium),
        Font(R.font.rethink_sans_semibold, FontWeight.SemiBold),
    )

    /** One variable font; each style gets its own family so weight and optical size are fixed. */
    private fun bricolage(weight: Int, size: Float) = FontFamily(
        Font(
            R.font.bricolage_grotesque,
            weight = FontWeight(weight),
            variationSettings = FontVariation.Settings(
                FontVariation.weight(weight),
                FontVariation.Setting("opsz", min(size, 96f)),
            ),
        ),
    )

    private fun display(weight: Int, size: Float, lineHeight: TextUnit, tracking: Float) = TextStyle(
        fontFamily = bricolage(weight, size),
        fontWeight = FontWeight(weight),
        fontSize = size.sp,
        lineHeight = lineHeight,
        letterSpacing = tracking.sp,
    )

    private fun text(weight: FontWeight, size: Float) = TextStyle(
        fontFamily = RethinkSans,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = TextUnit.Unspecified,
        letterSpacing = 0.sp,
    )

    val ScreenTitle = display(700, 64f, 67.2.sp, -2f)
    val SectionTitle = display(700, 44f, TextUnit.Unspecified, -1f)
    val Secondary = text(FontWeight.Medium, 24f)
    val Menu = text(FontWeight.Medium, 26f)
    val Toolbar = text(FontWeight.SemiBold, 23f)
    val Tile = text(FontWeight.Medium, 22f)
}

/**
 * Makes 1 dp = 1 sp = 1 design px on a 1920 px wide screen, whatever the real resolution, as Lanternfish does.
 * The width comes from the configuration, so a size change recomposes with the new density.
 */
@Composable
fun PackTheme(content: @Composable () -> Unit) {
    val widthPx = LocalConfiguration.current.screenWidthDp * LocalDensity.current.density
    val scheme = darkColorScheme(
        background = PackColors.Background,
        surface = PackColors.Background,
        onBackground = PackColors.ContentPrimary,
        onSurface = PackColors.ContentPrimary,
    )
    CompositionLocalProvider(LocalDensity provides Density(widthPx / 1920f, fontScale = 1f)) {
        MaterialTheme(colorScheme = scheme) {
            CompositionLocalProvider(LocalContentColor provides PackColors.ContentPrimary, content = content)
        }
    }
}
