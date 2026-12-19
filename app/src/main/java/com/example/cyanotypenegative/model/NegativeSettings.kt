package com.example.cyanotypenegative.model

import kotlin.math.min
import kotlin.math.roundToInt

const val TARGET_DPI = 300
const val PIXELS_PER_METER_300_DPI = 11811 // 300 / 0.0254 = 11811.0236
const val MM_PER_INCH = 25.4f
const val BORDER_MM = 5f
const val MAX_PREVIEW_PX = 1280
const val MAX_EXPORT_PX = 4096

enum class ViewMode(val label: String) {
    NEGATIVE("Негатив"),
    SIMULATION("Симуляция"),
    ORIGINAL("Оригинал")
}

enum class UvInkProfile(
    val label: String,
    val description: String,
    val rBlock: Float,
    val gBlock: Float,
    val bBlock: Float
) {
    BW(
        label = "Ч/Б",
        description = "Нейтральные чёрные чернила",
        rBlock = 1.00f,
        gBlock = 1.00f,
        bBlock = 1.00f
    ),
    UV_OLIVE(
        label = "UV Оливковый",
        description = "Макс. защита 365–400 нм",
        rBlock = 0.72f,
        gBlock = 0.64f,
        bBlock = 0.98f
    ),
    UV_AMBER(
        label = "UV Янтарный",
        description = "Тёплая жёлто-янтарная защита",
        rBlock = 0.42f,
        gBlock = 0.72f,
        bBlock = 0.98f
    )
}

enum class PrintFormat(
    val label: String,
    val shortWidthMm: Float?,
    val longHeightMm: Float?
) {
    ORIGINAL("Исходный", null, null),
    PHOTO_10X15("10×15 см", 100f, 150f),
    PHOTO_13X18("13×18 см", 130f, 180f),
    A5("A5", 148f, 210f),
    A4("A4", 210f, 297f);

    fun targetPixelsAt300Dpi(isLandscape: Boolean): Pair<Int, Int>? {
        val wMm = shortWidthMm ?: return null
        val hMm = longHeightMm ?: return null
        val rawW = (wMm / MM_PER_INCH * TARGET_DPI).roundToInt()
        val rawH = (hMm / MM_PER_INCH * TARGET_DPI).roundToInt()
        val (orientedW, orientedH) = if (isLandscape) rawH to rawW else rawW to rawH
        val maxSide = maxOf(orientedW, orientedH)
        return if (maxSide > MAX_EXPORT_PX) {
            val scale = MAX_EXPORT_PX.toFloat() / maxSide.toFloat()
            (orientedW * scale).roundToInt() to (orientedH * scale).roundToInt()
        } else {
            orientedW to orientedH
        }
    }

    fun physicalSizeCm(widthPx: Int, heightPx: Int): Pair<Float, Float> {
        val wCm = widthPx.toFloat() / TARGET_DPI * 2.54f
        val hCm = heightPx.toFloat() / TARGET_DPI * 2.54f
        return wCm to hCm
    }
}

data class NegativeSettings(
    val autoLevels: Boolean = true,
    val sharpenEnabled: Boolean = true,
    val sharpenAmount: Float = 0.35f,
    val gamma: Float = 0.85f,
    val contrast: Float = 1.12f,
    val shadowLift: Float = 0.04f,
    val invert: Boolean = true,
    val mirrorHorizontal: Boolean = true,
    val uvProfile: UvInkProfile = UvInkProfile.UV_OLIVE,
    val whiteBorder: Boolean = false,
    val maxInkDensity: Float = 0.96f,
    val printFormat: PrintFormat = PrintFormat.ORIGINAL,
    val viewMode: ViewMode = ViewMode.NEGATIVE
) {
    fun resetTuning(): NegativeSettings = NegativeSettings(
        printFormat = this.printFormat,
        viewMode = this.viewMode
    )

    val isDefaultTuning: Boolean
        get() {
            val defaults = NegativeSettings()
            return autoLevels == defaults.autoLevels &&
                sharpenEnabled == defaults.sharpenEnabled &&
                sharpenAmount == defaults.sharpenAmount &&
                gamma == defaults.gamma &&
                contrast == defaults.contrast &&
                shadowLift == defaults.shadowLift &&
                invert == defaults.invert &&
                mirrorHorizontal == defaults.mirrorHorizontal &&
                uvProfile == defaults.uvProfile &&
                whiteBorder == defaults.whiteBorder &&
                maxInkDensity == defaults.maxInkDensity
        }
}

fun borderPixelsAt300Dpi(): Int = (BORDER_MM / MM_PER_INCH * TARGET_DPI).roundToInt()

fun computeFitDimensions(
    srcW: Int,
    srcH: Int,
    maxW: Int,
    maxH: Int
): Pair<Int, Int> {
    if (srcW <= 0 || srcH <= 0 || maxW <= 0 || maxH <= 0) return 1 to 1
    val scale = min(maxW.toFloat() / srcW.toFloat(), maxH.toFloat() / srcH.toFloat())
    return (srcW * scale).roundToInt().coerceAtLeast(1) to
        (srcH * scale).roundToInt().coerceAtLeast(1)
}
