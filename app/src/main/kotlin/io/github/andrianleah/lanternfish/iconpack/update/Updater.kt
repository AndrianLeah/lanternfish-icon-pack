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
 * is allowed; a cancelled install goes back to the offer.
 */
class Updater(
    private val source: ReleaseSource,
    private val installed: Version,
    private val downloader: ReleaseDownloader,
    private val installer: ApkInstaller,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow<UpdateState>(UpdateState.NotChecked)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private var download: Job? = null

    init {
        scope.launch {
            installer.outcomes.collect { status ->
                val installing = _state.value as? UpdateState.Installing ?: return@collect
                when (status) {
                    // Android replaces the pack and restarts it.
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
            downloader.download(release).collect { step ->
                when (step) {
                    is Download.Progress -> _state.value = UpdateState.Downloading(release, step.bytes, step.total)
                    is Download.Failed -> _state.value = UpdateState.DownloadFailed(release)
                    is Download.Done -> {
                        _state.value = UpdateState.Installing(release)
                        _state.value = when (installer.install(step.file)) {
                            InstallResult.Started -> UpdateState.Installing(release)
                            InstallResult.NeedsPermission -> UpdateState.NeedsPermission(release)
                            is InstallResult.Failed -> UpdateState.InstallFailed(release)
                        }
                    }
                }
            }
        }
    }

    /** Back from the system settings: allowed now, the download starts by itself. */
    fun permissionMayHaveChanged() {
        if (_state.value is UpdateState.NeedsPermission && installer.canInstall()) install()
    }

    fun permissionSettings(): Intent? = installer.permissionSettings()
}
