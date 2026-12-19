package com.example.cyanotypenegative.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val PrussianBlue = Color(0xFF133B5C)
val CyanotypeBlue = Color(0xFF1E5F8A)
val DeepPrussian = Color(0xFF0C2438)
val PaperWhite = Color(0xFFF6F8FA)
val SoftBlueContainer = Color(0xFFE3EEF6)
val OnSoftBlueContainer = Color(0xFF0E2F4A)
val DyeBoostSwatch = Color(0xFFC95A12)
val OliveSwatch = Color(0xFF4F5D24)
val AmberSwatch = Color(0xFFAD6A1A)
val NeutralInkSwatch = Color(0xFF2B2E33)

private val CyanotypeLightColors = lightColorScheme(
    primary = PrussianBlue,
    onPrimary = Color.White,
    primaryContainer = SoftBlueContainer,
    onPrimaryContainer = OnSoftBlueContainer,
    secondary = CyanotypeBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCEBF5),
    onSecondaryContainer = DeepPrussian,
    tertiary = DyeBoostSwatch,
    onTertiary = Color.White,
    background = PaperWhite,
    onBackground = Color(0xFF15202B),
    surface = PaperWhite,
    onSurface = Color(0xFF15202B),
    surfaceVariant = Color(0xFFE9EEF3),
    onSurfaceVariant = Color(0xFF4A5A6A),
    outline = Color(0xFFC5D1DC),
    outlineVariant = Color(0xFFDCE4EC)
)

@Composable
fun CyanotypeTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = true
                    isAppearanceLightNavigationBars = true
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = CyanotypeLightColors,
        content = content
    )
}
