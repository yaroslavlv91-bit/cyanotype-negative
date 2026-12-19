package com.example.cyanotypenegative.processing

import android.graphics.Bitmap
import com.example.cyanotypenegative.model.PIXELS_PER_METER_300_DPI
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32

/**
 * Writes a lossless PNG with an embedded pHYs chunk specifying 300 DPI (11811 px/m).
 */
object PngDpiWriter {

    private val PNG_SIGNATURE = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    )

    private val TYPE_IHDR = "IHDR".toByteArray(Charsets.US_ASCII)
    private val TYPE_PHYS = "pHYs".toByteArray(Charsets.US_ASCII)

    fun writePngWithDpi(
        bitmap: Bitmap,
        outputStream: OutputStream,
        pixelsPerMeter: Int = PIXELS_PER_METER_300_DPI
    ) {
        val rawPngStream = ByteArrayOutputStream()
        val ok = bitmap.compress(Bitmap.CompressFormat.PNG, 100, rawPngStream)
        if (!ok) {
            throw IllegalStateException("Не удалось сжать изображение в PNG")
        }
        val rawBytes = rawPngStream.toByteArray()
        injectPhysChunk(rawBytes, outputStream, pixelsPerMeter)
    }

    internal fun injectPhysChunk(
        pngBytes: ByteArray,
        outputStream: OutputStream,
        pixelsPerMeter: Int
    ) {
        if (pngBytes.size < 8 || !hasPngSignature(pngBytes)) {
            outputStream.write(pngBytes)
            outputStream.flush()
            return
        }

        val physChunk = buildPhysChunk(pixelsPerMeter)
        var pos = 8
        var inserted = false

        outputStream.write(pngBytes, 0, 8)

        while (pos + 12 <= pngBytes.size) {
            val length = readIntBigEndian(pngBytes, pos)
            val totalChunkLen = 12 + length
            if (length < 0 || pos + totalChunkLen > pngBytes.size) {
                // Unexpected trailing bytes; write the rest as-is and finish
                outputStream.write(pngBytes, pos, pngBytes.size - pos)
                break
            }

            val isIhdr = matchesType(pngBytes, pos + 4, TYPE_IHDR)
            val isPhys = matchesType(pngBytes, pos + 4, TYPE_PHYS)

            if (!isPhys) {
                outputStream.write(pngBytes, pos, totalChunkLen)
            }

            if (isIhdr && !inserted) {
                outputStream.write(physChunk)
                inserted = true
            }

            pos += totalChunkLen
        }

        outputStream.flush()
    }

    private fun buildPhysChunk(pixelsPerMeter: Int): ByteArray {
        val data = ByteBuffer.allocate(9).order(ByteOrder.BIG_ENDIAN).apply {
            putInt(pixelsPerMeter) // X pixels per unit
            putInt(pixelsPerMeter) // Y pixels per unit
            put(1.toByte())        // Unit specifier: 1 = meter
        }.array()

        val crc = CRC32().apply {
            update(TYPE_PHYS)
            update(data)
        }.value.toInt()

        return ByteBuffer.allocate(12 + data.size).order(ByteOrder.BIG_ENDIAN).apply {
            putInt(data.size)
            put(TYPE_PHYS)
            put(data)
            putInt(crc)
        }.array()
    }

    private fun hasPngSignature(bytes: ByteArray): Boolean {
        for (i in PNG_SIGNATURE.indices) {
            if (bytes[i] != PNG_SIGNATURE[i]) return false
        }
        return true
    }

    private fun matchesType(bytes: ByteArray, offset: Int, expected: ByteArray): Boolean {
        for (i in expected.indices) {
            if (bytes[offset + i] != expected[i]) return false
        }
        return true
    }

    private fun readIntBigEndian(bytes: ByteArray, offset: Int): Int {
        return ((bytes[offset].toInt() and 0xFF) shl 24) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
            (bytes[offset + 3].toInt() and 0xFF)
    }
}
