package io.github.andrianleah.lanternfish.iconpack.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.iconpack.PackApp
import io.github.andrianleah.lanternfish.iconpack.installedVersion
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Icons, as the pack opens: at 960 dp xhdpi 1 px of the root is 1 design px. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class SectionIconsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    /** The pack's icons, by stem, with their names, in the grid's order. */
    private val icons = listOf(
        "analiti" to "Analiti",
        "artemis" to "Artemis",
        "button_mapper" to "Button Mapper",
        "downloader" to "Downloader",
        "geforce_now" to "GeForce NOW",
        "just_player" to "Just Player",
        "lanternfish" to "Lanternfish",
        "play_store" to "Play Store",
        "prime_video" to "Prime Video",
        "smarttube" to "SmartTube",
        "spotify" to "Spotify",
        "stremio" to "Stremio",
        "twitch" to "Twitch",
        "vlc" to "VLC",
        "xtra" to "Xtra",
        "youtube" to "YouTube",
    )

    private val isTile = SemanticsMatcher("is an icon tile") { node ->
        node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(PackTags.icon("")) == true
    }

    private fun showPack() {
        val version = rule.activity.installedVersion()
        rule.setContent { PackTheme { PackApp(version) } }
        rule.waitForIdle()
    }

    private fun press(key: Key) {
        rule.onRoot().performKeyInput { pressKey(key) }
        rule.waitForIdle()
    }

    @Test
    fun iconsGridShowsEveryIconWithItsName() {
        showPack()
        assertEquals(16, rule.onAllNodes(isTile).fetchSemanticsNodes().size)
        val screenHeight = rule.onRoot().fetchSemanticsNode().boundsInRoot.height
        icons.forEachIndexed { index, (stem, name) ->
            val tile = rule.onNodeWithTag(PackTags.icon(stem)).assertTextEquals(name)
            // The mockup's grid: five tiles of 204 × 196 to a row, 14 apart, from the panel's 660,332.
            val bounds = tile.fetchSemanticsNode().boundsInRoot
            assertEquals("$name left", 660f + index % 5 * 218f, bounds.left, 0.5f)
            assertEquals("$name top", 332f + index / 5 * 210f, bounds.top, 0.5f)
            assertEquals("$name width", 204f, bounds.width, 0.5f)
            // The grid scrolls: a tile past the screen's foot is clipped to what shows of it.
            assertEquals("$name height", minOf(196f, screenHeight - bounds.top), bounds.height, 0.5f)
        }
    }

    @Test
    fun rightEntersTheGridAtTheFirstIcon() {
        showPack()
        press(Key.DirectionRight)
        rule.onNodeWithTag(PackTags.icon("analiti")).assertIsFocused()
        press(Key.DirectionDown)
        rule.onNodeWithTag(PackTags.icon("just_player")).assertIsFocused()
        press(Key.DirectionRight)
        rule.onNodeWithTag(PackTags.icon("lanternfish")).assertIsFocused()
        press(Key.DirectionLeft)
        press(Key.DirectionLeft)
        rule.onNodeWithTag(PackTags.section(PackSection.ICONS)).assertIsFocused()
    }
}
