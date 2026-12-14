package io.github.andrianleah.lanternfish.iconpack.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.iconpack.update.Release
import io.github.andrianleah.lanternfish.iconpack.update.UpdateState
import io.github.andrianleah.lanternfish.iconpack.update.Version
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** At 960 dp xhdpi the screen is 1920 px wide, as in `PackScreenTest`. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class SectionUpdatesTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val release = Release(Version(1, 1, 0), listOf("New icons for Kodi"), "https://x/a.apk", 1_500_000)
    private var checks = 0
    private var installs = 0
    private var allows = 0

    private fun show(state: UpdateState) {
        rule.setContent {
            PackTheme {
                SectionUpdates("1.0.0", state, onCheck = { checks++ }, onInstall = { installs++ }, onAllow = { allows++ })
            }
        }
        rule.waitForIdle()
    }

    private fun press(tag: String) {
        rule.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    @Test
    fun upToDateShowsTheVersionAndCheck() {
        show(UpdateState.UpToDate)
        rule.onNodeWithText("Installed version 1.0.0").assertIsDisplayed()
        rule.onNodeWithText("Up to date").assertIsDisplayed()
        rule.onNodeWithTag(PackTags.CHECK).assert(hasText("Check for updates"))
        press(PackTags.CHECK)
        assertEquals(1, checks)
    }

    @Test
    fun availableShowsNotesAndInstall() {
        show(UpdateState.Available(release))
        rule.onNodeWithText("1.1.0 available").assertIsDisplayed()
        rule.onNodeWithText("New icons for Kodi", substring = true).assertIsDisplayed()
        rule.onNodeWithTag(PackTags.UPDATE_ACTION).assert(hasText("Install"))
        press(PackTags.UPDATE_ACTION)
        assertEquals(1, installs)
    }

    @Test
    fun checkFailedOffersTryAgain() {
        show(UpdateState.CheckFailed)
        rule.onNodeWithText("Couldn’t reach GitHub").assertIsDisplayed()
        rule.onNodeWithTag(PackTags.CHECK).assert(hasText("Try again"))
        press(PackTags.CHECK)
        assertEquals(1, checks)
    }

    @Test
    fun downloadingShowsProgress() {
        show(UpdateState.Downloading(release, 800_000, 1_500_000))
        rule.onNodeWithTag(PackTags.PROGRESS).assertIsDisplayed()
        rule.onNodeWithText("Downloading 1.1.0", substring = true).assertIsDisplayed()
        rule.onNodeWithTag(PackTags.UPDATE_ACTION).assertDoesNotExist()
        rule.onNodeWithTag(PackTags.CHECK).assertIsNotEnabled()
    }

    @Test
    fun needsPermissionOffersAllow() {
        show(UpdateState.NeedsPermission(release))
        rule.onNodeWithText("Allow the pack to install apps").assertIsDisplayed()
        rule.onNodeWithTag(PackTags.UPDATE_ACTION).assert(hasText("Allow"))
        press(PackTags.UPDATE_ACTION)
        assertEquals(1, allows)
    }

    @Test
    fun installFailedOffersTryAgain() {
        show(UpdateState.InstallFailed(release))
        rule.onNodeWithText("The update didn’t install").assertIsDisplayed()
        rule.onNodeWithTag(PackTags.UPDATE_ACTION).assert(hasText("Try again"))
        press(PackTags.UPDATE_ACTION)
        assertEquals(1, installs)
    }

    @Test
    fun downloadFailedOffersTryAgain() {
        show(UpdateState.DownloadFailed(release))
        rule.onNodeWithText("The download didn’t finish").assertIsDisplayed()
        press(PackTags.UPDATE_ACTION)
        assertEquals(1, installs)
    }

    @Test
    fun focusMovesToCheckWhenTheFocusedButtonGoes() {
        var state by mutableStateOf<UpdateState>(UpdateState.Available(release))
        rule.setContent { PackTheme { SectionUpdates("1.0.0", state, onCheck = {}, onInstall = {}, onAllow = {}) } }
        rule.onNodeWithTag(PackTags.UPDATE_ACTION).requestFocus()
        rule.waitForIdle()
        rule.onNodeWithTag(PackTags.UPDATE_ACTION).assertIsFocused()
        state = UpdateState.Downloading(release, 0, 1_500_000)
        rule.waitForIdle()
        rule.onNodeWithTag(PackTags.CHECK).assertIsFocused()
    }

    @Test
    fun needsPermissionHintSaysToComeBack() {
        show(UpdateState.NeedsPermission(release))
        rule.onNodeWithText("Android asks once. Then come back here to install.").assertIsDisplayed()
    }
}
