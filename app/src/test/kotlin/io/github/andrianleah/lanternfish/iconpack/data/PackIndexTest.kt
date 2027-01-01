package io.github.andrianleah.lanternfish.iconpack.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** What the pack holds, read from its own appfilter and names. */
@RunWith(AndroidJUnit4::class)
class PackIndexTest {
    @Test
    fun packageLevelEntryCountsAsCovered() {
        val covered = coveredPackages(sequenceOf("ComponentInfo{tv.twitch.android.app/}"))
        assertEquals(setOf("tv.twitch.android.app"), covered)
    }

    @Test
    fun componentEntriesCoverTheirPackage() {
        val covered = coveredPackages(
            sequenceOf(
                "ComponentInfo{org.videolan.vlc/org.videolan.vlc.StartActivity}",
                "ComponentInfo{com.analiti.fastest.android/com.analiti.fastest.android.NonTVAnalitiActivity}",
                " ComponentInfo{com.analiti.fastest.android/.TVActivity} ",
            ),
        )
        assertEquals(setOf("org.videolan.vlc", "com.analiti.fastest.android"), covered)
    }

    @Test
    fun malformedEntriesCoverNothing() {
        val covered = coveredPackages(
            sequenceOf("", ":BROWSER", "org.xbmc.kodi/org.xbmc.kodi.Splash", "ComponentInfo{org.xbmc.kodi}", "ComponentInfo{/x.Main}"),
        )
        assertEquals(emptySet<String>(), covered)
    }

    @Test
    fun readsThePacksOwnIconsAndAppfilter() {
        val index = PackIndex.read(ApplicationProvider.getApplicationContext<Context>())

        // In the order of their names; an icon once, whatever its packages (SmartTube's two, Xtra TV's two, ...).
        val names = listOf(
            "AirConsole",
            "AirScreen",
            "Amazon Music",
            "Analiti",
            "AnyDesk",
            "Apple TV",
            "ARD Mediathek",
            "ARTE",
            "Artemis",
            "BBC iPlayer",
            "Boosteroid",
            "Button Mapper",
            "Canal+",
            "Cathode",
            "CHILI",
            "Crunchyroll",
            "DAZN",
            "Deezer",
            "discovery+",
            "Disney+",
            "Dolphin",
            "Downloader",
            "Emby",
            "ExpressVPN",
            "france.tv",
            "Fubo",
            "GeForce NOW",
            "Halation",
            "HBO Max",
            "Hulu",
            "iHeart",
            "ITVX",
            "Jellyfin",
            "Joyn",
            "Just Player",
            "Kodi",
            "La7",
            "Lanternfish",
            "Lemuroid",
            "LocalSend",
            "Mediaset Infinity",
            "Moonlight",
            "MUBI",
            "MX Player",
            "Netflix",
            "NordVPN",
            "NOW",
            "Pandora",
            "Paramount+",
            "Parsec",
            "Peacock",
            "Play Store",
            "Plex",
            "Pluto TV",
            "PPSSPP",
            "Prime Video",
            "Projectivy Launcher",
            "Proton VPN",
            "RaiPlay",
            "RaiPlay Sound",
            "Rakuten TV",
            "Red Bull TV",
            "RetroArch",
            "RTVE Play",
            "Send Files to TV",
            "SkyShowtime",
            "Smarters Pro",
            "SmartTube",
            "Spotify",
            "Steam Link",
            "Stremio",
            "Surfshark",
            "Tailscale",
            "TeamViewer QuickSupport",
            "TED",
            "TIDAL",
            "TIMVISION",
            "TiviMate",
            "Tubi",
            "TuneIn Radio",
            "TV Bro",
            "Twitch",
            "Viaplay",
            "Viki",
            "VLC",
            "WireGuard",
            "X-plore",
            "Xtra",
            "Xtra TV",
            "YouTube",
            "YouTube Kids",
            "YouTube Music",
            "YouTube TV",
            "ZDF",
        )
        assertEquals(names, index.icons.map { it.name })
        assertEquals("geforce_now", index.icons.single { it.name == "GeForce NOW" }.stem)
        index.icons.forEach { assertNotEquals("${it.stem} has no drawable", 0, it.drawable) }

        // Package-level entries (Twitch, SmartTube stable) and component ones (VLC, SmartTube beta).
        for (pkg in listOf("tv.twitch.android.app", "org.smarttube.stable", "org.videolan.vlc", "org.smarttube.beta", "io.github.andrianleah.lanternfish")) {
            assertTrue("$pkg not covered", pkg in index.covered)
        }
    }
}
