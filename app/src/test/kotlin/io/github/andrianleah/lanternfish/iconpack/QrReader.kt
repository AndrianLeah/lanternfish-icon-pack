package io.github.andrianleah.lanternfish.iconpack

import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.Result
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader

/** Reads a QR code from ARGB pixels, [width] to a row, with ZXing: the tests' own decoder, apart from the pack's encoder. */
internal fun readQr(pixels: IntArray, width: Int, height: Int): Result {
    val bitmap = BinaryBitmap(HybridBinarizer(RGBLuminanceSource(width, height, pixels)))
    return QRCodeReader().decode(bitmap, mapOf(DecodeHintType.TRY_HARDER to true))
}

/** Reads the QR code of a module grid, drawn [scale] pixels to a module, dark on light. */
internal fun readQr(matrix: List<BooleanArray>, scale: Int = 4): Result {
    val size = matrix.size * scale
    val pixels = IntArray(size * size) { index ->
        val dark = matrix[index / size / scale][index % size / scale]
        if (dark) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
    }
    return readQr(pixels, size, size)
}
