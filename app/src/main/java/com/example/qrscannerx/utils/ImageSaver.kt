package com.example.qrscannerx.utils

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.os.Environment
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

object ImageSaver {
    suspend fun saveImage(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
        format: ImageFormat,
        savedUri: MutableState<String?>
    ) = withContext(Dispatchers.IO) {
        try {
            val imagesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            val appDir = File(imagesDir, "QRScannerX").apply { mkdirs() }
            val file = File(appDir, "${fileName}.${format.extension}")

            val outputStream = FileOutputStream(file)
            val compressFormat = when (format) {
                ImageFormat.PNG -> Bitmap.CompressFormat.PNG
                ImageFormat.JPG -> Bitmap.CompressFormat.JPEG
            }

            bitmap.compress(compressFormat, 100, outputStream)
            outputStream.flush()
            outputStream.close()

            // Make the image available in the gallery
            MediaScannerConnection.scanFile(
                context,
                arrayOf(file.absolutePath),
                arrayOf(format.mimeType)
            ) { _, _ -> }

            savedUri.value = file.absolutePath
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }
}

enum class ImageFormat(val extension: String, val mimeType: String) {
    PNG("png", "image/png"),
    JPG("jpg", "image/jpeg")
}