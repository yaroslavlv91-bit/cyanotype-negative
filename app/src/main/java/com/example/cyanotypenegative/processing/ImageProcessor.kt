package com.example.cyanotypenegative.processing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.example.cyanotypenegative.model.MAX_EXPORT_PX
import com.example.cyanotypenegative.model.MAX_PREVIEW_PX
import com.example.cyanotypenegative.model.NegativeSettings
import com.example.cyanotypenegative.model.PrintFormat
import com.example.cyanotypenegative.model.ViewMode
import com.example.cyanotypenegative.model.borderPixelsAt300Dpi
import com.example.cyanotypenegative.model.computeFitDimensions
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

data class DecodedImage(
    val bitmap: Bitmap,
    val originalWidth: Int,
    val originalHeight: Int
)

data class ProcessedResult(
    val bitmap: Bitmap,
    val exportWidthPx: Int,
    val exportHeightPx: Int
)

object ImageProcessor {

    private const val CURVE_LUT_SIZE = 1024
    private const val AUTO_LEVEL_CLIP_FRACTION = 0.005f

    // Prussian blue simulation colors (positive print on cotton paper)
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

    fun decodeWithExif(
        context: Context,
        uri: Uri,
        maxDimension: Int
    ): DecodedImage {
        val resolver = context.contentResolver

        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: throw IllegalStateException("Не удалось открыть выбранное изображение")

        val rawW = bounds.outWidth
        val rawH = bounds.outHeight
        if (rawW <= 0 || rawH <= 0) {
            throw IllegalStateException("Повреждённый или неподдерживаемый файл изображения")
        }

        val orientation = try {
            resolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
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
            inMutable = false
        }

        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: throw IllegalStateException("Не удалось декодировать изображение")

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
            if (decoded.config == Bitmap.Config.ARGB_8888) {
                decoded
            } else {
                val copy = decoded.copy(Bitmap.Config.ARGB_8888, false)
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
            transformed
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

    fun calculateExportSize(
        origWidth: Int,
        origHeight: Int,
        settings: NegativeSettings
    ): Pair<Int, Int> {
        val isLandscape = origWidth > origHeight
        val formatTarget = settings.printFormat.targetPixelsAt300Dpi(isLandscape)
        if (formatTarget != null) {
            return formatTarget
        }
        val maxOrig = max(origWidth, origHeight)
        val scale = if (maxOrig > MAX_EXPORT_PX) {
            MAX_EXPORT_PX.toFloat() / maxOrig.toFloat()
        } else {
            1f
        }
        val scaledW = (origWidth * scale).roundToInt().coerceAtLeast(1)
        val scaledH = (origHeight * scale).roundToInt().coerceAtLeast(1)
        if (!settings.whiteBorder) {
            return scaledW to scaledH
        }
        val borderPx = borderPixelsAt300Dpi()
        val withBorderW = scaledW + borderPx * 2
        val withBorderH = scaledH + borderPx * 2
        if (max(withBorderW, withBorderH) <= MAX_EXPORT_PX) {
            return withBorderW to withBorderH
        }
        val avail = MAX_EXPORT_PX - borderPx * 2
        val (fitW, fitH) = computeFitDimensions(scaledW, scaledH, avail, avail)
        return (fitW + borderPx * 2) to (fitH + borderPx * 2)
    }

    fun process(
        source: Bitmap,
        settings: NegativeSettings,
        mode: ViewMode,
        isExport: Boolean,
        origWidth: Int = source.width,
        origHeight: Int = source.height
    ): ProcessedResult {
        val (exportW, exportH) = calculateExportSize(origWidth, origHeight, settings)

        if (!isExport && mode == ViewMode.ORIGINAL) {
            return ProcessedResult(
                bitmap = source,
                exportWidthPx = exportW,
                exportHeightPx = exportH
            )
        }

        val targetCanvasSize = if (isExport) {
            exportW to exportH
        } else {
            computeFitDimensions(exportW, exportH, MAX_PREVIEW_PX, MAX_PREVIEW_PX)
        }
        val canvasW = targetCanvasSize.first.coerceAtLeast(1)
        val canvasH = targetCanvasSize.second.coerceAtLeast(1)

        val borderPx300 = borderPixelsAt300Dpi()
        val borderPx = if (settings.whiteBorder) {
            if (isExport) {
                borderPx300
            } else {
                val scale = canvasW.toFloat() / exportW.toFloat()
                (borderPx300 * scale).roundToInt().coerceAtLeast(4)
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

        val scaledContent = if (source.width == contentW && source.height == contentH) {
            source
        } else {
            Bitmap.createScaledBitmap(source, contentW, contentH, true)
        }

        val processedContent = try {
            applyToneAndColorPipeline(scaledContent, settings, mode, isExport)
        } finally {
            if (scaledContent !== source) {
                scaledContent.recycle()
            }
        }

        val bgColor = if (!isExport && mode == ViewMode.SIMULATION) {
            PAPER_BG_COLOR
        } else {
            Color.WHITE
        }

        val finalBitmap = if (contentW == canvasW && contentH == canvasH) {
            processedContent
        } else {
            val canvasBitmap = Bitmap.createBitmap(canvasW, canvasH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(canvasBitmap)
            canvas.drawColor(bgColor)
            val left = (canvasW - contentW) / 2f
            val top = (canvasH - contentH) / 2f
            canvas.drawBitmap(processedContent, left, top, null)
            processedContent.recycle()
            canvasBitmap
        }

        return ProcessedResult(
            bitmap = finalBitmap,
            exportWidthPx = exportW,
            exportHeightPx = exportH
        )
    }

    private fun applyToneAndColorPipeline(
        input: Bitmap,
        settings: NegativeSettings,
        mode: ViewMode,
        isExport: Boolean
    ): Bitmap {
        val w = input.width
        val h = input.height
        val count = w * h

        val pixels = IntArray(count)
        input.getPixels(pixels, 0, w, 0, 0, w, h)

        // 1. Convert to grayscale luminance using BT.709
        var lum = FloatArray(count)
        for (i in 0 until count) {
            val c = pixels[i]
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            lum[i] = (0.2126f * r + 0.7152f * g + 0.0722f * b) / 255f
        }

        // 2. Soft auto-levels (0.5% clipping at both ends)
        if (settings.autoLevels) {
            applyAutoLevels(lum)
        }

        // 3. Light 3x3 sharpening kernel for crisp film edges
        if (settings.sharpenEnabled && settings.sharpenAmount > 0.001f) {
            lum = applySharpen3x3(lum, w, h, settings.sharpenAmount)
        }

        // 4. Precompute cyanotype compensation LUT (deep shadow lift -> gamma -> contrast)
        val lut = buildCyanotypeCurveLut(
            gamma = settings.gamma.coerceIn(0.4f, 1.8f),
            contrast = settings.contrast.coerceIn(0.5f, 2.0f),
            shadowLift = settings.shadowLift.coerceIn(0f, 0.30f)
        )

        val isSimulation = !isExport && mode == ViewMode.SIMULATION
        val mirror = !isSimulation && settings.mirrorHorizontal
        val invert = settings.invert
        val maxDensity = settings.maxInkDensity.coerceIn(0.5f, 1.0f)
        val rBlock = settings.uvProfile.rBlock
        val gBlock = settings.uvProfile.gBlock
        val bBlock = settings.uvProfile.bBlock
        val lutMaxIdx = CURVE_LUT_SIZE - 1

        val outPixels = IntArray(count)
        for (y in 0 until h) {
            val rowOffset = y * w
            for (x in 0 until w) {
                val srcIdx = rowOffset + x
                val dstIdx = if (mirror) rowOffset + (w - 1 - x) else srcIdx

                val rawV = lum[srcIdx].coerceIn(0f, 1f)
                val v = lut[(rawV * lutMaxIdx).roundToInt()]

                val rOut: Int
                val gOut: Int
                val bOut: Int

                if (isSimulation) {
                    // Positive cyanotype simulation (Prussian blue on warm cotton paper)
                    if (v < 0.5f) {
                        val t = v * 2f
                        rOut = (SHADOW_R + (MID_R - SHADOW_R) * t).roundToInt()
                        gOut = (SHADOW_G + (MID_G - SHADOW_G) * t).roundToInt()
                        bOut = (SHADOW_B + (MID_B - SHADOW_B) * t).roundToInt()
                    } else {
                        val t = (v - 0.5f) * 2f
                        rOut = (MID_R + (PAPER_R - MID_R) * t).roundToInt()
                        gOut = (MID_G + (PAPER_G - MID_G) * t).roundToInt()
                        bOut = (MID_B + (PAPER_B - MID_B) * t).roundToInt()
                    }
                } else {
                    // Digital negative with UV ink blocking profile and max ink density cap
                    val ink = if (invert) {
                        v * maxDensity
                    } else {
                        (1f - v) * maxDensity
                    }
                    rOut = ((1f - ink * rBlock) * 255f).roundToInt().coerceIn(0, 255)
                    gOut = ((1f - ink * gBlock) * 255f).roundToInt().coerceIn(0, 255)
                    bOut = ((1f - ink * bBlock) * 255f).roundToInt().coerceIn(0, 255)
                }

                outPixels[dstIdx] = (0xFF shl 24) or
                    (rOut.coerceIn(0, 255) shl 16) or
                    (gOut.coerceIn(0, 255) shl 8) or
                    bOut.coerceIn(0, 255)
            }
        }

        return Bitmap.createBitmap(outPixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun applyAutoLevels(lum: FloatArray) {
        val hist = IntArray(256)
        for (v in lum) {
            val bin = (v * 255f).roundToInt().coerceIn(0, 255)
            hist[bin]++
        }

        val total = lum.size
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

        if (highBin <= lowBin + 1) return

        val low = lowBin / 255f
        val invRange = 255f / (highBin - lowBin).toFloat()
        for (i in lum.indices) {
            lum[i] = ((lum[i] - low) * invRange).coerceIn(0f, 1f)
        }
    }

    private fun applySharpen3x3(
        src: FloatArray,
        w: Int,
        h: Int,
        amount: Float
    ): FloatArray {
        if (w < 3 || h < 3) return src
        val dst = FloatArray(src.size)
        val a = amount * 0.5f
        val centerWeight = 1f + 4f * a

        // Copy top and bottom border rows unchanged
        System.arraycopy(src, 0, dst, 0, w)
        System.arraycopy(src, (h - 1) * w, dst, (h - 1) * w, w)

        for (y in 1 until h - 1) {
            val row = y * w
            dst[row] = src[row]
            dst[row + w - 1] = src[row + w - 1]
            for (x in 1 until w - 1) {
                val idx = row + x
                val value = src[idx] * centerWeight -
                    a * (src[idx - 1] + src[idx + 1] + src[idx - w] + src[idx + w])
                dst[idx] = value.coerceIn(0f, 1f)
            }
        }
        return dst
    }

    private fun buildCyanotypeCurveLut(
        gamma: Float,
        contrast: Float,
        shadowLift: Float
    ): FloatArray {
        val lut = FloatArray(CURVE_LUT_SIZE)
        val last = (CURVE_LUT_SIZE - 1).toFloat()
        for (i in 0 until CURVE_LUT_SIZE) {
            var v = i / last
            // Gentle lift only in deepest shadows to prevent plugged-up blues
            val inv = 1f - v
            v = (v + shadowLift * inv * inv * inv).coerceIn(0f, 1f)
            // Gamma compensation (0.85 brightens positive -> denser midtone negative)
            v = v.pow(gamma).coerceIn(0f, 1f)
            // Contrast curve around midtones
            v = ((v - 0.5f) * contrast + 0.5f).coerceIn(0f, 1f)
            lut[i] = v
        }
        return lut
    }
}
