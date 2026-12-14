package io.github.andrianleah.lanternfish.iconpack.update

import android.content.Intent
import android.content.pm.PackageInstaller
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** What the Updates section shows. */
sealed interface UpdateState {
    data object NotChecked : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data object CheckFailed : UpdateState
    data class Available(val release: Release) : UpdateState
    data class Downloading(val release: Release, val bytes: Long, val total: Long) : UpdateState
    data class DownloadFailed(val release: Release) : UpdateState
    data class NeedsPermission(val release: Release) : UpdateState
    data class Installing(val release: Release) : UpdateState
    data class InstallFailed(val release: Release) : UpdateState
}

/**
 * Checks GitHub for a newer release, downloads it and hands it to Android's installer, one step at a time, in [scope]
 * (the pack's screen). A failure is a state, never an exception. Nothing is downloaded before "Install unknown apps"
 * is allowed; a cancelled install goes back to the offer. [onResume] is called each time the screen comes to the
 * front: it checks again when the last check is half an hour old, and picks up from the system's screens.
 */
class Updater(
    private val source: ReleaseSource,
    private val installed: Version,
    private val downloader: ReleaseDownloader,
    private val installer: ApkInstaller,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val _state = MutableStateFlow<UpdateState>(UpdateState.NotChecked)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private var download: Job? = null
    private var lastCheck: Long? = null

    init {
        scope.launch {
            installer.outcomes.collect { status ->
                val installing = _state.value as? UpdateState.Installing ?: return@collect
                when (status) {
                    // Android replaces the pack and closes it; the user opens it again.
                    PackageInstaller.STATUS_SUCCESS -> Unit
                    PackageInstaller.STATUS_FAILURE_ABORTED -> _state.value = UpdateState.Available(installing.release)
                    else -> _state.value = UpdateState.InstallFailed(installing.release)
                }
            }
        }
    }

    /** Asks GitHub for the latest release; ignored while a check, a download or an install runs. */
    fun check() {
        val now = _state.value
        if (now is UpdateState.Checking || now is UpdateState.Downloading || now is UpdateState.Installing) return
        _state.value = UpdateState.Checking
        lastCheck = clock()
        scope.launch {
            downloader.clean()
            _state.value = try {
                val latest = source.latest()
                if (latest != null && latest.version > installed) UpdateState.Available(latest) else UpdateState.UpToDate
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                UpdateState.CheckFailed
            }
        }
    }

    /** Downloads the offered release and hands it to Android, or asks for "Install unknown apps" first. */
    fun install() {
        val release = when (val now = _state.value) {
            is UpdateState.Available -> now.release
            is UpdateState.DownloadFailed -> now.release
            is UpdateState.NeedsPermission -> now.release
            is UpdateState.InstallFailed -> now.release
            else -> return
        }
        if (!installer.canInstall()) {
            _state.value = UpdateState.NeedsPermission(release)
            return
        }
        download?.cancel()
        _state.value = UpdateState.Downloading(release, 0, release.apkSize)
        download = scope.launch {
            try {
                collectDownload(release)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The scope has no handler: an exception here would close the pack.
                _state.value = UpdateState.DownloadFailed(release)
            }
        }
    }

    /** Follows the download to its end and hands the file to Android. */
    private suspend fun collectDownload(release: Release) {
        downloader.download(release).collect { step ->
            when (step) {
                is Download.Progress -> _state.value = UpdateState.Downloading(release, step.bytes, step.total)
                is Download.Failed -> _state.value = UpdateState.DownloadFailed(release)
                is Download.Done -> {
                    _state.value = UpdateState.Installing(release)
                    // Started leaves the state alone: an outcome may already have arrived.
                    when (installer.install(step.file)) {
                        InstallResult.Started -> Unit
                        InstallResult.NeedsPermission -> _state.value = UpdateState.NeedsPermission(release)
                        is InstallResult.Failed -> _state.value = UpdateState.InstallFailed(release)
                    }
                }
            }
        }
    }

    /**
     * The pack's screen is in front again. Back from "Install unknown apps" with it allowed, the download starts; back
     * while installing, the installer's screen was left without an answer (Home sends none), so the offer returns;
     * otherwise GitHub is asked again when the last check is [RECHECK_MS] old. An offer or a download is never
     * interrupted.
     */
    fun onResume() {
        when (val now = _state.value) {
            is UpdateState.NeedsPermission -> if (installer.canInstall()) install()
            is UpdateState.Installing -> _state.value = UpdateState.Available(now.release)
            UpdateState.NotChecked, UpdateState.UpToDate, UpdateState.CheckFailed -> {
                val last = lastCheck
                if (last == null || clock() - last >= RECHECK_MS) check()
            }
            else -> Unit
        }
    }

    fun permissionSettings(): Intent? = installer.permissionSettings()

    companion object {
        /** Half an hour: a TV keeps the pack open for days, and GitHub allows 60 requests an hour. */
        const val RECHECK_MS = 30 * 60_000L
    }
}
