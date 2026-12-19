package com.example.cyanotypenegative.processing

import android.content.Context
import android.graphics.Bitmap
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32

/**
 * Writes a lossless PNG with an embedded pHYs chunk specifying exact DPI (pixels/meter).
 * Uses a temporary file in cacheDir to avoid large in-memory byte array spikes on 600–1200 DPI exports.
 */
object PngDpiWriter {

    private val PNG_SIGNATURE = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    )

    private val TYPE_IHDR = "IHDR".toByteArray(Charsets.US_ASCII)
    private val TYPE_PHYS = "pHYs".toByteArray(Charsets.US_ASCII)

    fun writePngWithDpi(
        context: Context,
        bitmap: Bitmap,
        outputStream: OutputStream,
        pixelsPerMeter: Int
    ) {
        val tempFile = File.createTempFile("cyanotype_raw_", ".png", context.cacheDir)
        try {
            FileOutputStream(tempFile).use { rawOut ->
                val bufferedOut = BufferedOutputStream(rawOut, 64 * 1024)
                val ok = bitmap.compress(Bitmap.CompressFormat.PNG, 100, bufferedOut)
                bufferedOut.flush()
                if (!ok) {
                    throw IllegalStateException("Не удалось сжать изображение в PNG")
                }
            }

            BufferedInputStream(FileInputStream(tempFile), 64 * 1024).use { input ->
                val bufferedDst = BufferedOutputStream(outputStream, 64 * 1024)
                injectPhysChunk(input, bufferedDst, pixelsPerMeter)
                bufferedDst.flush()
            }
        } finally {
            if (tempFile.exists()) {
                tempFile.delete()
            }
        }
    }

    private fun injectPhysChunk(
        input: InputStream,
        output: OutputStream,
        pixelsPerMeter: Int
    ) {
        val sig = ByteArray(8)
        if (!readFully(input, sig) || !sig.contentEquals(PNG_SIGNATURE)) {
            output.write(sig)
            copyRemaining(input, output)
            return
        }

        val physChunk = buildPhysChunk(pixelsPerMeter)
        val header = ByteArray(8) // 4 bytes length + 4 bytes type
        var inserted = false

        output.write(sig)

        while (readFully(input, header)) {
            val length = readIntBigEndian(header, 0)
            val isIhdr = matchesType(header, 4, TYPE_IHDR)
            val isPhys = matchesType(header, 4, TYPE_PHYS)

            if (length < 0) {
                output.write(header)
                copyRemaining(input, output)
                break
            }

            if (isPhys) {
                // Skip existing pHYs chunk + 4-byte CRC
                skipFully(input, length.toLong() + 4L)
                continue
            }

            output.write(header)
            copyExact(input, output, length.toLong() + 4L)

            if (isIhdr && !inserted) {
                output.write(physChunk)
                inserted = true
            }
        }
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

    private fun readFully(input: InputStream, buffer: ByteArray): Boolean {
        var offset = 0
        while (offset < buffer.size) {
            val n = input.read(buffer, offset, buffer.size - offset)
            if (n <= 0) return false
            offset += n
        }
        return true
    }

    private fun copyExact(input: InputStream, output: OutputStream, bytesToCopy: Long) {
        val buf = ByteArray(32 * 1024)
        var remaining = bytesToCopy
        while (remaining > 0L) {
            val toRead = minOf(remaining, buf.size.toLong()).toInt()
            val n = input.read(buf, 0, toRead)
            if (n <= 0) break
            output.write(buf, 0, n)
            remaining -= n
        }
    }

    private fun copyRemaining(input: InputStream, output: OutputStream) {
        val buf = ByteArray(32 * 1024)
        while (true) {
            val n = input.read(buf)
            if (n <= 0) break
            output.write(buf, 0, n)
        }
    }

    private fun skipFully(input: InputStream, bytesToSkip: Long) {
        var remaining = bytesToSkip
        val scratch = ByteArray(1024)
        while (remaining > 0L) {
            val skipped = input.skip(remaining)
            if (skipped > 0L) {
                remaining -= skipped
            } else {
                val n = input.read(scratch, 0, minOf(remaining, scratch.size.toLong()).toInt())
                if (n <= 0) break
                remaining -= n
            }
        }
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
