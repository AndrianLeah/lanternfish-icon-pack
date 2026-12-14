package io.github.andrianleah.lanternfish.iconpack.ui

import com.google.zxing.ResultMetadataType
import io.github.andrianleah.lanternfish.iconpack.data.LaunchableApp
import io.github.andrianleah.lanternfish.iconpack.data.MAX_REQUEST
import io.github.andrianleah.lanternfish.iconpack.data.requestUrl
import io.github.andrianleah.lanternfish.iconpack.readQr
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The pack's QR encoding, read back by a decoder of its own. */
class QrCodeTest {
    /** The longest kind of request: as many apps as one can hold, with long labels, packages and activities. */
    private val longestRequest = requestUrl(
        (1..MAX_REQUEST).map { n ->
            val pkg = "com.example.streaming.provider$n"
            LaunchableApp(pkg, "Streaming Provider Number $n", "$pkg.ui.leanback.LeanbackLauncherActivity", false, false)
        },
    )

    @Test
    fun qrDecodesBackToTheUrl() {
        val result = readQr(qrMatrix(longestRequest))
        assertEquals(longestRequest, result.text)
        assertEquals("M", result.resultMetadata[ResultMetadataType.ERROR_CORRECTION_LEVEL])
    }

    @Test
    fun qrHasAQuietZoneOfFourModules() {
        val matrix = qrMatrix("https://github.com/AndrianLeah/lanternfish-icon-pack")
        val size = matrix.size
        assertTrue(matrix.all { it.size == size })
        for (y in 0 until size) {
            for (x in 0 until size) {
                if (x < 4 || y < 4 || x >= size - 4 || y >= size - 4) assertTrue("Dark at $x,$y in the quiet zone", !matrix[y][x])
            }
        }
        // The top-left finder pattern starts right inside the quiet zone.
        assertTrue(matrix[4][4] && matrix[4][10] && matrix[10][4] && !matrix[5][5])
    }
}
