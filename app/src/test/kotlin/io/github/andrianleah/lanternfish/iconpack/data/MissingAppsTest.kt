package io.github.andrianleah.lanternfish.iconpack.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

/** The apps To draw lists, out of what the TV can launch: a pure function, on the plain JVM. */
class MissingAppsTest {
    private val ownPackage = "io.github.andrianleah.lanternfish.iconpack"

    private fun app(pkg: String, label: String = pkg, system: Boolean = false, updated: Boolean = false) =
        LaunchableApp(pkg, label, "$pkg.MainActivity", isSystem = system, isUpdatedSystem = updated)

    private fun missing(vararg installed: LaunchableApp, covered: Set<String> = emptySet()) =
        missingApps(installed.toList(), covered, ownPackage).map { it.packageName }

    @Test
    fun neverUpdatedSystemAppsAreLeftOut() {
        val listed = missing(app("org.xbmc.kodi"), app("com.nvidia.tvsettings", system = true))
        assertEquals(listOf("org.xbmc.kodi"), listed)
    }

    @Test
    fun updatedSystemAppsStay() {
        val listed = missing(app("com.google.android.tvrecommendations", system = true, updated = true))
        assertEquals(listOf("com.google.android.tvrecommendations"), listed)
    }

    @Test
    fun ownPackageIsLeftOut() {
        val listed = missing(app(ownPackage, "Lanternfish Icon Pack"), app("org.xbmc.kodi"))
        assertEquals(listOf("org.xbmc.kodi"), listed)
    }

    @Test
    fun coveredPackagesAreLeftOut() {
        val listed = missing(app("tv.twitch.android.app"), app("org.xbmc.kodi"), covered = setOf("tv.twitch.android.app"))
        assertEquals(listOf("org.xbmc.kodi"), listed)
    }

    /** As Lanternfish sorts its apps: case and accents don't count, so "àrte" comes before "Disney+". */
    @Test
    fun sortedByLabelAsInLanternfish() {
        val listed = missingApps(
            listOf(app("p", "Plex"), app("z", "Zattoo"), app("a", "àrte"), app("k", "kodi"), app("d", "Disney+")),
            emptySet(),
            ownPackage,
        )
        assertEquals(listOf("àrte", "Disney+", "kodi", "Plex", "Zattoo"), listed.map { it.label })
    }

    /** The launcher is in the pack, so it is not left to draw: checked against the pack's real appfilter. */
    @Test
    fun lanternfishLauncherIsNotLeftToDraw() {
        val items = Regex("component=\"([^\"]*)\"").findAll(File("src/main/res/xml/appfilter.xml").readText())
            .map { it.groupValues[1] }
        val covered = coveredPackages(items)
        assertEquals(true, "io.github.andrianleah.lanternfish" in covered)
        val listed = missingApps(listOf(app("io.github.andrianleah.lanternfish", "Lanternfish Launcher"), app("com.viki.android")), covered, ownPackage)
        assertEquals(listOf("com.viki.android"), listed.map { it.packageName })
    }
}
