package kz.trendradar.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kz.trendradar.app.data.Palette
import kz.trendradar.app.domain.Category

/** Әр палитраның екі негізгі түсі бар. Қалған реңктер солардан есептеледі. */
private class Seed(val light: Color, val dark: Color, val accentLight: Color, val accentDark: Color)

private val Palette.seed: Seed
    get() = when (this) {
        Palette.EMERALD -> Seed(Color(0xFF0B5D4C), Color(0xFF8AD3BD), Color(0xFFB4470F), Color(0xFFFFB68A))
        Palette.OCEAN -> Seed(Color(0xFF14549C), Color(0xFF9CCBFF), Color(0xFFA34A00), Color(0xFFFFC08A))
        Palette.VIOLET -> Seed(Color(0xFF5B3FB0), Color(0xFFCBBDFF), Color(0xFF9C3D70), Color(0xFFFFAFD6))
        Palette.SUNSET -> Seed(Color(0xFF99420C), Color(0xFFFFB68F), Color(0xFF7A5900), Color(0xFFF2C25B))
        Palette.ROSE -> Seed(Color(0xFF9E2A52), Color(0xFFFFB1C3), Color(0xFF6B4EA0), Color(0xFFD6BAFF))
    }

/** Палитра таңдағышындағы дөңгелектің түсі. */
fun Palette.preview(dark: Boolean): Color = if (dark) seed.dark else seed.light

fun appColorScheme(palette: Palette, dark: Boolean, pureBlack: Boolean): ColorScheme {
    val seed = palette.seed
    return if (dark) darkScheme(seed, pureBlack) else lightScheme(seed)
}

private fun lightScheme(seed: Seed): ColorScheme {
    val primary = seed.light
    fun tint(amount: Float) = lerp(Color.White, primary, amount)
    val container = tint(0.18f)
    val onContainer = lerp(primary, Color.Black, 0.45f)
    val background = tint(0.045f)
    val onBackground = lerp(Color(0xFF161A1C), primary, 0.08f)
    return lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = container,
        onPrimaryContainer = onContainer,
        secondary = primary,
        secondaryContainer = container,
        onSecondaryContainer = onContainer,
        tertiary = seed.accentLight,
        background = background,
        onBackground = onBackground,
        surface = background,
        onSurface = onBackground,
        onSurfaceVariant = lerp(Color(0xFF55595C), primary, 0.14f),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color.White,
        surfaceContainer = tint(0.08f),
        surfaceContainerHigh = tint(0.12f),
        surfaceContainerHighest = tint(0.16f),
        outline = lerp(Color(0xFF777B7E), primary, 0.2f),
        outlineVariant = tint(0.2f),
        inverseSurface = lerp(Color(0xFF23282A), primary, 0.12f),
        inverseOnSurface = tint(0.06f),
        inversePrimary = seed.dark,
    )
}

private fun darkScheme(seed: Seed, pureBlack: Boolean): ColorScheme {
    val primary = seed.dark
    val base = if (pureBlack) Color.Black else lerp(Color(0xFF0F1112), primary, 0.035f)
    fun lift(amount: Float) = lerp(base, lerp(Color.White, primary, 0.45f), amount)
    val container = lerp(base, primary, 0.3f)
    val onContainer = lerp(primary, Color.White, 0.55f)
    val onBackground = lerp(Color(0xFFE4E6E7), primary, 0.08f)
    return darkColorScheme(
        primary = primary,
        onPrimary = lerp(seed.light, Color.Black, 0.45f),
        primaryContainer = container,
        onPrimaryContainer = onContainer,
        secondary = primary,
        secondaryContainer = container,
        onSecondaryContainer = onContainer,
        tertiary = seed.accentDark,
        background = base,
        onBackground = onBackground,
        surface = base,
        onSurface = onBackground,
        onSurfaceVariant = lerp(Color(0xFFB0B4B6), primary, 0.14f),
        surfaceContainerLowest = base,
        surfaceContainerLow = lift(if (pureBlack) 0.14f else 0.065f),
        surfaceContainer = lift(0.08f),
        surfaceContainerHigh = lift(0.12f),
        surfaceContainerHighest = lift(0.16f),
        outline = lift(0.55f),
        outlineVariant = lift(0.22f),
        inverseSurface = onBackground,
        inverseOnSurface = base,
        inversePrimary = seed.light,
    )
}

private val LocalDarkTheme = staticCompositionLocalOf { false }

/** Бағыттың өз түсі палитрадан тәуелсіз, сондықтан ол барлық темада танылады. */
@Composable
fun Category.color(): Color {
    val dark = LocalDarkTheme.current
    return when (this) {
        Category.AI -> if (dark) Color(0xFFC3B1FF) else Color(0xFF6241C4)
        Category.STARTUP -> if (dark) Color(0xFFFFB77C) else Color(0xFFA34E00)
        Category.SECURITY -> if (dark) Color(0xFFFFA9A3) else Color(0xFFB3261E)
        Category.DEV -> if (dark) Color(0xFF93CCFF) else Color(0xFF0B63A8)
        Category.SCIENCE -> if (dark) Color(0xFF8ED8A8) else Color(0xFF1B6B3C)
        Category.OTHER -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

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
fun TrendRadarTheme(dark: Boolean, palette: Palette, pureBlack: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDarkTheme provides dark) {
        MaterialTheme(
            colorScheme = appColorScheme(palette, dark, pureBlack),
            typography = AppTypography,
            content = content,
        )
    }
}
