package com.example.cyanotypenegative.processing

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MediaStoreSaver {

    private const val SUBFOLDER = "CyanotypeNegatives"

    fun saveNegativePng(
        context: Context,
        bitmap: Bitmap,
        effectiveDpi: Int,
        wasCappedForMemory: Boolean
    ): Result<String> = runCatching {
        val pixelsPerMeter = (effectiveDpi / 0.0254).toInt()
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "cyanotype_${effectiveDpi}dpi_$timestamp.png"
        val note = if (wasCappedForMemory) " · авто-ограничение от OOM" else ""

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val relativePath = "${Environment.DIRECTORY_PICTURES}/$SUBFOLDER"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, relativePath)
                put(MediaStore.Images.Media.WIDTH, bitmap.width)
                put(MediaStore.Images.Media.HEIGHT, bitmap.height)
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Не удалось создать файл в галерее")

            try {
                resolver.openOutputStream(uri)?.use { stream ->
                    PngDpiWriter.writePngWithDpi(context, bitmap, stream, pixelsPerMeter)
                } ?: throw IllegalStateException("Не удалось открыть поток записи")

                val doneValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }

            "Сохранено: $relativePath/$fileName ($effectiveDpi DPI$note)"
        } else {
            @Suppress("DEPRECATION")
            val picturesDir = Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_PICTURES
            )
            val targetDir = File(picturesDir, SUBFOLDER)
            if (!targetDir.exists() && !targetDir.mkdirs()) {
                throw IllegalStateException("Не удалось создать папку ${targetDir.absolutePath}")
            }
            val file = File(targetDir, fileName)
            FileOutputStream(file).use { stream ->
                PngDpiWriter.writePngWithDpi(context, bitmap, stream, pixelsPerMeter)
            }
            MediaScannerConnection.scanFile(
                context,
                arrayOf(file.absolutePath),
                arrayOf("image/png"),
                null
            )
            "Сохранено: Pictures/$SUBFOLDER/$fileName ($effectiveDpi DPI$note)"
        }
    }
}
