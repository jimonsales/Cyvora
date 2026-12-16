package com.cyvora.app.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF10051F)
private val Night = Color(0xFF10051F)
private val SurfaceNight = Color(0xFF211044)
private val LightBackground = Color(0xFFF7F4FC)
private val LightSurface = Color(0xFFFFFFFF)
private val Violet = Color(0xFF8B5CF6)
private val LightViolet = Color(0xFFA78BFA)
private val SoftViolet = Color(0xFFEDE5FF)
private val SafeGreen = Color(0xFF22C55E)
private val WarningAmber = Color(0xFFF59E0B)
private val CriticalRed = Color(0xFFEF4444)
private val InformationalBlue = Color(0xFF60A5FA)

private val DarkColors = darkColorScheme(
    primary = Violet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF38205E),
    onPrimaryContainer = Color(0xFFE9DDFF),
    secondary = LightViolet,
    tertiary = InformationalBlue,
    secondaryContainer = Color(0xFF30204B),
    onSecondaryContainer = Color(0xFFE6D9FF),
    background = Night,
    onBackground = Color(0xFFF9F7FF),
    surface = SurfaceNight,
    onSurface = Color(0xFFF9F7FF),
    surfaceVariant = Color(0xFF2A1B40),
    onSurfaceVariant = Color(0xFFB8AFCB),
    outline = Color(0xFF57486C),
    outlineVariant = Color(0xFF3B2A53),
    error = CriticalRed,
    errorContainer = Color(0xFF4A1D30),
    onErrorContainer = Color(0xFFFFD9E2),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF6D3BD1),
    onPrimary = Color.White,
    primaryContainer = SoftViolet,
    onPrimaryContainer = Color(0xFF381A70),
    secondary = Color(0xFF66558A),
    secondaryContainer = Color(0xFFF0EAF9),
    onSecondaryContainer = Color(0xFF382B50),
    tertiary = InformationalBlue,
    background = LightBackground,
    onBackground = Ink,
    surface = LightSurface,
    onSurface = Color(0xFF20152F),
    surfaceVariant = Color(0xFFF0EBF6),
    onSurfaceVariant = Color(0xFF62576F),
    outline = Color(0xFFD4C9E2),
    outlineVariant = Color(0xFFE7E0EF),
    error = Color(0xFFB4234D),
    errorContainer = Color(0xFFFFE4EC),
    onErrorContainer = Color(0xFF6E1833),
)

object CyvoraColors {
    val safe = SafeGreen
    val warning = WarningAmber
    val critical = CriticalRed
    val informational = InformationalBlue
}

private val CyvoraTypography = Typography().let { base ->
    base.copy(
        headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

private val CyvoraShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
)

@Composable
fun CyvoraTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = CyvoraTypography,
        shapes = CyvoraShapes,
        content = content,
    )
}
