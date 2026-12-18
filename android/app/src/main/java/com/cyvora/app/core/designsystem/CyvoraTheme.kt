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

private val Ink = Color(0xFF10212A)
private val Night = Color(0xFF0B151D)
private val SurfaceNight = Color(0xFF111F28)
private val LightBackground = Color(0xFFF4F7F8)
private val LightSurface = Color(0xFFFFFFFF)
private val Teal = Color(0xFF2FAF96)
private val LightTeal = Color(0xFF71CDBA)
private val SoftTeal = Color(0xFFDDF4EE)
private val SafeGreen = Color(0xFF23A870)
private val WarningAmber = Color(0xFFE3A329)
private val CriticalRed = Color(0xFFD84A5B)
private val InformationalBlue = Color(0xFF4A96BE)

private val DarkColors = darkColorScheme(
    primary = LightTeal,
    onPrimary = Color(0xFF08251F),
    primaryContainer = Color(0xFF1A4B43),
    onPrimaryContainer = Color(0xFFCDEFE6),
    secondary = Color(0xFF91B8C9),
    tertiary = InformationalBlue,
    secondaryContainer = Color(0xFF263A45),
    onSecondaryContainer = Color(0xFFD6E7ED),
    background = Night,
    onBackground = Color(0xFFF2F7F7),
    surface = SurfaceNight,
    onSurface = Color(0xFFF2F7F7),
    surfaceVariant = Color(0xFF1D303B),
    onSurfaceVariant = Color(0xFFAABCC4),
    outline = Color(0xFF4A626F),
    outlineVariant = Color(0xFF2E4551),
    error = CriticalRed,
    errorContainer = Color(0xFF4A1D30),
    onErrorContainer = Color(0xFFFFD9E2),
)

private val LightColors = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    primaryContainer = SoftTeal,
    onPrimaryContainer = Color(0xFF123F35),
    secondary = Color(0xFF4F7382),
    secondaryContainer = Color(0xFFE7EFF2),
    onSecondaryContainer = Color(0xFF25414A),
    tertiary = InformationalBlue,
    background = LightBackground,
    onBackground = Ink,
    surface = LightSurface,
    onSurface = Color(0xFF17313A),
    surfaceVariant = Color(0xFFEAF1F3),
    onSurfaceVariant = Color(0xFF5E747C),
    outline = Color(0xFFB7C9CE),
    outlineVariant = Color(0xFFD8E4E7),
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
