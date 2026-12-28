package io.github.andrianleah.lanternfish.iconpack

import android.content.Context
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.iconpack.FakeReports.Companion.CRASHED
import io.github.andrianleah.lanternfish.iconpack.ui.PackTags
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The pack as Android starts it, with what the last run left on this TV. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = IconPackApp::class, qualifiers = "w960dp-h540dp-xhdpi")
class MainActivityTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private val folder = File(ApplicationProvider.getApplicationContext<Context>().noBackupFilesDir, "report")
    private lateinit var screen: ActivityScenario<MainActivity>

    private fun start() {
        screen = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun close() = screen.close()

    private fun waitFor(tag: String) = rule.waitUntil(5_000) { rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }

    private fun press(key: Key) {
        rule.onRoot().performKeyInput { pressKey(key) }
        rule.waitForIdle()
    }

    /** What the run has written down, once [line] is there: the version, the section, the seconds… */
    private fun waitForNote(line: String) = rule.waitUntil(5_000) { File(folder, "run").run { exists() && line in readLines() } }

    @Test
    fun aCrashThatWaitsComesFirstAlsoWhenAndroidMakesTheScreenAgain() {
        folder.mkdirs()
        File(folder, "new").writeText("1\n1.0.0 java.lang.Error\n${CRASHED.crashedAt!!.toEpochMilli()}\n${CRASHED.link}")
        start()
        waitFor(PackTags.QR)
        rule.onNodeWithTag(PackTags.SCREEN_TITLE).assertDoesNotExist()

        screen.recreate()
        waitFor(PackTags.QR)
        rule.onNodeWithTag(PackTags.SCREEN_TITLE).assertDoesNotExist()

        press(Key.DirectionCenter)
        rule.onNodeWithTag(PackTags.SCREEN_TITLE).assertExists()
        rule.waitUntil(5_000) { !File(folder, "new").exists() && !File(folder, "trying").exists() }
        screen.recreate()
        rule.onNodeWithTag(PackTags.SCREEN_TITLE).assertExists()
    }

    /** Whatever language the TV speaks: whoever gets a report reads English. */
    @Test
    @Config(qualifiers = "it-w960dp-h540dp-xhdpi")
    fun eachSectionIsWrittenDownByItsKind() {
        start()
        rule.onNodeWithTag(PackTags.SCREEN_TITLE).assertExists()
        for (section in listOf("Icons", "To draw", "Updates", "About")) {
            waitForNote(section)
            press(Key.DirectionDown)
        }
        rule.onNodeWithText("Segnala un problema").assertExists()
        assertEquals("1.0.0", File(folder, "run").readLines()[2])
        assertFalse(File(folder, "new").exists())
    }
}
