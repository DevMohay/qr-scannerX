package com.example.qrscannerx.utils

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.WriterException
import com.google.zxing.qrcode.QRCodeWriter
import java.util.Hashtable

object QRCodeGenerator {
    private const val QR_CODE_SIZE = 1000
    
    fun generateQRCode(content: String, width: Int = QR_CODE_SIZE, height: Int = QR_CODE_SIZE): Bitmap? {
        return try {
            val hints: Hashtable<EncodeHintType, String> = Hashtable()
            hints[EncodeHintType.CHARACTER_SET] = "UTF-8"
            val bitMatrix = QRCodeWriter().encode(
                content,
                BarcodeFormat.QR_CODE,
                width,
                height,
                hints
            )
            val matrixWidth = bitMatrix.width
            val matrixHeight = bitMatrix.height
            val pixels = IntArray(matrixWidth * matrixHeight)
            
            for (y in 0 until matrixHeight) {
                val offset = y * matrixWidth
                for (x in 0 until matrixWidth) {
                    pixels[offset + x] = if (bitMatrix[x, y]) Color.BLACK else Color.WHITE
                }
            }
            
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, matrixWidth, matrixHeight)
            }
        } catch (e: WriterException) {
            e.printStackTrace()
            null
        }
    }
}