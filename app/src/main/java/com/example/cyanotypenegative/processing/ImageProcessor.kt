package com.example.cyanotypenegative.processing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.exifinterface.media.ExifInterface
import com.example.cyanotypenegative.model.ExportGeometry
import com.example.cyanotypenegative.model.MAX_ORIGINAL_FORMAT_EXPORT_PX
import com.example.cyanotypenegative.model.MAX_PREVIEW_PX
import com.example.cyanotypenegative.model.MM_PER_INCH
import com.example.cyanotypenegative.model.NegativeSettings
import com.example.cyanotypenegative.model.PrintFormat
import com.example.cyanotypenegative.model.SAFE_MAX_EXPORT_PIXELS
import com.example.cyanotypenegative.model.ViewMode
import com.example.cyanotypenegative.model.borderPixelsAtDpi
import com.example.cyanotypenegative.model.computeFitDimensions
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class DecodedImage(
    val bitmap: Bitmap,
    val originalWidth: Int,
    val originalHeight: Int
)

data class ProcessedResult(
    val bitmap: Bitmap,
    val exportWidthPx: Int,
    val exportHeightPx: Int,
    val effectiveDpi: Int,
    val wasCappedForMemory: Boolean
)

object ImageProcessor {

    private const val AUTO_LEVEL_CLIP_FRACTION = 0.005f
    private const val TEMP_PREFIX = "cyanotype_src_"
    private const val MARK_RADIUS_MM = 1.8f     // 3.6 mm total crosshair diameter
    private const val MARK_STROKE_MM = 0.18f    // crisp ~0.18 mm line weight

    // Prussian blue simulation colors (positive print on warm cotton paper)
    private const val SHADOW_R = 11f
    private const val SHADOW_G = 34f
    private const val SHADOW_B = 64f

    private const val MID_R = 37f
    private const val MID_G = 91f
    private const val MID_B = 137f

    private const val PAPER_R = 244f
    private const val PAPER_G = 241f
    private const val PAPER_B = 232f

    private const val PAPER_BG_COLOR = 0xFFF4F1E8.toInt()

