package com.personal.limoplay.ui.tokens

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class CarPalette(
    val isNight: Boolean,
    val backdropBase: Color,
    val cardSurface: Color,
    val raisedSurface: Color,
    val dockSurface: Color,
    val hairline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val safeDot: Color,
    val fullDot: Color,
    val alertRed: Color,
    val onAlertRed: Color
)

val WarmLightCarPalette = CarPalette(
    isNight = false,
    backdropBase = Color(0xFFE7E2D8),
    cardSurface = Color(0xEBFAF7F2),
    raisedSurface = Color(0xFFF1ECE3),
    dockSurface = Color(0xEDF5F1EA),
    hairline = Color(0x141F1B16),
    textPrimary = Color(0xFF1F1B16),
    textSecondary = Color(0xFF5E554A),
    textMuted = Color(0xFF7B7266),
    accent = Color(0xFF15803D),
    onAccent = Color(0xFFFFFFFF),
    safeDot = Color(0xFF16A34A),
    fullDot = Color(0xFFD97706),
    alertRed = Color(0xFFDC2626),
    onAlertRed = Color(0xFFFFFFFF)
)

val GraphiteDarkCarPalette = CarPalette(
    isNight = true,
    backdropBase = Color(0xFF0E0F11),
    cardSurface = Color(0xE019191B),
    raisedSurface = Color(0xFF232325),
    dockSurface = Color(0xE8141416),
    hairline = Color(0x14EDEDED),
    textPrimary = Color(0xFFEDEDED),
    textSecondary = Color(0xFFA1A1A6),
    textMuted = Color(0xFF85858B),
    accent = Color(0xFF4CC38A),
    onAccent = Color(0xFF0E1411),
    safeDot = Color(0xFF4CC38A),
    fullDot = Color(0xFFF59E0B),
    alertRed = Color(0xFFE5484D),
    onAlertRed = Color(0xFFFFFFFF)
)

@Immutable
data class CarSpacing(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 20.dp,
    val xxl: Dp = 24.dp
)

@Immutable
data class CarRadii(
    val cardOuter: Dp = 20.dp,
    val cardPadding: Dp = 12.dp,
    val cardInner: Dp = 8.dp,
    val dockOuter: Dp = 18.dp,
    val dockPadding: Dp = 8.dp,
    val dockControl: Dp = 10.dp,
    val badge: Dp = 6.dp
)

@Immutable
data class CarTypography(
    val speedHero: TextStyle = TextStyle(
        fontSize = 36.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum"
    ),
    val title: TextStyle = TextStyle(
        fontSize = 18.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Medium
    ),
    val body: TextStyle = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    val bodyMedium: TextStyle = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium
    ),
    val meta: TextStyle = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal,
        fontFeatureSettings = "tnum"
    ),
    val plate: TextStyle = TextStyle(
        fontSize = 15.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        fontFeatureSettings = "tnum"
    )
)

@Immutable
data class LimoThemeTokens(
    val palette: CarPalette = GraphiteDarkCarPalette,
    val spacing: CarSpacing = CarSpacing(),
    val radii: CarRadii = CarRadii(),
    val type: CarTypography = CarTypography(),
    val touchTarget: Dp = 48.dp,
    val borderWidth: Dp = 1.dp
)

val CarEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

val LocalLimoTokens = staticCompositionLocalOf { LimoThemeTokens() }

@Composable
fun LimoCarTheme(
    isNight: Boolean,
    content: @Composable () -> Unit
) {
    val palette = if (isNight) GraphiteDarkCarPalette else WarmLightCarPalette
    val tokens = LimoThemeTokens(palette = palette)
    CompositionLocalProvider(LocalLimoTokens provides tokens, content = content)
}
