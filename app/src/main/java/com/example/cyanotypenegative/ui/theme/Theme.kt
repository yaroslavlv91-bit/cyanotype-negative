package com.example.cyanotypenegative.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val PrussianBlue = Color(0xFF0E3250)
val PrussianDeep = Color(0xFF092238)
val CyanotypeBlue = Color(0xFF1C608C)
val MistBlue = Color(0xFFDCE8F2)
val StudioBackground = Color(0xFFF2F5F9)
val CardSurface = Color(0xFFFFFFFF)
val SoftBlueContainer = Color(0xFFE1ECF5)
val OnSoftBlueContainer = Color(0xFF0B2942)
val DarkroomBackdrop = Color(0xFF16212C)
val HairlineBorder = Color(0xFFD2DCE6)
val DyeBoostSwatch = Color(0xFFC85A17)
val OliveSwatch = Color(0xFF4F5D24)
val AmberSwatch = Color(0xFFAD6A1A)
val NeutralInkSwatch = Color(0xFF2B2E33)
val SelectionBlue = Color(0xFF1976D2)
val SnapGuideColor = Color(0xFF26A69A)

private val CyanotypeLightColors = lightColorScheme(
    primary = PrussianBlue,
    onPrimary = Color.White,
    primaryContainer = SoftBlueContainer,
    onPrimaryContainer = OnSoftBlueContainer,
    secondary = CyanotypeBlue,
    onSecondary = Color.White,
    secondaryContainer = MistBlue,
    onSecondaryContainer = PrussianDeep,
    tertiary = DyeBoostSwatch,
    onTertiary = Color.White,
    background = StudioBackground,
    onBackground = Color(0xFF111D28),
    surface = StudioBackground,
    onSurface = Color(0xFF111D28),
    surfaceVariant = Color(0xFFE6ECF2),
    onSurfaceVariant = Color(0xFF4A5B6B),
    outline = Color(0xFFBFCBD7),
    outlineVariant = HairlineBorder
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