    /**
     * Immediately copies the selected content:// URI into a private cache file
     * while the temporary read grant is active.
     */
    fun copyUriToCacheFile(context: Context, uri: Uri, previousFile: File?): File {
        val targetFile = File(context.cacheDir, "${TEMP_PREFIX}${System.currentTimeMillis()}.img")
        try {
            val resolver = context.contentResolver
            val input = resolver.openInputStream(uri)
                ?: throw IOException("ContentResolver.openInputStream вернул null для $uri")
            var totalBytes = 0L
            input.use { src ->
                FileOutputStream(targetFile).use { dst ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = src.read(buffer)
                        if (read <= 0) break
                        dst.write(buffer, 0, read)
                        totalBytes += read
                    }
                    dst.flush()
                }
            }
            if (totalBytes <= 0L) {
                targetFile.delete()
                throw IOException("Выбранный файл пуст (0 байт)")
            }
            if (previousFile != null && previousFile != targetFile && previousFile.exists()) {
                previousFile.delete()
            }
            return targetFile
        } catch (e: Exception) {
            if (targetFile.exists()) {
                targetFile.delete()
            }
            throw e
        }
    }

    /**
     * Decodes a local cache file safely using ImageDecoder on API 28+
     * (handles HEIC/HEIF/WebP/PNG/JPEG + automatic EXIF orientation),
     * falling back to BitmapFactory + ExifInterface if needed.
     */
    fun decodeFromFile(file: File, maxDimension: Int): DecodedImage {
        if (!file.exists() || file.length() <= 0L) {
            throw IOException("Локальный временный файл изображения отсутствует")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                return decodeWithImageDecoder(file, maxDimension)
            } catch (_: Throwable) {
                // Fall back to BitmapFactory below
            }
        }
        return decodeWithBitmapFactory(file, maxDimension)
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun decodeWithImageDecoder(file: File, maxDimension: Int): DecodedImage {
        var origW = 0
        var origH = 0
        val source = ImageDecoder.createSource(file)
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.isMutableRequired = true
            origW = info.size.width
            origH = info.size.height
            val maxSide = max(origW, origH)
            if (maxSide > maxDimension && maxSide > 0) {
                val scale = maxDimension.toFloat() / maxSide.toFloat()
                val targetW = (origW * scale).roundToInt().coerceAtLeast(1)
                val targetH = (origH * scale).roundToInt().coerceAtLeast(1)
                decoder.setTargetSize(targetW, targetH)
            }
        }
        if (origW <= 0 || origH <= 0) {
            origW = bitmap.width
            origH = bitmap.height
        }
        return DecodedImage(
            bitmap = bitmap,
            originalWidth = origW,
            originalHeight = origH
        )
    }

    private fun decodeWithBitmapFactory(file: File, maxDimension: Int): DecodedImage {
        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val rawW = bounds.outWidth
        val rawH = bounds.outHeight
        if (rawW <= 0 || rawH <= 0) {
            throw IllegalStateException("Неподдерживаемый или повреждённый формат изображения")
        }

        val orientation = try {
            ExifInterface(file).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val maxRaw = max(rawW, rawH)
        var sampleSize = 1
        while (maxRaw / (sampleSize * 2) >= maxDimension) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inMutable = true
        }

        val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOptions)
            ?: throw IllegalStateException("BitmapFactory не смог декодировать файл")

        val matrix = buildExifMatrix(orientation)
        val swapsAxes = orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
            orientation == ExifInterface.ORIENTATION_ROTATE_270 ||
            orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
            orientation == ExifInterface.ORIENTATION_TRANSVERSE

        val origRotatedW = if (swapsAxes) rawH else rawW
        val origRotatedH = if (swapsAxes) rawW else rawH

        val rotatedW = if (swapsAxes) decoded.height else decoded.width
        val rotatedH = if (swapsAxes) decoded.width else decoded.height
        val rotatedMax = max(rotatedW, rotatedH)
        if (rotatedMax > maxDimension) {
            val scale = maxDimension.toFloat() / rotatedMax.toFloat()
            matrix.postScale(scale, scale)
        }

        val finalBitmap = if (matrix.isIdentity) {
            if (decoded.config == Bitmap.Config.ARGB_8888 && decoded.isMutable) {
                decoded
            } else {
                val copy = decoded.copy(Bitmap.Config.ARGB_8888, true)
                decoded.recycle()
                copy
            }
        } else {
            val transformed = Bitmap.createBitmap(
                decoded,
                0,
                0,
                decoded.width,
                decoded.height,
                matrix,
                true
            )
            if (transformed !== decoded) {
                decoded.recycle()
            }
            if (transformed.isMutable && transformed.config == Bitmap.Config.ARGB_8888) {
                transformed
            } else {
                val copy = transformed.copy(Bitmap.Config.ARGB_8888, true)
                transformed.recycle()
                copy
            }
        }

        return DecodedImage(
            bitmap = finalBitmap,
            originalWidth = origRotatedW,
            originalHeight = origRotatedH
        )
    }

    private fun buildExifMatrix(orientation: Int): Matrix {
        val m = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> m.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.setScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                m.setRotate(90f)
                m.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> m.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                m.setRotate(-90f)
                m.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> m.setRotate(-90f)
            else -> Unit
        }
        return m
    }

    fun calculateExportGeometry(
        origWidth: Int,
        origHeight: Int,
        settings: NegativeSettings
    ): ExportGeometry {
        val isLandscape = origWidth > origHeight
        val formatGeo = settings.printFormat.exportGeometry(settings.printDpi, isLandscape)
        if (formatGeo != null) {
            return formatGeo
        }

        // ORIGINAL format: preserve high resolution without an artificial 4096 px cap,
        // while staying within SAFE_MAX_EXPORT_PIXELS.
        val dpi = settings.printDpi.value
        val borderPx = borderPixelsAtDpi(settings.effectiveBorderMm, dpi)
        val maxOrig = max(origWidth, origHeight)
        val scaleByMaxSide = if (maxOrig > MAX_ORIGINAL_FORMAT_EXPORT_PX) {
            MAX_ORIGINAL_FORMAT_EXPORT_PX.toFloat() / maxOrig.toFloat()
        } else {
            1f
        }
        var contentW = (origWidth * scaleByMaxSide).roundToInt().coerceAtLeast(1)
        var contentH = (origHeight * scaleByMaxSide).roundToInt().coerceAtLeast(1)
        var outW = contentW + borderPx * 2
        var outH = contentH + borderPx * 2
        var effectiveDpi = dpi
        var capped = false

        val total = outW.toLong() * outH.toLong()
        if (total > SAFE_MAX_EXPORT_PIXELS) {
            val scale = sqrt(SAFE_MAX_EXPORT_PIXELS.toDouble() / total.toDouble())
            outW = (outW * scale).roundToInt().coerceAtLeast(1)
            outH = (outH * scale).roundToInt().coerceAtLeast(1)
            effectiveDpi = (dpi * scale).roundToInt().coerceAtLeast(300)
            capped = true
        }

        return ExportGeometry(
            widthPx = outW,
            heightPx = outH,
            effectiveDpi = effectiveDpi,
            wasCappedForMemory = capped
        )
    }

    /**
     * Memory-optimized pipeline:
     * Uses a single ByteArray luminance buffer + 256-entry LUTs + sliding 3-row buffers,
     * writing processed pixels back in-place row-by-row into a mutable Bitmap.
     */
    fun process(
        source: Bitmap,
        settings: NegativeSettings,
        mode: ViewMode,
        isExport: Boolean,
        origWidth: Int = source.width,
        origHeight: Int = source.height,
        consumeSource: Boolean = false
    ): ProcessedResult {
        val geo = calculateExportGeometry(origWidth, origHeight, settings)

        if (!isExport && mode == ViewMode.ORIGINAL) {
            return ProcessedResult(
                bitmap = source,
                exportWidthPx = geo.widthPx,
                exportHeightPx = geo.heightPx,
                effectiveDpi = geo.effectiveDpi,
                wasCappedForMemory = geo.wasCappedForMemory
            )
        }

        val targetCanvasSize = if (isExport) {
            geo.widthPx to geo.heightPx
        } else {
            computeFitDimensions(geo.widthPx, geo.heightPx, MAX_PREVIEW_PX, MAX_PREVIEW_PX)
        }
        val canvasW = targetCanvasSize.first.coerceAtLeast(1)
        val canvasH = targetCanvasSize.second.coerceAtLeast(1)

        val scaleToCanvas = canvasW.toFloat() / geo.widthPx.toFloat()
        val exportBorderPx = borderPixelsAtDpi(settings.effectiveBorderMm, geo.effectiveDpi)
        val borderPx = if (exportBorderPx > 0) {
            if (isExport) {
                exportBorderPx
            } else {
                (exportBorderPx * scaleToCanvas).roundToInt().coerceAtLeast(10)
            }
        } else {
            0
        }

        val innerW = (canvasW - borderPx * 2).coerceAtLeast(1)
        val innerH = (canvasH - borderPx * 2).coerceAtLeast(1)

        val (contentW, contentH) = if (settings.printFormat == PrintFormat.ORIGINAL) {
            innerW to innerH
        } else {
            computeFitDimensions(source.width, source.height, innerW, innerH)
        }

        val workBitmap = prepareMutableWorkBitmap(source, contentW, contentH, consumeSource)
        try {
            processInPlaceMemorySafe(workBitmap, settings, mode, isExport)
        } catch (e: Exception) {
            if (workBitmap !== source) {
                workBitmap.recycle()
            } else if (consumeSource) {
                source.recycle()
            }
            throw e
        }

        val isSimulation = !isExport && mode == ViewMode.SIMULATION
        val bgColor = if (isSimulation) PAPER_BG_COLOR else Color.WHITE
        val drawMarks = !isSimulation && settings.addRegistrationMarks && borderPx > 0

        val finalBitmap = if (contentW == canvasW && contentH == canvasH && !drawMarks) {
            workBitmap
        } else {
            val canvasBitmap = Bitmap.createBitmap(canvasW, canvasH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(canvasBitmap)
            canvas.drawColor(bgColor)
            val left = (canvasW - contentW) / 2f
            val top = (canvasH - contentH) / 2f
            canvas.drawBitmap(workBitmap, left, top, null)
            if (workBitmap !== source || consumeSource) {
                workBitmap.recycle()
            }
            if (drawMarks) {
                drawRegistrationMarks(
                    canvas = canvas,
                    canvasW = canvasW,
                    canvasH = canvasH,
                    borderPx = borderPx,
                    effectiveDpi = geo.effectiveDpi,
                    scaleToCanvas = scaleToCanvas
                )
            }
            canvasBitmap
        }

        return ProcessedResult(
            bitmap = finalBitmap,
            exportWidthPx = geo.widthPx,
            exportHeightPx = geo.heightPx,
            effectiveDpi = geo.effectiveDpi,
            wasCappedForMemory = geo.wasCappedForMemory
        )
    }

    private fun prepareMutableWorkBitmap(
        source: Bitmap,
        targetW: Int,
        targetH: Int,
        consumeSource: Boolean
    ): Bitmap {
        if (source.width == targetW && source.height == targetH) {
            if (consumeSource && source.isMutable && source.config == Bitmap.Config.ARGB_8888) {
                return source
            }
            val copy = source.copy(Bitmap.Config.ARGB_8888, true)
            if (consumeSource) {
                source.recycle()
            }
            return copy
        }
        val scaled = Bitmap.createScaledBitmap(source, targetW, targetH, true)
        if (consumeSource && scaled !== source) {
            source.recycle()
        }
        if (scaled.isMutable && scaled.config == Bitmap.Config.ARGB_8888) {
            return scaled
        }
        val mutableCopy = scaled.copy(Bitmap.Config.ARGB_8888, true)
        if (scaled !== source) {
            scaled.recycle()
        }
        return mutableCopy
    }

    private fun processInPlaceMemorySafe(
        bitmap: Bitmap,
        settings: NegativeSettings,
        mode: ViewMode,
        isExport: Boolean
    ) {
        val w = bitmap.width
        val h = bitmap.height
        val total = w * h

        // 1. Single ByteArray luminance buffer (4x smaller than IntArray/FloatArray!)
        val lum = ByteArray(total)
        val hist = IntArray(256)
        val rowPixels = IntArray(w)

        for (y in 0 until h) {
            bitmap.getPixels(rowPixels, 0, w, 0, y, w, 1)
            val rowOffset = y * w
            for (x in 0 until w) {
                val c = rowPixels[x]
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                // BT.709 integer approximation (sum of weights = 10000)
                val yVal = ((2126 * r + 7152 * g + 722 * b + 5000) / 10000).coerceIn(0, 255)
                lum[rowOffset + x] = yVal.toByte()
                hist[yVal]++
            }
        }

        // 2. Build 256-entry auto-levels LUT (0.5% soft clipping)
        val levelLut = if (settings.autoLevels) {
            buildAutoLevelsLut(hist, total)
        } else {
            null
        }
        if (levelLut != null) {
            for (i in 0 until total) {
                val idx = lum[i].toInt() and 0xFF
                lum[i] = levelLut[idx]
            }
        }

        // 3. Build 256-entry color LUT (cyanotype curve + invert + density + ink profile OR simulation)
        val isSimulation = !isExport && mode == ViewMode.SIMULATION
        val colorLut = buildColorLut(settings, isSimulation)

        val sharpen = settings.sharpenEnabled && settings.sharpenAmount > 0.001f && w >= 3 && h >= 3
        val mirror = !isSimulation && settings.mirrorHorizontal
        val a = settings.sharpenAmount * 0.5f
        val centerWeight = 1f + 4f * a

        // 4. Sliding 3-row buffers so we can write processed rows back into `bitmap` in-place
        val prevRow = ByteArray(w)
        val currRow = ByteArray(w)
        val nextRow = ByteArray(w)

        System.arraycopy(lum, 0, prevRow, 0, w)
        System.arraycopy(lum, 0, currRow, 0, w)
        if (h > 1) {
            System.arraycopy(lum, w, nextRow, 0, w)
        } else {
            System.arraycopy(lum, 0, nextRow, 0, w)
        }

        for (y in 0 until h) {
            if (y > 0) {
                // Rotate buffers without allocations
                System.arraycopy(currRow, 0, prevRow, 0, w)
                System.arraycopy(nextRow, 0, currRow, 0, w)
                val nextY = (y + 1).coerceAtMost(h - 1)
                System.arraycopy(lum, nextY * w, nextRow, 0, w)
            }

            val isEdgeY = y == 0 || y == h - 1
            for (x in 0 until w) {
                val lumByte: Int = if (sharpen && !isEdgeY && x > 0 && x < w - 1) {
                    val center = currRow[x].toInt() and 0xFF
                    val neighbors = (currRow[x - 1].toInt() and 0xFF) +
                        (currRow[x + 1].toInt() and 0xFF) +
                        (prevRow[x].toInt() and 0xFF) +
                        (nextRow[x].toInt() and 0xFF)
                    (center * centerWeight - a * neighbors).roundToInt().coerceIn(0, 255)
                } else {
                    currRow[x].toInt() and 0xFF
                }

                val dstX = if (mirror) (w - 1 - x) else x
                rowPixels[dstX] = colorLut[lumByte]
            }

            bitmap.setPixels(rowPixels, 0, w, 0, y, w, 1)
        }
    }

    private fun buildAutoLevelsLut(hist: IntArray, total: Int): ByteArray? {
        val clipCount = (total * AUTO_LEVEL_CLIP_FRACTION).roundToInt().coerceAtLeast(0)

        var lowBin = 0
        var acc = 0
        while (lowBin < 255) {
            acc += hist[lowBin]
            if (acc > clipCount) break
            lowBin++
        }

        var highBin = 255
        acc = 0
        while (highBin > lowBin) {
            acc += hist[highBin]
            if (acc > clipCount) break
            highBin--
        }

        if (highBin <= lowBin + 1) return null

        val lut = ByteArray(256)
        val scale = 255f / (highBin - lowBin).toFloat()
        for (i in 0..255) {
            lut[i] = ((i - lowBin) * scale).roundToInt().coerceIn(0, 255).toByte()
        }
        return lut
    }

    private fun buildColorLut(
        settings: NegativeSettings,
        isSimulation: Boolean
    ): IntArray {
        val gamma = settings.gamma.coerceIn(0.4f, 1.8f)
        val contrast = settings.contrast.coerceIn(0.5f, 2.0f)
        val shadowLift = settings.shadowLift.coerceIn(0f, 0.30f)
        val maxDensity = settings.maxDensity.coerceIn(0.5f, 1.0f)
        val invert = settings.invert
        val inkMode = settings.inkMode

        val lut = IntArray(256)
        for (i in 0..255) {
            var v = i / 255f
            val inv = 1f - v
            v = (v + shadowLift * inv * inv * inv).coerceIn(0f, 1f)
            v = v.pow(gamma).coerceIn(0f, 1f)
            v = ((v - 0.5f) * contrast + 0.5f).coerceIn(0f, 1f)

            lut[i] = if (isSimulation) {
                val r: Int
                val g: Int
                val b: Int
                if (v < 0.5f) {
                    val t = v * 2f
                    r = (SHADOW_R + (MID_R - SHADOW_R) * t).roundToInt()
                    g = (SHADOW_G + (MID_G - SHADOW_G) * t).roundToInt()
                    b = (SHADOW_B + (MID_B - SHADOW_B) * t).roundToInt()
                } else {
                    val t = (v - 0.5f) * 2f
                    r = (MID_R + (PAPER_R - MID_R) * t).roundToInt()
                    g = (MID_G + (PAPER_G - MID_G) * t).roundToInt()
                    b = (MID_B + (PAPER_B - MID_B) * t).roundToInt()
                }
                (0xFF shl 24) or
                    (r.coerceIn(0, 255) shl 16) or
                    (g.coerceIn(0, 255) shl 8) or
                    b.coerceIn(0, 255)
            } else {
                val density = if (invert) {
                    v * maxDensity
                } else {
                    (1f - v) * maxDensity
                }
                inkMode.colorForDensity(density)
            }
        }
        return lut
    }

    /**
     * Draws 4 strictly symmetric black crosshair + circle registration marks
     * inside the white border corners (strictly outside the photo area).
     */
    private fun drawRegistrationMarks(
        canvas: Canvas,
        canvasW: Int,
        canvasH: Int,
        borderPx: Int,
        effectiveDpi: Int,
        scaleToCanvas: Float
    ) {
        val rawRadius = MARK_RADIUS_MM / MM_PER_INCH * effectiveDpi * scaleToCanvas
        val radius = min(rawRadius, borderPx * 0.36f).coerceAtLeast(3f)
        val ringRadius = radius * 0.50f
        val strokeWidth = (MARK_STROKE_MM / MM_PER_INCH * effectiveDpi * scaleToCanvas)
            .coerceAtLeast(1.25f)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
        }

        val cx = borderPx * 0.5f
        val cy = borderPx * 0.5f

        val centers = arrayOf(
            cx to cy,
            (canvasW - cx) to cy,
            cx to (canvasH - cy),
            (canvasW - cx) to (canvasH - cy)
        )

        for ((x, y) in centers) {
            canvas.drawLine(x - radius, y, x + radius, y, paint)
            canvas.drawLine(x, y - radius, x, y + radius, paint)
            canvas.drawCircle(x, y, ringRadius, paint)
        }
    }
}
