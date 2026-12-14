package io.github.andrianleah.lanternfish.iconpack.update

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

/**
 * Downloads a release's APK into [dir] (the pack's cache), reporting progress every 256 KB. It is [Download.Done] only
 * when exactly the release's size arrived; anything else deletes what was written: a network failure ends in
 * [Download.Failed], any other exception is rethrown.
 */
class ApkDownloader(private val dir: File) : ReleaseDownloader {
    override fun download(release: Release): Flow<Download> = flow {
        dir.mkdirs()
        val file = File(dir, "lanternfish-icon-pack-${release.version}.apk")
        val total = release.apkSize
        var bytes = 0L
        try {
            val connection = URL(release.apkUrl).openConnection() as? HttpURLConnection ?: throw IOException("not an HTTP link: ${release.apkUrl}")
            try {
                connection.connectTimeout = TIMEOUT_MS
                connection.readTimeout = TIMEOUT_MS
                if (connection.responseCode !in 200..299) throw IOException("download answered ${connection.responseCode}")
                connection.inputStream.use { input ->
                    file.outputStream().use { output ->
                        val buffer = ByteArray(BUFFER)
                        var nextReport = STEP
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            bytes += read
                            if (bytes >= nextReport) {
                                emit(Download.Progress(bytes, total))
                                nextReport += STEP
                            }
                        }
                    }
                }
            } finally {
                connection.disconnect()
            }
            if (bytes == total) {
                emit(Download.Done(file))
            } else {
                file.delete()
                emit(Download.Failed(bytes, total))
            }
        } catch (e: IOException) {
            file.delete()
            emit(Download.Failed(bytes, total))
        } catch (e: Throwable) {
            // Cancellation, or anything else: no partial file stays, and the exception goes on (Updater turns it into
            // a failed download). Emitting here would hide an exception thrown by the collector.
            file.delete()
            throw e
        }
    }.flowOn(Dispatchers.IO)

    /** Deletes APKs left by an earlier run (an install that never started, or the pack closed mid-download). */
    override fun clean() {
        dir.listFiles()?.filter { it.name.endsWith(".apk") }?.forEach { it.delete() }
    }

    private companion object {
        const val BUFFER = 64 * 1024
        const val STEP = 256 * 1024L
        const val TIMEOUT_MS = 15_000
    }
}
