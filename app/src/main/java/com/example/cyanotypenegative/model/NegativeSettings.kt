package com.example.cyanotypenegative.model

import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

const val MM_PER_INCH = 25.4f
const val DEFAULT_BORDER_MM = 5f
const val REGISTRATION_MIN_BORDER_MM = 6f
const val MAX_PREVIEW_PX = 1280

// Safe upper bound for ARGB_8888 bitmap allocation on mobile devices (~72 MP ≈ 288 MB bitmap)
// Keeps 10x15, 13x18, A5 at 1200 DPI and A4 at 600/720 DPI at exact requested DPI,
// while safely capping A4 @ 1200 DPI (139 MP) to prevent OOM.
const val SAFE_MAX_EXPORT_PIXELS = 72_000_000L
const val MAX_ORIGINAL_FORMAT_EXPORT_PX = 7200

enum class ViewMode(val label: String) {
    NEGATIVE("Негатив"),
    SIMULATION("Симуляция"),
    ORIGINAL("Оригинал")
}

enum class PrintDpi(
    val value: Int,
    val label: String,
    val description: String
) {
    DPI_600(600, "600 DPI", "По умолчанию · универсальный"),
    DPI_720(720, "720 DPI", "Рекомендуется для Epson"),
    DPI_1200(1200, "1200 DPI", "Макс. резкость (до 13×18 / A5)");

    val pixelsPerMeter: Int
        get() = (value / 0.0254).toInt()
}

