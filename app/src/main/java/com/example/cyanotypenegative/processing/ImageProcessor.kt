package com.example.cyanotypenegative.processing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.exifinterface.media.ExifInterface
import com.example.cyanotypenegative.model.MAX_PREVIEW_PX
import com.example.cyanotypenegative.model.MM_PER_INCH
import com.example.cyanotypenegative.model.NegativeSettings
import com.example.cyanotypenegative.model.SheetOrientation
import com.example.cyanotypenegative.model.SheetPhotoPlacement
import com.example.cyanotypenegative.model.ViewMode
import com.example.cyanotypenegative.model.borderPixelsAtDpi
import com.example.cyanotypenegative.model.computeFitDimensions
import com.example.cyanotypenegative.model.mirroredHorizontally
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.max
import kotlin.math.min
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
    val exportHeightPx: Int,
    val effectiveDpi: Int,
    val wasCappedForMemory: Boolean
)

data class ExportSlotInput(
    val file: File,
    val placement: SheetPhotoPlacement
)

data class PreviewSlotInput(
    val id: Int,
    val sourceBitmap: Bitmap,
    val origWidth: Int,
    val origHeight: Int,
    val placement: SheetPhotoPlacement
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
        val targetFile = File(context.cacheDir, "${TEMP_PREFIX}${System.nanoTime()}.img")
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

    private fun rotateBitmapIfNeeded(source: Bitmap, degrees: Int, recycleSource: Boolean): Bitmap {
        val norm = ((degrees % 360) + 360) % 360
        if (norm == 0) return source
        val matrix = Matrix().apply { postRotate(norm.toFloat()) }
        val rotated = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        if (recycleSource && rotated !== source) {
            source.recycle()
        }
        return rotated
    }

    /**
     * Renders a single processed (cropped, rotated, toned, mirrored) photo bitmap
     * at the exact destination pixel size on the preview canvas.
     * Used with caching so dragging photos on the A4 canvas runs at 60 FPS.
     */
    fun renderSingleSlotBitmap(
        source: Bitmap,
        placement: SheetPhotoPlacement,
        destW: Int,
        destH: Int,
        settings: NegativeSettings,
        mode: ViewMode,
        isExport: Boolean,
        consumeSource: Boolean
    ): Bitmap {
        val safeW = destW.coerceAtLeast(1)
        val safeH = destH.coerceAtLeast(1)
        val rotated = rotateBitmapIfNeeded(source, placement.normalizedRotation(), recycleSource = consumeSource)
        val resolved = placement.resolveOnSheet(
            sheetW = safeW,
            sheetH = safeH,
            borderPx = 0,
            srcW = rotated.width,
            srcH = rotated.height
        )

        val slotBitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(slotBitmap)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(rotated, resolved.srcCropRect, Rect(0, 0, safeW, safeH), paint)

        if (rotated !== source || consumeSource) {
            rotated.recycle()
        }

        if (mode != ViewMode.ORIGINAL || isExport) {
            processInPlaceMemorySafe(slotBitmap, settings, mode, isExport)
        }
        return slotBitmap
    }

    /**
     * Composites cached preview slot bitmaps onto an A4 preview canvas.
     * Extremely fast (< 2 ms) for smooth dragging & pinching.
     */
    fun composeA4PreviewSheet(
        slots: List<PreviewSlotInput>,
        processedSlotCache: MutableMap<String, Bitmap>,
        settings: NegativeSettings,
        orientation: SheetOrientation,
        mode: ViewMode
    ): ProcessedResult {
        val geo = orientation.exportGeometry(settings.printDpi)
        val (canvasW, canvasH) = computeFitDimensions(
            geo.widthPx,
            geo.heightPx,
            MAX_PREVIEW_PX,
            MAX_PREVIEW_PX
        )
        val scaleToCanvas = canvasW.toFloat() / geo.widthPx.toFloat()
        val exportBorderPx = borderPixelsAtDpi(settings.effectiveBorderMm, geo.effectiveDpi)
        val borderPx = if (exportBorderPx > 0) {
            (exportBorderPx * scaleToCanvas).roundToInt().coerceAtLeast(10)
        } else {
            0
        }

        val isSimulation = mode == ViewMode.SIMULATION
        val isMirrored = mode == ViewMode.NEGATIVE && settings.mirrorHorizontal
        val bgColor = if (isSimulation) PAPER_BG_COLOR else Color.WHITE

        val canvasBitmap = Bitmap.createBitmap(canvasW, canvasH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(canvasBitmap)
        canvas.drawColor(bgColor)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)

        val activeKeys = HashSet<String>()

        for (slot in slots) {
            val (rotW, rotH) = slot.placement.rotatedSourceSize(slot.origWidth, slot.origHeight)
            val resolved = slot.placement.resolveOnSheet(
                sheetW = canvasW,
                sheetH = canvasH,
                borderPx = borderPx,
                srcW = rotW,
                srcH = rotH
            )
            val drawW = resolved.destRect.width().roundToInt().coerceAtLeast(1)
            val drawH = resolved.destRect.height().roundToInt().coerceAtLeast(1)

            // Quantize key so slight drag movements reuse the exact processed bitmap without re-running filters
            val key = buildPreviewCacheKey(slot, drawW, drawH, settings, mode)
            activeKeys.add(key)

            val slotBitmap = processedSlotCache[key] ?: renderSingleSlotBitmap(
                source = slot.sourceBitmap,
                placement = slot.placement,
                destW = drawW,
                destH = drawH,
                settings = settings,
                mode = mode,
                isExport = false,
                consumeSource = false
            ).also { processedSlotCache[key] = it }

            val targetRect = if (isMirrored) {
                resolved.destRect.mirroredHorizontally(canvasW)
            } else {
                resolved.destRect
            }
            canvas.drawBitmap(slotBitmap, null, targetRect, paint)
        }

        // Trim unused cached entries so memory stays small
        if (processedSlotCache.size > activeKeys.size + 4) {
            val iterator = processedSlotCache.entries.iterator()
            while (iterator.hasNext()) {
                val entry = iterator.next()
                if (entry.key !in activeKeys) {
                    iterator.remove()
                }
            }
        }

        if (!isSimulation && mode != ViewMode.ORIGINAL && settings.addRegistrationMarks && borderPx > 0) {
            drawRegistrationMarks(
                canvas = canvas,
                canvasW = canvasW,
                canvasH = canvasH,
                borderPx = borderPx,
                effectiveDpi = geo.effectiveDpi,
                scaleToCanvas = scaleToCanvas
            )
        }

        return ProcessedResult(
            bitmap = canvasBitmap,
            exportWidthPx = geo.widthPx,
            exportHeightPx = geo.heightPx,
            effectiveDpi = geo.effectiveDpi,
            wasCappedForMemory = geo.wasCappedForMemory
        )
    }

    /**
     * Memory-safe full-resolution A4 export (600 / 720 / 1200 DPI safely capped).
     * Decodes, crops, processes, draws, and recycles each photo sequentially so peak RAM
     * stays minimal even when placing 2 high-res photos on one A4 film.
     */
    fun exportA4Sheet(
        slots: List<ExportSlotInput>,
        settings: NegativeSettings,
        orientation: SheetOrientation
    ): ProcessedResult {
        val geo = orientation.exportGeometry(settings.printDpi)
        val sheetW = geo.widthPx
        val sheetH = geo.heightPx
        val borderPx = borderPixelsAtDpi(settings.effectiveBorderMm, geo.effectiveDpi)
        val isMirrored = settings.mirrorHorizontal

        val canvasBitmap = Bitmap.createBitmap(sheetW, sheetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(canvasBitmap)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)

        try {
            for (slot in slots) {
                val bounds = readRotatedDimensions(slot.file, slot.placement.normalizedRotation())
                val resolved = slot.placement.resolveOnSheet(
                    sheetW = sheetW,
                    sheetH = sheetH,
                    borderPx = borderPx,
                    srcW = bounds.first,
                    srcH = bounds.second
                )
                val destW = resolved.destRect.width().roundToInt().coerceAtLeast(1)
                val destH = resolved.destRect.height().roundToInt().coerceAtLeast(1)

                // Decode source at resolution needed for sharp zoomed crop without blowing RAM
                val maxDecodeSide = (max(destW, destH) * slot.placement.cropZoom.coerceIn(1f, 3.5f))
                    .roundToInt()
                    .coerceIn(512, 6000)

                val decoded = decodeFromFile(slot.file, maxDecodeSide)
                val processedSlot = renderSingleSlotBitmap(
                    source = decoded.bitmap,
                    placement = slot.placement,
                    destW = destW,
                    destH = destH,
                    settings = settings,
                    mode = ViewMode.NEGATIVE,
                    isExport = true,
                    consumeSource = true
                )

                val targetRect = if (isMirrored) {
                    resolved.destRect.mirroredHorizontally(sheetW)
                } else {
                    resolved.destRect
                }
                canvas.drawBitmap(processedSlot, null, targetRect, paint)
                processedSlot.recycle()
            }

            if (settings.addRegistrationMarks && borderPx > 0) {
                drawRegistrationMarks(
                    canvas = canvas,
                    canvasW = sheetW,
                    canvasH = sheetH,
                    borderPx = borderPx,
                    effectiveDpi = geo.effectiveDpi,
                    scaleToCanvas = 1f
                )
            }
        } catch (t: Throwable) {
            canvasBitmap.recycle()
            throw t
        }

        return ProcessedResult(
            bitmap = canvasBitmap,
            exportWidthPx = sheetW,
            exportHeightPx = sheetH,
            effectiveDpi = geo.effectiveDpi,
            wasCappedForMemory = geo.wasCappedForMemory
        )
    }

    private fun readRotatedDimensions(file: File, extraRotationDegrees: Int): Pair<Int, Int> {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val rawW = bounds.outWidth.coerceAtLeast(1)
        val rawH = bounds.outHeight.coerceAtLeast(1)

        val exifOrientation = try {
            ExifInterface(file).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val exifSwaps = exifOrientation == ExifInterface.ORIENTATION_ROTATE_90 ||
            exifOrientation == ExifInterface.ORIENTATION_ROTATE_270 ||
            exifOrientation == ExifInterface.ORIENTATION_TRANSPOSE ||
            exifOrientation == ExifInterface.ORIENTATION_TRANSVERSE

        val baseW = if (exifSwaps) rawH else rawW
        val baseH = if (exifSwaps) rawW else rawH
        val normExtra = ((extraRotationDegrees % 360) + 360) % 360
        return if (normExtra == 90 || normExtra == 270) baseH to baseW else baseW to baseH
    }

    private fun buildPreviewCacheKey(
        slot: PreviewSlotInput,
        drawW: Int,
        drawH: Int,
        settings: NegativeSettings,
        mode: ViewMode
    ): String {
        val p = slot.placement
        val qZoom = (p.cropZoom * 100f).roundToInt()
        val qPanX = (p.cropPanX * 100f).roundToInt()
        val qPanY = (p.cropPanY * 100f).roundToInt()
        val qRatio = ((p.cropAspectRatio ?: 0f) * 1000f).roundToInt()
        val qGamma = (settings.gamma * 100f).roundToInt()
        val qContrast = (settings.contrast * 100f).roundToInt()
        val qShadow = (settings.shadowLift * 100f).roundToInt()
        val qSharpen = (settings.sharpenAmount * 100f).roundToInt()
        val qDensity = (settings.maxDensity * 100f).roundToInt()
        return "${slot.id}_${slot.sourceBitmap.generationId}_${drawW}x${drawH}_" +
            "${p.normalizedRotation()}_${qRatio}_${qZoom}_${qPanX}_${qPanY}_" +
            "${mode.name}_${settings.inkMode.name}_${settings.autoLevels}_" +
            "${settings.sharpenEnabled}_${qSharpen}_${qGamma}_${qContrast}_" +
            "${qShadow}_${settings.invert}_${settings.mirrorHorizontal}_${qDensity}"
    }

    /**
     * Memory-optimized in-place processor:
     * Uses a single ByteArray luminance buffer + 256-entry LUTs + sliding 3-row buffers.
     */
    private fun processInPlaceMemorySafe(
        bitmap: Bitmap,
        settings: NegativeSettings,
        mode: ViewMode,
        isExport: Boolean
    ) {
        val w = bitmap.width
        val h = bitmap.height
        val total = w * h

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
                val yVal = ((2126 * r + 7152 * g + 722 * b + 5000) / 10000).coerceIn(0, 255)
                lum[rowOffset + x] = yVal.toByte()
                hist[yVal]++
            }
        }

        val levelLut = if (settings.autoLevels) buildAutoLevelsLut(hist, total) else null
        if (levelLut != null) {
            for (i in 0 until total) {
                lum[i] = levelLut[lum[i].toInt() and 0xFF]
            }
        }

        val isSimulation = !isExport && mode == ViewMode.SIMULATION
        val colorLut = buildColorLut(settings, isSimulation)

        val sharpen = settings.sharpenEnabled && settings.sharpenAmount > 0.001f && w >= 3 && h >= 3
        val mirror = !isSimulation && settings.mirrorHorizontal
        val a = settings.sharpenAmount * 0.5f
        val centerWeight = 1f + 4f * a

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
                val density = if (invert) v * maxDensity else (1f - v) * maxDensity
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
