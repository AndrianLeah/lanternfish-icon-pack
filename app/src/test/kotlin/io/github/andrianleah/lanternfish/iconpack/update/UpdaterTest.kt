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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UpdaterTest {
    private val release = Release(Version(1, 1, 0), listOf("New icons"), "https://x/a.apk", 600_000)
    private val apk = File("lanternfish-icon-pack-1.1.0.apk")

    private class FakeSource(var latest: Release?, var error: Exception? = null) : ReleaseSource {
        override suspend fun latest(): Release? = error?.let { throw it } ?: latest
    }

    private class FakeDownloader(var steps: List<Download>) : ReleaseDownloader {
        var downloads = 0
        var cleans = 0
        override fun download(release: Release): Flow<Download> = flowOf(*steps.toTypedArray()).also { downloads++ }
        override fun clean() { cleans++ }
    }

    private class FakeInstaller(var allowed: Boolean) : ApkInstaller {
        val installed = mutableListOf<File>()
        override val outcomes = MutableSharedFlow<Int>(extraBufferCapacity = 4)
        override fun canInstall() = allowed
        override suspend fun install(apk: File): InstallResult = InstallResult.Started.also { installed += apk }
        override fun permissionSettings(): Intent? = null
    }

    private val source = FakeSource(release)
    private val downloader = FakeDownloader(listOf(Download.Progress(262_144, 600_000), Download.Done(apk)))
    private val installer = FakeInstaller(allowed = true)

    /**
     * The updater on the test's scheduler: a foreground dispatcher, so `advanceUntilIdle` runs its work, under the
     * background scope's job, so its outcome collector stops when the test ends.
     */
    private fun TestScope.updater() = Updater(
        source, Version(1, 0, 0), downloader, installer,
        CoroutineScope(StandardTestDispatcher(testScheduler) + Job(backgroundScope.coroutineContext[Job])),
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
        updater.permissionMayHaveChanged()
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
        updater.permissionMayHaveChanged()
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
}
