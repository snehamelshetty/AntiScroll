package com.antiscroll.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

object AntiScrollColors {
    val Black         = Color(0xFF000000)
    val Charcoal      = Color(0xFF121212)
    val DeepCharcoal  = Color(0xFF080808)
    val SurfaceCard   = Color(0xFF1A1A1A)
    val SurfaceElev   = Color(0xFF222222)
    val RedOrange     = Color(0xFFFF4500)
    val BurntOrange   = Color(0xFFFF6B35)
    val GlowOrange    = Color(0xFFFF8C00)
    val SoftRed       = Color(0xFFCC3300)
    val White         = Color(0xFFFFFFFF)
    val OffWhite      = Color(0xFFF5F5F5)
    val GrayText      = Color(0xFF888888)
    val DimText       = Color(0xFF444444)
    val Divider       = Color(0xFF252525)
    val Success       = Color(0xFF4CAF50)

    val brandGradient get() = Brush.linearGradient(listOf(RedOrange, BurntOrange, GlowOrange))
    val darkGradient  get() = Brush.verticalGradient(listOf(DeepCharcoal, Charcoal))
}

@Immutable
data class AntiScrollColorScheme(
    val background:     Color = AntiScrollColors.Charcoal,
    val surface:        Color = AntiScrollColors.SurfaceCard,
    val surfaceElev:    Color = AntiScrollColors.SurfaceElev,
    val primary:        Color = AntiScrollColors.RedOrange,
    val primaryVariant: Color = AntiScrollColors.BurntOrange,
    val onPrimary:      Color = AntiScrollColors.White,
    val onBackground:   Color = AntiScrollColors.White,
    val onSurface:      Color = AntiScrollColors.OffWhite,
    val textSecondary:  Color = AntiScrollColors.GrayText,
    val textDim:        Color = AntiScrollColors.DimText,
    val divider:        Color = AntiScrollColors.Divider,
    val success:        Color = AntiScrollColors.Success,
)

val LocalAntiScrollColors = staticCompositionLocalOf { AntiScrollColorScheme() }

private val DarkColorScheme = darkColorScheme(
    primary             = AntiScrollColors.RedOrange,
    onPrimary           = AntiScrollColors.White,
    background          = AntiScrollColors.Charcoal,
    onBackground        = AntiScrollColors.White,
    surface             = AntiScrollColors.SurfaceCard,
    onSurface           = AntiScrollColors.OffWhite,
    surfaceVariant      = AntiScrollColors.SurfaceElev,
    onSurfaceVariant    = AntiScrollColors.GrayText,
    outline             = AntiScrollColors.Divider,
)

object AntiScrollTheme {
    val colors: AntiScrollColorScheme
        @Composable get() = LocalAntiScrollColors.current
}

@Composable
fun AntiScrollTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAntiScrollColors provides AntiScrollColorScheme()) {
        MaterialTheme(colorScheme = DarkColorScheme, content = content)
    }
}
