package kz.trendradar.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Light = lightColorScheme(
    primary = Color(0xFF0B5D4C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFE8DF),
    onPrimaryContainer = Color(0xFF06382E),
    secondary = Color(0xFF0B5D4C),
    secondaryContainer = Color(0xFFCFE8DF),
    onSecondaryContainer = Color(0xFF06382E),
    tertiary = Color(0xFFB4470F),
    background = Color(0xFFF5F8F6),
    onBackground = Color(0xFF15201C),
    surface = Color(0xFFF5F8F6),
    onSurface = Color(0xFF15201C),
    onSurfaceVariant = Color(0xFF53625C),
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFEAF0ED),
    surfaceContainerHigh = Color(0xFFE2EAE6),
    inverseSurface = Color(0xFF26302C),
    inverseOnSurface = Color(0xFFE2E9E5),
    inversePrimary = Color(0xFF8AD3BD),
    outline = Color(0xFF75847E),
    outlineVariant = Color(0xFFD5DEDA),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF8AD3BD),
    onPrimary = Color(0xFF00382C),
    primaryContainer = Color(0xFF1C4A3E),
    onPrimaryContainer = Color(0xFFCFE8DF),
    secondary = Color(0xFF8AD3BD),
    secondaryContainer = Color(0xFF1C4A3E),
    onSecondaryContainer = Color(0xFFCFE8DF),
    tertiary = Color(0xFFFFB68A),
    background = Color(0xFF101614),
    onBackground = Color(0xFFE2E9E5),
    surface = Color(0xFF101614),
    onSurface = Color(0xFFE2E9E5),
    onSurfaceVariant = Color(0xFFA9B7B1),
    surfaceContainerLow = Color(0xFF171F1C),
    surfaceContainer = Color(0xFF1C2522),
    surfaceContainerHigh = Color(0xFF26302C),
    inverseSurface = Color(0xFFE2E9E5),
    inverseOnSurface = Color(0xFF15201C),
    inversePrimary = Color(0xFF0B5D4C),
    outline = Color(0xFF7F8E88),
    outlineVariant = Color(0xFF35413C),
)

private val AppTypography = Typography().run {
    copy(
        headlineMedium = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
        headlineSmall = TextStyle(fontSize = 24.sp, lineHeight = 31.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = TextStyle(fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold),
        bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
        bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
    )
}

@Composable
fun TrendRadarTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, typography = AppTypography, content = content)
}
