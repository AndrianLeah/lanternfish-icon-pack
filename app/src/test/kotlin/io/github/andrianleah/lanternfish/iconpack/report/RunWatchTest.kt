package io.github.andrianleah.lanternfish.iconpack.report

import android.app.Activity
import android.app.Application
import androidx.test.core.app.ApplicationProvider
import io.github.andrianleah.lanternfish.iconpack.ThemeActivity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** The notes follow the pack as it comes, shows its sections and goes. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class RunWatchTest {
    @get:Rule val folder = TemporaryFolder()
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val there = Thread.getDefaultUncaughtExceptionHandler()
    private val background = TestScope()
    private var free = 300

    private fun notes() = RunNotes(folder.root, now = { 0 }, elapsed = { 0 }).also { it.begin(1, "1.2.0") }

    /** What a start after this moment would read. */
    private fun written(): LastRun? {
        background.runCurrent()
        return notes().before
    }

    private lateinit var run: RunWatch

    @Before
    fun itFollows() {
        run = RunWatch(notes(), freeMb = { free }, background.backgroundScope).also { it.follow(app) }
    }

    @After fun asItWas() = Thread.setDefaultUncaughtExceptionHandler(there)

    @Test
    fun itIsThereAsSoonAsTheScreenIsBeforeAnySection() {
        assertNull(written())
        val activity = Robolectric.buildActivity(Activity::class.java).create().start()
        assertTrue(written()!!.onScreen)
        activity.stop().destroy()
    }

    @Test
    fun aSectionIsWrittenDownWithTheMemoryThereIs() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup()
        run.section("To draw")
        assertEquals("To draw" to 300, written()!!.run { section to freeMb })
        free = 200
        run.section("About")
        assertEquals("About" to 200, written()!!.run { section to freeMb })
        activity.pause().stop().destroy()
    }

    @Test
    fun theMemoryIsAskedForAgainEveryHalfMinute() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup()
        written()
        free = 200
        background.advanceTimeBy(29_000)
        assertEquals(300, written()!!.freeMb)
        background.advanceTimeBy(1_001)
        assertEquals(200, written()!!.freeMb)
        activity.pause().stop().destroy()
    }

    @Test
    fun onceOffTheScreenItSaysSoAndAsksNoMore() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup()
        run.section("To draw")
        activity.pause().stop()
        assertFalse(written()!!.onScreen)
        free = 10
        background.advanceTimeBy(120_000)
        assertEquals(300, written()!!.freeMb)
        activity.restart().start().resume()
        assertTrue(written()!!.onScreen)
        activity.pause().stop().destroy()
    }

    @Test
    fun fromOneActivityToAnotherItStaysOnTheScreen() {
        val pages = Robolectric.buildActivity(Activity::class.java).setup()
        pages.pause()
        val player = Robolectric.buildActivity(Activity::class.java).setup()
        pages.stop()
        assertTrue(written()!!.onScreen)
        player.pause().stop().destroy()
        assertFalse(written()!!.onScreen)
    }

    /** Another launcher may ask for the pack between the crash and the next start of its screen. */
    @Test
    fun whatAnswersLaunchersAndShowsNothingLeavesTheLastRunAsItIs() {
        RunNotes(folder.root, now = { 0 }, elapsed = { 0 }).apply {
            begin(7, "1.2.0")
            section("To draw")
            save()
        }
        run = RunWatch(notes(), freeMb = { free }, background.backgroundScope).also { it.follow(app) }
        Robolectric.buildActivity(ThemeActivity::class.java).create().destroy()
        assertEquals(7, written()?.pid)
    }

    @Test
    fun anAppThatIsWatchedWritesDownItsErrorsWithThisVersionAndProcess() {
        Thread.setDefaultUncaughtExceptionHandler { _, _ -> }
        watchRun(app, "1.2.0")
        Thread { throw IllegalStateException("a title") }.apply { start() }.join()
        val kept = RunNotes(File(app.noBackupFilesDir, "report"), now = { 0 }, elapsed = { 0 }).also { it.begin(1, "1.2.0") }.before!!
        assertEquals("java.lang.IllegalStateException", kept.trace?.lines?.first())
        assertEquals(android.os.Process.myPid() to "1.2.0", kept.run { pid to version })
    }
}
