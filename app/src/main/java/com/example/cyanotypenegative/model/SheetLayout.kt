package com.example.cyanotypenegative.model

import android.graphics.Rect
import android.graphics.RectF
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class SheetOrientation(
    val label: String,
    val shortLabel: String,
    val widthMm: Float,
    val heightMm: Float
) {
    PORTRAIT("Книжная A4", "A4 ↕", 210f, 297f),
    LANDSCAPE("Альбомная A4", "A4 ↔", 297f, 210f);

    val aspectRatio: Float
        get() = widthMm / heightMm

    fun exportGeometry(dpi: PrintDpi): ExportGeometry {
        val rawW = (widthMm / MM_PER_INCH * dpi.value).roundToInt()
        val rawH = (heightMm / MM_PER_INCH * dpi.value).roundToInt()
        val total = rawW.toLong() * rawH.toLong()
        return if (total > SAFE_MAX_EXPORT_PIXELS) {
            val scale = sqrt(SAFE_MAX_EXPORT_PIXELS.toDouble() / total.toDouble())
            ExportGeometry(
                widthPx = (rawW * scale).roundToInt().coerceAtLeast(1),
                heightPx = (rawH * scale).roundToInt().coerceAtLeast(1),
                effectiveDpi = (dpi.value * scale).roundToInt().coerceAtLeast(300),
                wasCappedForMemory = true
            )
        } else {
            ExportGeometry(
                widthPx = rawW,
                heightPx = rawH,
                effectiveDpi = dpi.value,
                wasCappedForMemory = false
            )
        }
    }

    fun willExceedMemoryLimit(dpi: PrintDpi): Boolean {
        val rawW = (widthMm / MM_PER_INCH * dpi.value).roundToInt()
        val rawH = (heightMm / MM_PER_INCH * dpi.value).roundToInt()
        return rawW.toLong() * rawH.toLong() > SAFE_MAX_EXPORT_PIXELS
    }
}

enum class EditTool(val label: String) {
    POSITION("Положение"),
    CROP("Кадрирование")
}

enum class CropAspectPreset(
    val label: String,
    val ratio: Float?
) {
    FREE("Исходное", null),
    PHOTO_10X15("10×15", 10f / 15f),
    PHOTO_13X18("13×18", 13f / 18f),
    RATIO_4X5("4:5", 4f / 5f),
    SQUARE("1:1", 1f),
    RATIO_3X2("3:2", 3f / 2f),
    RATIO_16X9("16:9", 16f / 9f)
}

/**
 * Resolution-independent placement & crop parameters for a photo placed on an A4 sheet.
 */
