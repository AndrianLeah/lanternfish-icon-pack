package io.github.andrianleah.lanternfish.iconpack.update

import android.content.Intent
import android.content.pm.PackageInstaller
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UpdaterTest {
    private val release = Release(Version(1, 1, 0), listOf("New icons"), "https://x/a.apk", 600_000)
    private val apk = File("lanternfish-icon-pack-1.1.0.apk")

    private class FakeSource(var latest: Release?, var error: Exception? = null) : ReleaseSource {
        var calls = 0
        override suspend fun latest(): Release? {
            calls++
            return error?.let { throw it } ?: latest
        }
    }

    private class FakeDownloader(var steps: List<Download>) : ReleaseDownloader {
        var downloads = 0
        var cleans = 0
        var error: Exception? = null
        override fun download(release: Release): Flow<Download> = flow {
            steps.forEach { emit(it) }
            error?.let { throw it }
        }.also { downloads++ }
        override fun clean() { cleans++ }
    }

    private class FakeInstaller(var allowed: Boolean) : ApkInstaller {
        val installed = mutableListOf<File>()
        override val outcomes = MutableSharedFlow<Int>(extraBufferCapacity = 4)

        /** An outcome Android sends before `install` has even returned. */
        var fastOutcome: Int? = null
        override fun canInstall() = allowed
        override suspend fun install(apk: File): InstallResult {
            installed += apk
            fastOutcome?.let { outcomes.emit(it); yield() }
            return InstallResult.Started
        }
        override fun permissionSettings(): Intent? = null
    }

    private val source = FakeSource(release)
    private val downloader = FakeDownloader(listOf(Download.Progress(262_144, 600_000), Download.Done(apk)))
    private val installer = FakeInstaller(allowed = true)

    /**
     * The updater on the test's scheduler: a foreground dispatcher, so `advanceUntilIdle` runs its work, under the
     * background scope's job, so its outcome collector stops when the test ends.
     */
    private var now = 0L

    private fun TestScope.updater() = Updater(
        source, Version(1, 0, 0), downloader, installer,
        CoroutineScope(StandardTestDispatcher(testScheduler) + Job(backgroundScope.coroutineContext[Job])),
        clock = { now },
    )

    /** Every state the updater goes through, from now on. */
    private fun TestScope.record(updater: Updater): List<UpdateState> = mutableListOf<UpdateState>().also { seen ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { updater.state.toList(seen) }
    }

    @Test
    fun newerReleaseIsAvailable() = runTest {
        val updater = updater()
        val seen = record(updater)
        updater.check()
        advanceUntilIdle()
        assertEquals(listOf(UpdateState.NotChecked, UpdateState.Checking, UpdateState.Available(release)), seen)
        assertEquals(1, downloader.cleans)
    }

    @Test
    fun sameOrOlderIsUpToDate() = runTest {
        source.latest = release.copy(version = Version(1, 0, 0))
        val updater = updater()
        updater.check()
        advanceUntilIdle()
        assertEquals(UpdateState.UpToDate, updater.state.value)
        source.latest = null
        updater.check()
        advanceUntilIdle()
        assertEquals(UpdateState.UpToDate, updater.state.value)
    }

    @Test
    fun checkFailureIsAStateNotACrash() = runTest {
        source.error = IOException("GitHub answered 403")
        val updater = updater()
        updater.check()
        advanceUntilIdle()
        assertEquals(UpdateState.CheckFailed, updater.state.value)
        source.error = null
        val seen = record(updater)
        updater.check()
        advanceUntilIdle()
        assertEquals(listOf(UpdateState.CheckFailed, UpdateState.Checking, UpdateState.Available(release)), seen)
    }

    @Test
    fun installDownloadsThenHandsToAndroid() = runTest {
        val updater = updater()
        updater.check()
        advanceUntilIdle()
        val seen = record(updater)
        updater.install()
        advanceUntilIdle()
        assertEquals(
            listOf(
                UpdateState.Available(release),
                UpdateState.Downloading(release, 0, 600_000),
                UpdateState.Downloading(release, 262_144, 600_000),
                UpdateState.Installing(release),
            ),
            seen,
        )
        assertEquals(listOf(apk), installer.installed)
    }

    @Test
    fun nothingDownloadsWithoutPermission() = runTest {
        installer.allowed = false
        val updater = updater()
        updater.check()
        advanceUntilIdle()
        updater.install()
        advanceUntilIdle()
        assertEquals(UpdateState.NeedsPermission(release), updater.state.value)
        assertEquals(0, downloader.downloads)
    }

    @Test
    fun permissionAllowedOnReturnStartsTheDownload() = runTest {
        installer.allowed = false
        val updater = updater()
        updater.check()
        advanceUntilIdle()
        updater.install()
        advanceUntilIdle()
        installer.allowed = true
        updater.onResume()
        advanceUntilIdle()
        assertEquals(UpdateState.Installing(release), updater.state.value)
        assertEquals(1, downloader.downloads)
    }

    @Test
    fun permissionStillMissingOnReturnStays() = runTest {
        installer.allowed = false
        val updater = updater()
        updater.check()
        advanceUntilIdle()
        updater.install()
        advanceUntilIdle()
        updater.onResume()
        advanceUntilIdle()
        assertEquals(UpdateState.NeedsPermission(release), updater.state.value)
        assertEquals(0, downloader.downloads)
    }

    @Test
    fun failedDownloadOffersTryAgain() = runTest {
        downloader.steps = listOf(Download.Failed(1_000, 600_000))
        val updater = updater()
        updater.check()
        advanceUntilIdle()
        updater.install()
        advanceUntilIdle()
        assertEquals(UpdateState.DownloadFailed(release), updater.state.value)
        downloader.steps = listOf(Download.Progress(262_144, 600_000))
        updater.install()
        advanceUntilIdle()
        assertTrue(updater.state.value is UpdateState.Downloading)
        assertEquals(2, downloader.downloads)
    }

    @Test
    fun cancelledInstallReturnsToTheOffer() = runTest {
        val updater = updater()
        updater.check()
        advanceUntilIdle()
        updater.install()
        advanceUntilIdle()
        installer.outcomes.emit(PackageInstaller.STATUS_FAILURE_ABORTED)
        advanceUntilIdle()
        assertEquals(UpdateState.Available(release), updater.state.value)
    }

    @Test
    fun refusedInstallFails() = runTest {
        val updater = updater()
        updater.check()
        advanceUntilIdle()
        updater.install()
        advanceUntilIdle()
        installer.outcomes.emit(PackageInstaller.STATUS_FAILURE)
        advanceUntilIdle()
        assertEquals(UpdateState.InstallFailed(release), updater.state.value)
    }

    @Test
    fun resumeChecksWhenNeverChecked() = runTest {
        val updater = updater()
        updater.onResume()
        advanceUntilIdle()
        assertEquals(UpdateState.Available(release), updater.state.value)
        assertEquals(1, source.calls)
    }

    @Test
    fun resumeRechecksOnlyAfterHalfAnHour() = runTest {
        source.latest = null
        val updater = updater()
        updater.onResume()
        advanceUntilIdle()
        now = 29 * 60_000L
        updater.onResume()
        advanceUntilIdle()
        assertEquals(1, source.calls)
        now = 30 * 60_000L
        updater.onResume()
        advanceUntilIdle()
        assertEquals(2, source.calls)
    }

    @Test
    fun resumeNeverInterruptsAnOffer() = runTest {
        val updater = updater()
        updater.onResume()
        advanceUntilIdle()
        now = 2 * 60 * 60_000L
        updater.onResume()
        advanceUntilIdle()
        assertEquals(UpdateState.Available(release), updater.state.value)
        assertEquals(1, source.calls)
    }

    @Test
    fun resumeWhileInstallingReturnsToTheOffer() = runTest {
        val updater = updater()
        updater.check()
        advanceUntilIdle()
        updater.install()
        advanceUntilIdle()
        assertEquals(UpdateState.Installing(release), updater.state.value)
        // Home on the installer's screen sends no outcome: coming back to the pack is the only sign.
        updater.onResume()
        advanceUntilIdle()
        assertEquals(UpdateState.Available(release), updater.state.value)
    }

    @Test
    fun startedDoesNotOverwriteAFastOutcome() = runTest {
        installer.fastOutcome = PackageInstaller.STATUS_FAILURE
        val updater = updater()
        updater.check()
        advanceUntilIdle()
        updater.install()
        advanceUntilIdle()
        assertEquals(UpdateState.InstallFailed(release), updater.state.value)
    }

    @Test
    fun downloadErrorIsAStateNotACrash() = runTest {
        downloader.steps = listOf(Download.Progress(262_144, 600_000))
        downloader.error = IllegalStateException("not a network error")
        val updater = updater()
        updater.check()
        advanceUntilIdle()
        updater.install()
        advanceUntilIdle()
        assertEquals(UpdateState.DownloadFailed(release), updater.state.value)
    }
}
