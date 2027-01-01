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
        "ard_mediathek" to "ARD Mediathek",
        "arte" to "ARTE",
        "artemis" to "Artemis",
        "bbc_iplayer" to "BBC iPlayer",
        "boosteroid" to "Boosteroid",
        "button_mapper" to "Button Mapper",
        "canal_plus" to "Canal+",
        "cathode" to "Cathode",
        "chili" to "CHILI",
        "crunchyroll" to "Crunchyroll",
        "dazn" to "DAZN",
        "deezer" to "Deezer",
        "discovery_plus" to "discovery+",
        "disney_plus" to "Disney+",
        "dolphin" to "Dolphin",
        "downloader" to "Downloader",
        "emby" to "Emby",
        "expressvpn" to "ExpressVPN",
        "france_tv" to "france.tv",
        "fubo" to "Fubo",
        "geforce_now" to "GeForce NOW",
        "halation" to "Halation",
        "hbo_max" to "HBO Max",
        "hulu" to "Hulu",
        "iheartradio" to "iHeart",
        "itvx" to "ITVX",
        "jellyfin" to "Jellyfin",
        "joyn" to "Joyn",
        "just_player" to "Just Player",
        "kodi" to "Kodi",
        "la7" to "La7",
        "lanternfish" to "Lanternfish",
        "lemuroid" to "Lemuroid",
        "localsend" to "LocalSend",
        "mediaset_infinity" to "Mediaset Infinity",
        "moonlight" to "Moonlight",
        "mubi" to "MUBI",
        "mx_player" to "MX Player",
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
        "ppsspp" to "PPSSPP",
        "prime_video" to "Prime Video",
        "projectivy" to "Projectivy Launcher",
        "protonvpn" to "Proton VPN",
        "raiplay" to "RaiPlay",
        "raiplay_sound" to "RaiPlay Sound",
        "rakuten_tv" to "Rakuten TV",
        "red_bull_tv" to "Red Bull TV",
        "retroarch" to "RetroArch",
        "rtve_play" to "RTVE Play",
        "send_files_to_tv" to "Send Files to TV",
        "skyshowtime" to "SkyShowtime",
        "smarters_pro" to "Smarters Pro",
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
        "viaplay" to "Viaplay",
        "viki" to "Viki",
        "vlc" to "VLC",
        "wireguard" to "WireGuard",
        "xplore" to "X-plore",
        "xtra" to "Xtra",
        "xtra_tv" to "Xtra TV",
        "youtube" to "YouTube",
        "youtube_kids" to "YouTube Kids",
        "youtube_music" to "YouTube Music",
        "youtube_tv" to "YouTube TV",
        "zdf" to "ZDF",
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
        rule.onNodeWithTag(PackTags.icon("ard_mediathek")).assertIsFocused()
        press(Key.DirectionLeft)
        press(Key.DirectionLeft)
        rule.onNodeWithTag(PackTags.section(PackSection.ICONS)).assertIsFocused()
    }
}
