package ru.moyashkola.regional.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.moyashkola.regional.data.model.ThemeMode

// Expressive Fallback Palette (used on Android < 12 or when Dynamic Color is toggled off)
private val ExpressiveLightColors = lightColorScheme(
    primary = Color(0xFF1D4ED8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDBE6FF),
    onPrimaryContainer = Color(0xFF001945),
    secondary = Color(0xFF0D7C66),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCBF3E7),
    onSecondaryContainer = Color(0xFF00211A),
    tertiary = Color(0xFFB45309),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE4C4),
    onTertiaryContainer = Color(0xFF341500),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF7F9FF),
    onBackground = Color(0xFF181C24),
    surface = Color(0xFFF7F9FF),
    onSurface = Color(0xFF181C24),
    surfaceVariant = Color(0xFFE0E5F4),
    onSurfaceVariant = Color(0xFF434756),
    outline = Color(0xFF737788),
    outlineVariant = Color(0xFFC4C7D8),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF0F4FC),
    surfaceContainer = Color(0xFFEAEFF9),
    surfaceContainerHigh = Color(0xFFE3E8F4),
    surfaceContainerHighest = Color(0xFFDCE2EF)
)

private val ExpressiveDarkColors = darkColorScheme(
    primary = Color(0xFFB3C7FF),
    onPrimary = Color(0xFF002D70),
    primaryContainer = Color(0xFF0B3FA0),
    onPrimaryContainer = Color(0xFFDBE6FF),
    secondary = Color(0xFF78DFC4),
    onSecondary = Color(0xFF00382C),
    secondaryContainer = Color(0xFF005141),
    onSecondaryContainer = Color(0xFFCBF3E7),
    tertiary = Color(0xFFFFBA73),
    onTertiary = Color(0xFF4D2400),
    tertiaryContainer = Color(0xFF6E3500),
    onTertiaryContainer = Color(0xFFFFE4C4),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF10131A),
    onBackground = Color(0xFFE2E6F2),
    surface = Color(0xFF10131A),
    onSurface = Color(0xFFE2E6F2),
    surfaceVariant = Color(0xFF434756),
    onSurfaceVariant = Color(0xFFC4C7D8),
    outline = Color(0xFF8E91A2),
    outlineVariant = Color(0xFF434756),
    surfaceContainerLowest = Color(0xFF0B0E14),
    surfaceContainerLow = Color(0xFF171B24),
    surfaceContainer = Color(0xFF1C202B),
    surfaceContainerHigh = Color(0xFF262B38),
    surfaceContainerHighest = Color(0xFF313645)
)

// Android 16/17 Material 3 Expressive Typography (stronger contrast & optical display hierarchy)
private val ExpressiveTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

// Generous M3 Expressive Shape Scale
private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)


/** Re-colours the scheme from one user-chosen accent (secondary / tertiary are hue-shifted). */
private fun ColorScheme.withAccent(argb: Long): ColorScheme {
    val accent = Color(argb)
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(accent.toArgb(), hsv)
    fun shifted(delta: Float): Color {
        val h = ((hsv[0] + delta) % 360f + 360f) % 360f
        return Color(android.graphics.Color.HSVToColor(floatArrayOf(h, hsv[1], hsv[2])))
    }
    fun on(c: Color) = if (c.luminance() > 0.55f) Color(0xFF101828) else Color.White
    val sec = shifted(35f)
    val ter = shifted(-35f)
    return copy(
        primary = accent, onPrimary = on(accent),
        secondary = sec, onSecondary = on(sec),
        tertiary = ter, onTertiary = on(ter)
    )
}

/**
 * Turns any base scheme (static or Material You) into a "liquid glass" scheme:
 * containers become translucent tints so the wallpaper and refraction show through,
 * while text colours are fixed for contrast over the wallpaper.
 */
private fun ColorScheme.toGlass(dark: Boolean): ColorScheme {
    val ink = if (dark) Color.White else Color(0xFF1B2A5A)
    // Panel colours from the repository's DialogContent: FAFAFA @ 60% (light) / 121212 @ 40% (dark).
    fun veil(light: Float, darkA: Float) =
        if (dark) Color(0xFF121212).copy(alpha = darkA) else Color(0xFFFAFAFA).copy(alpha = light)
    return copy(
        background = if (dark) Color(0xFF070B18) else Color(0xFFF1F6FF),
        surface = if (dark) Color(0xFF0B1020) else Color(0xFFF1F6FF),
        onBackground = if (dark) Color(0xFFEDF1FF) else Color(0xFF0F172A),
        onSurface = if (dark) Color(0xFFEDF1FF) else Color(0xFF0F172A),
        onSurfaceVariant = if (dark) Color(0xFFB7C0DB) else Color(0xFF414B66),
        surfaceVariant = ink.copy(alpha = 0.10f),
        outline = if (dark) Color(0xFF8E98B8) else Color(0xFF6A7596),
        outlineVariant = ink.copy(alpha = 0.18f),
        surfaceContainerLowest = veil(0.45f, 0.28f),
        surfaceContainerLow = veil(0.55f, 0.36f),
        surfaceContainer = veil(0.60f, 0.40f),
        surfaceContainerHigh = veil(0.66f, 0.46f),
        surfaceContainerHighest = veil(0.72f, 0.52f),
        primaryContainer = primary.copy(alpha = if (dark) 0.36f else 0.22f),
        secondaryContainer = secondary.copy(alpha = if (dark) 0.34f else 0.22f),
        tertiaryContainer = tertiary.copy(alpha = if (dark) 0.34f else 0.22f),
        errorContainer = error.copy(alpha = if (dark) 0.34f else 0.20f)
    )
}

object GradeColors {
    fun container(grade: Int, isDark: Boolean): Color = when (grade) {
        5 -> if (isDark) Color(0xFF0E4429) else Color(0xFFD6F7E2)
        4 -> if (isDark) Color(0xFF103766) else Color(0xFFDCEBFF)
        3 -> if (isDark) Color(0xFF533400) else Color(0xFFFFECC7)
        else -> if (isDark) Color(0xFF63171B) else Color(0xFFFFDCDC)
    }

    fun content(grade: Int, isDark: Boolean): Color = when (grade) {
        5 -> if (isDark) Color(0xFF6EE7A2) else Color(0xFF086B3A)
        4 -> if (isDark) Color(0xFF8CC2FF) else Color(0xFF0F4C99)
        3 -> if (isDark) Color(0xFFFFCC70) else Color(0xFF8A4B00)
        else -> if (isDark) Color(0xFFFF9898) else Color(0xFFB31B25)
    }

    fun avgColor(avg: Double, isDark: Boolean): Color = when {
        avg >= 4.5 -> content(5, isDark)
        avg >= 3.5 -> content(4, isDark)
        avg >= 2.5 -> content(3, isDark)
        else -> content(2, isDark)
    }
}

@Composable
fun MoyaShkolaTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    accentArgb: Long = 0L,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val baseScheme = when {
        accentArgb == 0L && dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> ExpressiveDarkColors
        else -> ExpressiveLightColors
    }
    val colorScheme = if (accentArgb != 0L) baseScheme.withAccent(accentArgb) else baseScheme

    MaterialTheme(
        colorScheme = colorScheme.toGlass(darkTheme),
        shapes = ExpressiveShapes,
        typography = ExpressiveTypography,
        content = content
    )
}
