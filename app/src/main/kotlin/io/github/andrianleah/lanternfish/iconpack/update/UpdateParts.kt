package io.github.andrianleah.lanternfish.iconpack.update

import android.content.Intent
import java.io.File
import kotlinx.coroutines.flow.Flow

/** A download's steps: progress, then the whole file or a failure. */
sealed interface Download {
    data class Progress(val bytes: Long, val total: Long) : Download
    data class Done(val file: File) : Download
    data class Failed(val bytes: Long, val total: Long) : Download
}

/** Downloads a release's APK ([ApkDownloader] is the real one). */
interface ReleaseDownloader {
    fun download(release: Release): Flow<Download>

    /** Deletes APKs an earlier run left behind. */
    fun clean()
}

/** What happened when an APK was handed to Android. */
sealed interface InstallResult {
    data object Started : InstallResult
    data object NeedsPermission : InstallResult
    data class Failed(val reason: String) : InstallResult
}

/** Installs a downloaded APK ([UpdateInstaller] is the real one). */
interface ApkInstaller {
    /** `PackageInstaller.STATUS_*` of finished install sessions. */
    val outcomes: Flow<Int>

    fun canInstall(): Boolean

    suspend fun install(apk: File): InstallResult

    /** The system screen where "Install unknown apps" is allowed for the pack; null where the device has none. */
    fun permissionSettings(): Intent?
}
