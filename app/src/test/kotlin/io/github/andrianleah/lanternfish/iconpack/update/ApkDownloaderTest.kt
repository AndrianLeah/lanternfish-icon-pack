package io.github.andrianleah.lanternfish.iconpack.update

import com.sun.net.httpserver.HttpServer
import java.io.File
import java.net.InetSocketAddress
import java.nio.file.Files
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Downloads from a local HTTP server that answers with [status] and [body]. */
class ApkDownloaderTest {
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    private val dir: File = Files.createTempDirectory("updates").toFile()
    private var status = 200
    private var body = ByteArray(0)

    @Before
    fun start() {
        server.createContext("/a.apk") { exchange ->
            exchange.sendResponseHeaders(status, if (body.isEmpty()) -1 else body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
    }

    @After
    fun stop() {
        server.stop(0)
        dir.deleteRecursively()
    }

    private fun release(size: Long) = Release(Version(1, 1, 0), emptyList(), "http://127.0.0.1:${server.address.port}/a.apk", size)

    private fun apks() = dir.listFiles().orEmpty().filter { it.name.endsWith(".apk") }

    @Test
    fun wholeFileIsDone() = runBlocking {
        body = ByteArray(600_000) { it.toByte() }
        val steps = ApkDownloader(dir).download(release(600_000)).toList()
        assertTrue(steps.dropLast(1).all { it is Download.Progress })
        // One report past each 256 KB boundary, wherever the read that crosses it ends.
        val reported = steps.filterIsInstance<Download.Progress>().map { it.bytes }
        assertEquals(2, reported.size)
        assertTrue(reported[0] >= 262_144 && reported[1] >= 524_288 && reported[1] < 600_000)
        val done = steps.last() as Download.Done
        assertEquals(600_000L, done.file.length())
    }

    @Test
    fun shortDownloadFailsAndLeavesNoFile() = runBlocking {
        body = ByteArray(1_000)
        assertEquals(Download.Failed(1_000, 600_000), ApkDownloader(dir).download(release(600_000)).toList().last())
        assertEquals(emptyList<File>(), apks())
    }

    @Test
    fun serverErrorFails() = runBlocking {
        status = 500
        assertEquals(Download.Failed(0, 600_000), ApkDownloader(dir).download(release(600_000)).toList().last())
        assertEquals(emptyList<File>(), apks())
    }

    @Test
    fun anyErrorFailsInsteadOfCrashing() = runBlocking {
        // Not HTTP: opening it gives no HttpURLConnection, which threw past the IOException handler.
        val release = Release(Version(1, 1, 0), emptyList(), File(dir, "elsewhere.apk").toURI().toString(), 600_000)
        assertEquals(Download.Failed(0, 600_000), ApkDownloader(dir).download(release).toList().last())
        assertEquals(emptyList<File>(), apks())
    }

    @Test
    fun cleanDeletesLeftoverApks() {
        File(dir, "x.apk").writeText("old")
        File(dir, "keep.txt").writeText("keep")
        ApkDownloader(dir).clean()
        assertEquals(listOf("keep.txt"), dir.listFiles().orEmpty().map { it.name })
    }
}