data class SheetPhotoPlacement(
    val centerX: Float = 0.5f,
    val centerY: Float = 0.5f,
    val frameWidthFraction: Float = 0.88f,
    val cropAspectRatio: Float? = null,
    val rotationDegrees: Int = 0,
    val cropZoom: Float = 1f,
    val cropPanX: Float = 0f,
    val cropPanY: Float = 0f
) {
    fun normalizedRotation(): Int = ((rotationDegrees % 360) + 360) % 360

    fun rotatedSourceSize(origW: Int, origH: Int): Pair<Int, Int> {
        val rot = normalizedRotation()
        return if (rot == 90 || rot == 270) origH to origW else origW to origH
    }

    fun resolveOnSheet(
        sheetW: Int,
        sheetH: Int,
        borderPx: Int,
        srcW: Int,
        srcH: Int
    ): ResolvedPlacement {
        val safeLeft = borderPx.toFloat()
        val safeTop = borderPx.toFloat()
        val safeRight = (sheetW - borderPx).toFloat().coerceAtLeast(safeLeft + 1f)
        val safeBottom = (sheetH - borderPx).toFloat().coerceAtLeast(safeTop + 1f)
        val safeW = safeRight - safeLeft
        val safeH = safeBottom - safeTop

        val srcAspect = (srcW.toFloat() / srcH.toFloat().coerceAtLeast(1f)).coerceIn(0.1f, 10f)
        val frameAspect = (cropAspectRatio ?: srcAspect).coerceIn(0.15f, 6.5f)

        var frameW = (frameWidthFraction.coerceIn(0.15f, 1.0f) * sheetW).coerceAtLeast(16f)
        var frameH = frameW / frameAspect

        // Keep frame strictly inside the A4 printable area preserving aspect ratio
        if (frameW > safeW || frameH > safeH) {
            val fitScale = min(safeW / frameW, safeH / frameH)
            frameW *= fitScale
            frameH *= fitScale
        }

        val halfW = frameW * 0.5f
        val halfH = frameH * 0.5f

        val minCx = safeLeft + halfW
        val maxCx = (safeRight - halfW).coerceAtLeast(minCx)
        val minCy = safeTop + halfH
        val maxCy = (safeBottom - halfH).coerceAtLeast(minCy)

        val cx = (centerX * sheetW).coerceIn(minCx, maxCx)
        val cy = (centerY * sheetH).coerceIn(minCy, maxCy)

        val destRect = RectF(cx - halfW, cy - halfH, cx + halfW, cy + halfH)

        // Compute source crop rect inside the rotated source image
        val baseCropW: Float
        val baseCropH: Float
        if (srcAspect > frameAspect) {
            baseCropH = srcH.toFloat()
            baseCropW = baseCropH * frameAspect
        } else {
            baseCropW = srcW.toFloat()
            baseCropH = baseCropW / frameAspect
        }

        val zoom = cropZoom.coerceIn(1f, 4f)
        val cropW = (baseCropW / zoom).coerceIn(1f, srcW.toFloat())
        val cropH = (baseCropH / zoom).coerceIn(1f, srcH.toFloat())

        val maxShiftX = (srcW - cropW) * 0.5f
        val maxShiftY = (srcH - cropH) * 0.5f

        val cropCenterX = srcW * 0.5f + cropPanX.coerceIn(-1f, 1f) * maxShiftX
        val cropCenterY = srcH * 0.5f + cropPanY.coerceIn(-1f, 1f) * maxShiftY

        val srcLeft = (cropCenterX - cropW * 0.5f).roundToInt().coerceIn(0, (srcW - 1).coerceAtLeast(0))
        val srcTop = (cropCenterY - cropH * 0.5f).roundToInt().coerceIn(0, (srcH - 1).coerceAtLeast(0))
        val srcRight = (cropCenterX + cropW * 0.5f).roundToInt().coerceIn(srcLeft + 1, srcW.coerceAtLeast(1))
        val srcBottom = (cropCenterY + cropH * 0.5f).roundToInt().coerceIn(srcTop + 1, srcH.coerceAtLeast(1))

        return ResolvedPlacement(
            destRect = destRect,
            srcCropRect = Rect(srcLeft, srcTop, srcRight, srcBottom),
            clampedCenterX = cx / sheetW.toFloat(),
            clampedCenterY = cy / sheetH.toFloat()
        )
    }

    fun physicalSizeCm(
        sheetOrientation: SheetOrientation,
        effectiveBorderMm: Float,
        srcW: Int,
        srcH: Int
    ): Pair<Float, Float> {
        val pxPerMm = 10f
        val sheetW = (sheetOrientation.widthMm * pxPerMm).roundToInt()
        val sheetH = (sheetOrientation.heightMm * pxPerMm).roundToInt()
        val borderPx = (effectiveBorderMm * pxPerMm).roundToInt()
        val resolved = resolveOnSheet(sheetW, sheetH, borderPx, srcW, srcH)
        val wCm = resolved.destRect.width() / pxPerMm / 10f
        val hCm = resolved.destRect.height() / pxPerMm / 10f
        return wCm to hCm
    }

    companion object {
        fun singleCentered(): SheetPhotoPlacement = SheetPhotoPlacement(
            centerX = 0.5f,
            centerY = 0.5f,
            frameWidthFraction = 0.88f
        )

        fun twoStackedPair(orientation: SheetOrientation): Pair<SheetPhotoPlacement, SheetPhotoPlacement> {
            val widthFrac = if (orientation == SheetOrientation.PORTRAIT) 0.84f else 0.44f
            return if (orientation == SheetOrientation.PORTRAIT) {
                SheetPhotoPlacement(centerX = 0.5f, centerY = 0.275f, frameWidthFraction = widthFrac) to
                    SheetPhotoPlacement(centerX = 0.5f, centerY = 0.725f, frameWidthFraction = widthFrac)
            } else {
                SheetPhotoPlacement(centerX = 0.275f, centerY = 0.5f, frameWidthFraction = widthFrac) to
                    SheetPhotoPlacement(centerX = 0.725f, centerY = 0.5f, frameWidthFraction = widthFrac)
            }
        }

        fun twoTopBottomPair(): Pair<SheetPhotoPlacement, SheetPhotoPlacement> =
            SheetPhotoPlacement(centerX = 0.5f, centerY = 0.275f, frameWidthFraction = 0.84f) to
                SheetPhotoPlacement(centerX = 0.5f, centerY = 0.725f, frameWidthFraction = 0.84f)

        fun twoSideBySidePair(): Pair<SheetPhotoPlacement, SheetPhotoPlacement> =
            SheetPhotoPlacement(centerX = 0.275f, centerY = 0.5f, frameWidthFraction = 0.43f) to
                SheetPhotoPlacement(centerX = 0.725f, centerY = 0.5f, frameWidthFraction = 0.43f)
    }
}

data class ResolvedPlacement(
    val destRect: RectF,
    val srcCropRect: Rect,
    val clampedCenterX: Float,
    val clampedCenterY: Float
)

fun RectF.mirroredHorizontally(sheetWidth: Int): RectF = RectF(
    sheetWidth - right,
    top,
    sheetWidth - left,
    bottom
)
