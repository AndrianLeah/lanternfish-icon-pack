package io.github.andrianleah.lanternfish.iconpack.ui

import android.content.Intent
import android.content.pm.ApplicationInfo
import androidx.activity.ComponentActivity
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.iconpack.PackApp
import io.github.andrianleah.lanternfish.iconpack.data.InstalledApps
import io.github.andrianleah.lanternfish.iconpack.installApp
import io.github.andrianleah.lanternfish.iconpack.installedVersion
import io.github.andrianleah.lanternfish.iconpack.uninstallApp
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** To draw in the real pack, over the apps installed in Robolectric's package manager. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class SectionToDrawTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val leanback = Intent.CATEGORY_LEANBACK_LAUNCHER

    private fun install(pkg: String, label: String, flags: Int = 0) =
        rule.activity.packageManager.installApp(pkg, label, flags, "$pkg.MainActivity" to leanback)

    /** The pack, open on To draw once its list has loaded. */
    private fun showToDraw(loaded: () -> Boolean) {
        val version = rule.activity.installedVersion()
        rule.setContent { PackTheme { PackApp(version) } }
        rule.waitForIdle()
        press(Key.DirectionDown)
        // The apps are read off the main thread.
        rule.waitUntil(5_000) { loaded() }
    }

    private fun shown(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun press(key: Key) {
        rule.onRoot().performKeyInput { pressKey(key) }
        rule.waitForIdle()
    }

    /** Robolectric's package manager holds the pack alone: its own entry is not something to draw. */
    @Test
    fun toDrawEmptyState() {
        showToDraw { rule.onAllNodesWithText("All your apps have an icon.").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag(PackTags.TITLE).assertTextEquals("To draw")
        rule.onNodeWithText("All your apps have an icon.").assertIsDisplayed()
        // Nothing to choose, so focus stays in the sidebar.
        press(Key.DirectionRight)
        rule.onNodeWithTag(PackTags.section(PackSection.TO_DRAW)).assertIsFocused()
    }

    @Test
    fun toDrawRowsShowLabelAndPackage() {
        install("com.plexapp.android", "Plex")
        install("org.xbmc.kodi", "Kodi")
        // The pack maps Twitch at package level, and the Shield's own apps were never updated.
        install("tv.twitch.android.app", "Twitch")
        install("com.nvidia.example", "Built in", ApplicationInfo.FLAG_SYSTEM)
        showToDraw { shown(PackTags.app("org.xbmc.kodi")) }

        listOf("org.xbmc.kodi" to "Kodi", "com.plexapp.android" to "Plex").forEachIndexed { index, (pkg, label) ->
            val row = rule.onNode(hasText(label) and hasText(pkg)).assertIsDisplayed().assertIsOff()
            // The mockup's rows: 1080 × 89, 8 apart, from the panel's 660,332, sorted by label.
            val bounds = row.fetchSemanticsNode().boundsInRoot
            assertEquals("$label left", 660f, bounds.left, 0.5f)
            assertEquals("$label top", 332f + index * 97f, bounds.top, 0.5f)
            assertEquals("$label width", 1080f, bounds.width, 0.5f)
            assertEquals("$label height", 89f, bounds.height, 0.5f)
        }
        rule.onNodeWithTag(PackTags.app("tv.twitch.android.app")).assertDoesNotExist()
        rule.onNodeWithTag(PackTags.app("com.nvidia.example")).assertDoesNotExist()
        rule.onNodeWithTag(PackTags.app(rule.activity.packageName)).assertDoesNotExist()
    }

    @Test
    fun okTogglesTheCheckMark() {
        install("org.xbmc.kodi", "Kodi")
        install("com.plexapp.android", "Plex")
        showToDraw { shown(PackTags.app("org.xbmc.kodi")) }
        val kodi = rule.onNodeWithTag(PackTags.app("org.xbmc.kodi"))
        val plex = rule.onNodeWithTag(PackTags.app("com.plexapp.android"))

        press(Key.DirectionRight)
        kodi.assertIsFocused()
        press(Key.DirectionCenter)
        kodi.assertIsOn()
        plex.assertIsOff()
        press(Key.DirectionDown)
        plex.assertIsFocused()
        press(Key.DirectionCenter)
        plex.assertIsOn()
        press(Key.DirectionUp)
        press(Key.DirectionCenter)
        kodi.assertIsOff()
        plex.assertIsOn()
    }

    /** More apps than the screen holds: Down scrolls the list to the last one, which comes fully into view. */
    @Test
    fun downScrollsTheListToItsLastApp() {
        val labels = (1..12).map { "App %02d".format(it) }
        labels.forEach { install("com.example.app${it.takeLast(2)}", it) }
        showToDraw { shown(PackTags.app("com.example.app01")) }
        rule.onNodeWithTag(PackTags.app("com.example.app12")).assertDoesNotExist()

        press(Key.DirectionRight)
        repeat(labels.size - 1) { press(Key.DirectionDown) }
        val last = rule.onNodeWithTag(PackTags.app("com.example.app12")).assertIsFocused().assertIsDisplayed()
        // Above Request, which keeps its place under the list.
        val request = rule.onNodeWithTag(PackTags.REQUEST).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(last.fetchSemanticsNode().boundsInRoot.bottom <= request.top)
        assertTrue(request.bottom <= 1080f)
        // The end of the list: Down goes on to Request.
        press(Key.DirectionDown)
        rule.onNodeWithTag(PackTags.REQUEST).assertIsFocused()
    }

    /** An app installed while the pack was in the background is listed when the pack comes back. */
    @Test
    fun listIsReadAgainWhenThePackComesBack() {
        install("org.xbmc.kodi", "Kodi")
        showToDraw { shown(PackTags.app("org.xbmc.kodi")) }
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        install("com.plexapp.android", "Plex")
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitUntil(5_000) { shown(PackTags.app("com.plexapp.android")) }
        rule.onNode(hasText("Plex") and hasText("com.plexapp.android")).assertIsDisplayed()
    }

    /** Uninstalls [pkg] while the pack is in the background, then brings the pack back, which reads the list again. */
    private fun uninstallMeanwhile(pkg: String) {
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.activity.packageManager.uninstallApp(pkg)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitUntil(5_000) { !shown(PackTags.app(pkg)) }
        rule.waitForIdle()
    }

    /** The focused row's app leaves: the row that takes its place gets focus, or the one before when it was last. */
    @Test
    fun focusMovesToTheNeighbourWhenItsAppLeaves() {
        val apps = (1..5).map { "com.example.app$it" }
        apps.forEachIndexed { index, pkg -> install(pkg, "App ${index + 1}") }
        showToDraw { shown(PackTags.app(apps[0])) }
        press(Key.DirectionRight)
        repeat(2) { press(Key.DirectionDown) }
        rule.onNodeWithTag(PackTags.app(apps[2])).assertIsFocused()

        // A row above leaves: focus stays where it is.
        uninstallMeanwhile(apps[0])
        rule.onNodeWithTag(PackTags.app(apps[2])).assertIsFocused()
        // Then its own app leaves: the next row takes its place.
        uninstallMeanwhile(apps[2])
        rule.onNodeWithTag(PackTags.app(apps[3])).assertIsFocused()
        // The last row leaves: the one before it.
        press(Key.DirectionDown)
        uninstallMeanwhile(apps[4])
        rule.onNodeWithTag(PackTags.app(apps[3])).assertIsFocused()
    }

    /** The last app leaves while its row has focus: nothing is left in the panel, so focus goes to the sidebar. */
    @Test
    fun focusMovesToTheSidebarWhenTheListEmpties() {
        install("org.xbmc.kodi", "Kodi")
        showToDraw { shown(PackTags.app("org.xbmc.kodi")) }
        press(Key.DirectionRight)
        rule.onNodeWithTag(PackTags.app("org.xbmc.kodi")).assertIsFocused()

        uninstallMeanwhile("org.xbmc.kodi")
        rule.onNodeWithText("All your apps have an icon.").assertIsDisplayed()
        rule.onNodeWithTag(PackTags.section(PackSection.TO_DRAW)).assertIsFocused()
    }

    /** Leaving the list and coming back, with → or OK, lands on the row last focused, scrolled away from the top. */
    @Test
    fun reenteringTheListReturnsToTheLastRow() {
        (1..12).forEach { install("com.example.app%02d".format(it), "App %02d".format(it)) }
        showToDraw { shown(PackTags.app("com.example.app01")) }
        press(Key.DirectionRight)
        repeat(11) { press(Key.DirectionDown) }
        val last = rule.onNodeWithTag(PackTags.app("com.example.app12")).assertIsFocused()

        press(Key.DirectionLeft)
        rule.onNodeWithTag(PackTags.section(PackSection.TO_DRAW)).assertIsFocused()
        press(Key.DirectionRight)
        last.assertIsFocused()

        press(Key.Back)
        rule.onNodeWithTag(PackTags.section(PackSection.TO_DRAW)).assertIsFocused()
        press(Key.DirectionCenter)
        last.assertIsFocused()
    }

    /** A package manager that fails while the pack comes back costs nothing: the list stays as it was. */
    @Test
    fun listIsKeptWhenTheSystemFails() {
        install("org.xbmc.kodi", "Kodi")
        val reads = AtomicInteger()
        val version = rule.activity.installedVersion()
        rule.setContent {
            PackTheme {
                PackApp(version) { pm ->
                    if (reads.incrementAndGet() > 1) throw IllegalStateException("Package manager has died")
                    InstalledApps.query(pm)
                }
            }
        }
        rule.waitForIdle()
        press(Key.DirectionDown)
        rule.waitUntil(5_000) { shown(PackTags.app("org.xbmc.kodi")) }

        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitUntil(5_000) { reads.get() == 2 }
        rule.waitForIdle()
        rule.onNode(hasText("Kodi") and hasText("org.xbmc.kodi")).assertIsDisplayed()
    }

    /** Italian is the translation: the empty state on a TV set to Italian. */
    @Test
    @Config(qualifiers = "it-w960dp-h540dp-xhdpi")
    fun toDrawItalianTranslationIsUsed() {
        showToDraw { rule.onAllNodesWithText("Tutte le tue app hanno un’icona.").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag(PackTags.TITLE).assertTextEquals("Da disegnare")
        rule.onNodeWithText("Tutte le tue app hanno un’icona.").assertIsDisplayed()
    }
}
