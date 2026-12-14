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
        "airconsole" to "AirConsole",
        "airscreen" to "AirScreen",
        "amazon_music" to "Amazon Music",
        "analiti" to "Analiti",
        "anydesk" to "AnyDesk",
        "apple_tv" to "Apple TV",
        "artemis" to "Artemis",
        "button_mapper" to "Button Mapper",
        "crunchyroll" to "Crunchyroll",
        "dazn" to "DAZN",
        "deezer" to "Deezer",
        "discovery_plus" to "discovery+",
        "disney_plus" to "Disney+",
        "downloader" to "Downloader",
        "emby" to "Emby",
        "expressvpn" to "ExpressVPN",
        "geforce_now" to "GeForce NOW",
        "hbo_max" to "HBO Max",
        "hulu" to "Hulu",
        "iheartradio" to "iHeart",
        "jellyfin" to "Jellyfin",
        "just_player" to "Just Player",
        "kodi" to "Kodi",
        "la7" to "La7",
        "lanternfish" to "Lanternfish",
        "mediaset_infinity" to "Mediaset Infinity",
        "moonlight" to "Moonlight",
        "mubi" to "MUBI",
        "netflix" to "Netflix",
        "nordvpn" to "NordVPN",
        "now" to "NOW",
        "pandora" to "Pandora",
        "paramount_plus" to "Paramount+",
        "parsec" to "Parsec",
        "peacock" to "Peacock",
        "play_store" to "Play Store",
        "plex" to "Plex",
        "pluto_tv" to "Pluto TV",
        "prime_video" to "Prime Video",
        "protonvpn" to "Proton VPN",
        "raiplay" to "RaiPlay",
        "raiplay_sound" to "RaiPlay Sound",
        "rakuten_tv" to "Rakuten TV",
        "red_bull_tv" to "Red Bull TV",
        "retroarch" to "RetroArch",
        "send_files_to_tv" to "Send Files to TV",
        "smarttube" to "SmartTube",
        "spotify" to "Spotify",
        "steam_link" to "Steam Link",
        "stremio" to "Stremio",
        "surfshark" to "Surfshark",
        "tailscale" to "Tailscale",
        "teamviewer_qs" to "TeamViewer QuickSupport",
        "ted" to "TED",
        "tidal" to "TIDAL",
        "timvision" to "TIMVISION",
        "tivimate" to "TiviMate",
        "tubi" to "Tubi",
        "tunein" to "TuneIn Radio",
        "tv_bro" to "TV Bro",
        "twitch" to "Twitch",
        "vlc" to "VLC",
        "xplore" to "X-plore",
        "xtra" to "Xtra",
        "xtra_tv" to "Xtra TV",
        "youtube" to "YouTube",
        "youtube_kids" to "YouTube Kids",
        "youtube_music" to "YouTube Music",
        "youtube_tv" to "YouTube TV",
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
        // The grid is lazy: it holds the tiles that show, at least three full rows, first in the pack's order.
        val shown = rule.onAllNodes(isTile).fetchSemanticsNodes().size
        assertEquals("$shown tiles", true, shown >= 15 && shown <= icons.size)
        val screenHeight = rule.onRoot().fetchSemanticsNode().boundsInRoot.height
        icons.take(shown).forEachIndexed { index, (stem, name) ->
            val tile = rule.onNodeWithTag(PackTags.icon(stem)).assertTextEquals(name)
            // The mockup's grid: five tiles of 204 × 196 to a row, 14 apart, from the panel's 660,332.
            val bounds = tile.fetchSemanticsNode().boundsInRoot
            assertEquals("$name left", 660f + index % 5 * 218f, bounds.left, 0.5f)
            assertEquals("$name top", 332f + index / 5 * 210f, bounds.top, 0.5f)
            assertEquals("$name width", 204f, bounds.width, 0.5f)
            // The grid scrolls: a tile past the screen's foot is clipped to what shows of it.
            assertEquals("$name height", minOf(196f, screenHeight - bounds.top).coerceAtLeast(0f), bounds.height, 0.5f)
        }
    }

    @Test
    fun rightEntersTheGridAtTheFirstIcon() {
        showPack()
        press(Key.DirectionRight)
        rule.onNodeWithTag(PackTags.icon("airconsole")).assertIsFocused()
        press(Key.DirectionDown)
        rule.onNodeWithTag(PackTags.icon("apple_tv")).assertIsFocused()
        press(Key.DirectionRight)
        rule.onNodeWithTag(PackTags.icon("artemis")).assertIsFocused()
        press(Key.DirectionLeft)
        press(Key.DirectionLeft)
        rule.onNodeWithTag(PackTags.section(PackSection.ICONS)).assertIsFocused()
    }
}
