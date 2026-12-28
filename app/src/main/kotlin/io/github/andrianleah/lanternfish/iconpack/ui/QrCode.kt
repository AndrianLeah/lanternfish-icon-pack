package io.github.andrianleah.lanternfish.iconpack.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.nayuki.qrcodegen.DataTooLongException
import io.nayuki.qrcodegen.QrSegment
import kotlin.math.floor
import kotlin.math.max
import io.nayuki.qrcodegen.QrCode as QrEncoder

/** The side of the QR card on the sheet, in dp: as wide as the sheet allows, since every module counts. */
internal const val QR_CARD_DP = 540

/** The light margin around a code, in modules, as the QR standard asks. */
private const val QUIET_ZONE = 4

/** The fewest digits that are worth a segment of their own, which has a header. */
private const val LONG_RUN = 20

/**
 * [text] as a QR code at error correction level L, its quiet zone included: one array per row, true for a dark
 * module. A lit screen has no dirt or damage to correct, so the lowest level gives the smallest code and the largest
 * modules. A long run of digits at its end, as a report's link has, is written as digits, in less than half the room.
 * Throws a [DataTooLongException] when the text is too long for the largest code.
 */
fun qrMatrix(text: String): List<BooleanArray> {
    val digits = text.takeLastWhile { it in '0'..'9' }
    val segments = if (digits.length < LONG_RUN) {
        QrSegment.makeSegments(text)
    } else {
        QrSegment.makeSegments(text.dropLast(digits.length)) + QrSegment.makeNumeric(digits)
    }
    // Exactly L: left to itself, the encoder raises the level whenever the code's size allows it.
    val code = QrEncoder.encodeSegments(
        segments,
        QrEncoder.Ecc.LOW,
        QrEncoder.MIN_VERSION,
        QrEncoder.MAX_VERSION,
        -1,
        false,
    )
    val size = code.size + 2 * QUIET_ZONE
    // Out of the code's bounds, getModule answers light: the quiet zone.
    return List(size) { y -> BooleanArray(size) { x -> code.getModule(x - QUIET_ZONE, y - QUIET_ZONE) } }
}

/**
 * The mockup's QR card: [matrix], quiet zone included, centred on a light card with rounded corners, its modules
 * black. Every module is the same whole number of pixels, as large as the card allows: readers lose their way in a
 * code whose modules alternate between two widths.
 */
@Composable
internal fun QrCode(matrix: List<BooleanArray>, description: String, modifier: Modifier = Modifier) {
    Canvas(
        modifier
            .clip(RoundedCornerShape(24.dp))
            .background(PackColors.ContentPrimary)
            .semantics { contentDescription = description },
    ) {
        val count = matrix.size
        val module = max(1f, floor(size.minDimension / count))
        val origin = floor((size.minDimension - module * count) / 2)
        matrix.forEachIndexed { y, row ->
            // One rectangle per run of dark modules on the row.
            var x = 0
            while (x < count) {
                if (!row[x]) {
                    x++
                    continue
                }
                val start = x
                while (x < count && row[x]) x++
                drawRect(Color.Black, Offset(origin + start * module, origin + y * module), Size((x - start) * module, module))
            }
        }
    }
}