enum class InkMode(
    val label: String,
    val description: String
) {
    DYE_BOOST(
        label = "UV Dye Boost",
        description = "Максимум жёлтого/оранжевого под водные чернила"
    ),
    BW(
        label = "Ч/Б негатив",
        description = "Нейтральные чёрные чернила"
    ),
    UV_OLIVE(
        label = "UV Оливковый",
        description = "Макс. защита 365–400 нм"
    ),
    UV_AMBER(
        label = "UV Янтарный",
        description = "Тёплая жёлто-янтарная защита"
    );

    fun toPhotoPreset(): PhotoPreset = when (this) {
        DYE_BOOST -> PhotoPreset.DYE_BOOST
        BW -> PhotoPreset.BW
        UV_OLIVE -> PhotoPreset.UV_OLIVE
        UV_AMBER -> PhotoPreset.UV_AMBER
    }

    fun colorForDensity(density: Float): Int {
        val d = density.coerceIn(0f, 1f)
        val r: Int
        val g: Int
        val b: Int
        when (this) {
            DYE_BOOST -> {
                r = (255f * (1f - d * 0.65f)).roundToInt().coerceIn(0, 255)
                g = (255f * (1f - d).pow(1.9f)).roundToInt().coerceIn(0, 255)
                b = (255f * (1f - d).pow(3.8f)).roundToInt().coerceIn(0, 255)
            }
            BW -> {
                val c = ((1f - d) * 255f).roundToInt().coerceIn(0, 255)
                r = c
                g = c
                b = c
            }
            UV_OLIVE -> {
                r = ((1f - d * 0.72f) * 255f).roundToInt().coerceIn(0, 255)
                g = ((1f - d * 0.64f) * 255f).roundToInt().coerceIn(0, 255)
                b = ((1f - d * 0.98f) * 255f).roundToInt().coerceIn(0, 255)
            }
            UV_AMBER -> {
                r = ((1f - d * 0.42f) * 255f).roundToInt().coerceIn(0, 255)
                g = ((1f - d * 0.72f) * 255f).roundToInt().coerceIn(0, 255)
                b = ((1f - d * 0.98f) * 255f).roundToInt().coerceIn(0, 255)
            }
        }
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}

enum class PhotoPreset(
    val label: String,
    val shortLabel: String,
    val description: String,
    val inkMode: InkMode?,
    val renderMode: ViewMode
) {
    DYE_BOOST(
        label = "UV Dye Boost",
        shortLabel = "Dye Boost",
        description = "Максимум жёлтого/оранжевого под водные чернила",
        inkMode = InkMode.DYE_BOOST,
        renderMode = ViewMode.NEGATIVE
    ),
    BW(
        label = "Ч/Б негатив",
        shortLabel = "Ч/Б",
        description = "Нейтральные чёрные чернила",
        inkMode = InkMode.BW,
        renderMode = ViewMode.NEGATIVE
    ),
    UV_OLIVE(
        label = "UV Оливковый",
        shortLabel = "Оливковый",
        description = "Макс. защита 365–400 нм",
        inkMode = InkMode.UV_OLIVE,
        renderMode = ViewMode.NEGATIVE
    ),
    UV_AMBER(
        label = "UV Янтарный",
        shortLabel = "Янтарный",
        description = "Тёплая жёлто-янтарная защита",
        inkMode = InkMode.UV_AMBER,
        renderMode = ViewMode.NEGATIVE
    ),
    SIMULATION(
        label = "Симуляция",
        shortLabel = "Лазурь",
        description = "Позитив в оттенках берлинской лазури",
        inkMode = null,
        renderMode = ViewMode.SIMULATION
    ),
    ORIGINAL(
        label = "Оригинал",
        shortLabel = "Оригинал",
        description = "Исходное цветное фото без обработки",
        inkMode = null,
        renderMode = ViewMode.ORIGINAL
    )
}

data class ExportGeometry(
    val widthPx: Int,
    val heightPx: Int,
    val effectiveDpi: Int,
    val wasCappedForMemory: Boolean
)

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

    fun rawPixelsAtDpi(dpi: Int, isLandscape: Boolean): Pair<Int, Int>? {
        val wMm = shortWidthMm ?: return null
        val hMm = longHeightMm ?: return null
        val rawW = (wMm / MM_PER_INCH * dpi).roundToInt()
        val rawH = (hMm / MM_PER_INCH * dpi).roundToInt()
        return if (isLandscape) rawH to rawW else rawW to rawH
    }

    fun exportGeometry(dpi: PrintDpi, isLandscape: Boolean): ExportGeometry? {
        val (rawW, rawH) = rawPixelsAtDpi(dpi.value, isLandscape) ?: return null
        val totalPixels = rawW.toLong() * rawH.toLong()
        return if (totalPixels > SAFE_MAX_EXPORT_PIXELS) {
            val scale = sqrt(SAFE_MAX_EXPORT_PIXELS.toDouble() / totalPixels.toDouble())
            val safeW = (rawW * scale).roundToInt().coerceAtLeast(1)
            val safeH = (rawH * scale).roundToInt().coerceAtLeast(1)
            val safeDpi = (dpi.value * scale).roundToInt().coerceAtLeast(300)
            ExportGeometry(
                widthPx = safeW,
                heightPx = safeH,
                effectiveDpi = safeDpi,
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
        val (rawW, rawH) = rawPixelsAtDpi(dpi.value, isLandscape = false) ?: return false
        return rawW.toLong() * rawH.toLong() > SAFE_MAX_EXPORT_PIXELS
    }

    fun physicalSizeCm(widthPx: Int, heightPx: Int, dpi: Int): Pair<Float, Float> {
        if (dpi <= 0) return 0f to 0f
        val wCm = widthPx.toFloat() / dpi * 2.54f
        val hCm = heightPx.toFloat() / dpi * 2.54f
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
    val inkMode: InkMode = InkMode.DYE_BOOST,
    val whiteBorder: Boolean = false,
    val addRegistrationMarks: Boolean = true,
    val maxDensity: Float = 1.0f,
    val printDpi: PrintDpi = PrintDpi.DPI_600,
    val printFormat: PrintFormat = PrintFormat.ORIGINAL,
    val viewMode: ViewMode = ViewMode.NEGATIVE
) {
    val effectiveBorderMm: Float
        get() = when {
            addRegistrationMarks -> maxOf(if (whiteBorder) DEFAULT_BORDER_MM else 0f, REGISTRATION_MIN_BORDER_MM)
            whiteBorder -> DEFAULT_BORDER_MM
            else -> 0f
        }

    fun resetTuning(): NegativeSettings = NegativeSettings(
        printFormat = this.printFormat,
        printDpi = this.printDpi,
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
                inkMode == defaults.inkMode &&
                whiteBorder == defaults.whiteBorder &&
                addRegistrationMarks == defaults.addRegistrationMarks &&
                maxDensity == defaults.maxDensity
        }
}

fun borderPixelsAtDpi(borderMm: Float, dpi: Int): Int {
    if (borderMm <= 0f) return 0
    return (borderMm / MM_PER_INCH * dpi).roundToInt().coerceAtLeast(1)
}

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
