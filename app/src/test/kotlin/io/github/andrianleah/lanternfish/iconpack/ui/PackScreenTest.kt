package io.github.andrianleah.lanternfish.iconpack.ui

import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.iconpack.PackApp
import io.github.andrianleah.lanternfish.iconpack.installedVersion
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** At 960 dp xhdpi the screen is 1920 px wide, so 1 px of the root is 1 design px. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class PackScreenTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var section by mutableStateOf(PackSection.ICONS)

    /** Back presses that went past the screen, to the activity. */
    private var backsToActivity = 0

    /** The pack as MainActivity shows it, with the version read from the installed package. */
    private fun showPack() {
        val version = rule.activity.installedVersion()
        rule.setContent { PackTheme { PackApp(version) } }
        rule.waitForIdle()
    }

    /** The screen with a stand-in panel that can take focus: two boxes on a row, a third under them. */
    private fun showWithFocusablePanel() {
        // Added before the screen's own Back handler, so it only sees what the screen lets through.
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.addCallback { backsToActivity++ } }
        rule.setContent {
            PackTheme {
                PackScreen(section, onSection = { section = it }) {
                    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                            PanelBox("first")
                            PanelBox("beside")
                        }
                        PanelBox("below")
                    }
                }
            }
        }
        rule.waitForIdle()
    }

    @Composable
    private fun PanelBox(tag: String) {
        Box(Modifier.size(200.dp).testTag(tag).focusable())
    }

    private fun press(key: Key) {
        rule.onRoot().performKeyInput { pressKey(key) }
        rule.waitForIdle()
    }

    private fun focused(section: PackSection) = rule.onNodeWithTag(PackTags.section(section)).assertIsFocused()

    private fun title(text: String) = rule.onNodeWithTag(PackTags.TITLE).assertTextEquals(text)

    /** An info row: its label and value read as one. */
    private fun row(label: String, value: String) = rule.onNode(hasText(label) and hasText(value)).assertIsDisplayed()

    private fun assertTopLeft(tag: String, x: Float, y: Float) {
        val bounds = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        assertEquals("$tag left", x, bounds.left, 0.5f)
        assertEquals("$tag top", y, bounds.top, 0.5f)
    }

    @Test
    fun sidebarListsFourSectionsInOrder() {
        showPack()
        // Left of the panel, the four sections are all there is to press.
        val sidebar = rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().filter { it.boundsInRoot.left < 660f }
        assertEquals(4, sidebar.size)
        val labels = listOf("Icons", "To draw", "Updates", "About")
        PackSection.entries.zip(labels).forEachIndexed { index, (entry, label) ->
            rule.onNodeWithTag(PackTags.section(entry)).assertTextEquals(label)
            // The launcher's settings geometry: items 70 high, 6 apart, from 104,220.
            assertTopLeft(PackTags.section(entry), 104f, 220f + index * 76f)
        }
        rule.onNodeWithTag(PackTags.SCREEN_TITLE).assertTextEquals("Lanternfish Icon Pack")
        assertTopLeft(PackTags.SCREEN_TITLE, 120f, 92f)
        assertTopLeft(PackTags.TITLE, 660f, 212f)
    }

    @Test
    fun infoShowsLicenceAndRepo() {
        showPack()
        repeat(3) { press(Key.DirectionDown) }
        title("About")
        rule.onNodeWithText("The pack, its licence and its source.").assertIsDisplayed()
        row("Lanternfish Icon Pack", "Version 1.0.0")
        row("Licence", "GPL-3.0")
        rule.onNodeWithText("Trademarks belong to their owners.").assertIsDisplayed()
        row("Source code and requests", "github.com/AndrianLeah/lanternfish-icon-pack")
    }

    @Test
    fun updatesShowInstalledVersion() {
        showPack()
        repeat(2) { press(Key.DirectionDown) }
        title("Updates")
        rule.onNodeWithText("New versions come from the releases on GitHub.").assertIsDisplayed()
        rule.onNodeWithText("Installed version 1.0.0").assertIsDisplayed()
    }

    @Test
    fun downMovesThroughTheSidebar() {
        showPack()
        focused(PackSection.ICONS)
        title("Icons")
        rule.onNodeWithText("The pack’s icons. Apps without one are in “To draw”.").assertIsDisplayed()
        press(Key.DirectionDown)
        focused(PackSection.TO_DRAW)
        title("To draw")
        rule.onNodeWithText("Choose the apps and scan the code with your phone: the request opens on GitHub.").assertIsDisplayed()
        press(Key.DirectionDown)
        focused(PackSection.UPDATES)
        title("Updates")
        press(Key.DirectionDown)
        focused(PackSection.INFO)
        title("About")
        // The last section is the end: focus neither wraps nor leaves the sidebar.
        press(Key.DirectionDown)
        focused(PackSection.INFO)
        press(Key.DirectionUp)
        focused(PackSection.UPDATES)
        title("Updates")
    }

    /** About and Updates have nothing to focus yet: OK and → leave focus where it is. */
    @Test
    fun panelWithNothingToFocusKeepsFocusInTheSidebar() {
        showPack()
        repeat(3) { press(Key.DirectionDown) }
        press(Key.DirectionCenter)
        focused(PackSection.INFO)
        press(Key.DirectionRight)
        focused(PackSection.INFO)
        title("About")
    }

    @Test
    fun rightEntersThePanelAndLeftReturnsToTheOpenSection() {
        showWithFocusablePanel()
        repeat(3) { press(Key.DirectionDown) }
        focused(PackSection.INFO)
        // "below" is level with About, but → always enters at the panel's first item.
        press(Key.DirectionRight)
        rule.onNodeWithTag("first").assertIsFocused()
        // About is the open section, though Icons is level with "first".
        press(Key.DirectionLeft)
        focused(PackSection.INFO)
        assertEquals(PackSection.INFO, section)
    }

    @Test
    fun backGoesFromThePanelToTheSidebarThenLeaves() {
        showWithFocusablePanel()
        press(Key.DirectionDown)
        press(Key.DirectionRight)
        rule.onNodeWithTag("first").assertIsFocused()
        press(Key.Back)
        focused(PackSection.TO_DRAW)
        assertEquals(0, backsToActivity)
        press(Key.Back)
        assertEquals(1, backsToActivity)
    }

    /** Italian is the translation: the same screen on a TV set to Italian. */
    @Test
    @Config(qualifiers = "it-w960dp-h540dp-xhdpi")
    fun italianTranslationIsUsed() {
        showPack()
        val labels = listOf("Icone", "Da disegnare", "Aggiornamenti", "Informazioni")
        PackSection.entries.zip(labels).forEach { (entry, label) ->
            rule.onNodeWithTag(PackTags.section(entry)).assertTextEquals(label)
        }
        repeat(3) { press(Key.DirectionDown) }
        title("Informazioni")
        row("Licenza", "GPL-3.0")
    }

    @Test
    fun availableUpdatePutsADotOnUpdates() {
        rule.setContent { PackTheme { PackScreen(PackSection.ICONS, onSection = {}, badges = setOf(PackSection.UPDATES)) {} } }
        rule.waitForIdle()
        rule.onNodeWithTag(PackTags.badge(PackSection.UPDATES), useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithTag(PackTags.badge(PackSection.ICONS), useUnmergedTree = true).assertDoesNotExist()
    }
}
