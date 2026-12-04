package com.revaldi.donorku.utils

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

object QrCodeGenerator {
    fun generate(payload: String, size: Int = 768): Bitmap {
        require(payload.isNotBlank()) { "QR payload cannot be blank" }
        val matrix = QRCodeWriter().encode(
            payload,
            BarcodeFormat.QR_CODE,
            size,
            size,
            mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M)
        )
        return matrix.toBitmap()
    }

    fun generateBarcode(payload: String, width: Int = 720, height: Int = 180): Bitmap {
        require(payload.isNotBlank()) { "Barcode payload cannot be blank" }
        val matrix = MultiFormatWriter().encode(
            payload,
            BarcodeFormat.CODE_128,
            width,
            height,
            mapOf(EncodeHintType.MARGIN to 12)
        )
        return matrix.toBitmap()
    }

    private fun com.google.zxing.common.BitMatrix.toBitmap(): Bitmap =
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            for (x in 0 until width) {
                for (y in 0 until height) {
                    setPixel(x, y, if (this@toBitmap[x, y]) Color.BLACK else Color.WHITE)
                }
            }
        }
}
