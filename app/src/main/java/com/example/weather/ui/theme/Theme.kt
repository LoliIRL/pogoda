package com.example.weather.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Тема приложения.
 * Своя цветовая схема + крупная типографика + скруглённые углы — этого достаточно,
 * чтобы приложение выглядело современно, не подключая сторонних дизайн-библиотек.
 */

val BluePrimary = Color(0xFF2F6FED)
val BlueDark = Color(0xFF1B4BB0)
val WarmAccent = Color(0xFFFFB020)

private val LightColors = lightColorScheme(
    primary = BluePrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE7FF),
    onPrimaryContainer = BlueDark,
    secondary = Color(0xFF4C6691),
    onSecondary = Color.White,
    background = Color(0xFFF2F6FF),
    onBackground = Color(0xFF11151C),
    surface = Color.White,
    onSurface = Color(0xFF11151C),
    surfaceVariant = Color(0xFFE7EEFB),
    onSurfaceVariant = Color(0xFF44506B),
    error = Color(0xFFB3261E),
    onError = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9DBBFF),
    onPrimary = Color(0xFF0A2E6B),
    primaryContainer = Color(0xFF1B4BB0),
    onPrimaryContainer = Color(0xFFDCE7FF),
    secondary = Color(0xFFB3C5EA),
    onSecondary = Color(0xFF152537),
    background = Color(0xFF0E1218),
    onBackground = Color(0xFFE6EAF2),
    surface = Color(0xFF161C25),
    onSurface = Color(0xFFE6EAF2),
    surfaceVariant = Color(0xFF232B38),
    onSurfaceVariant = Color(0xFFBFC8DA),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontSize = 46.sp, fontWeight = FontWeight.SemiBold),
    headlineSmall = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
)

/** Скругления: «мягкие» карточки вместо острых прямоугольников */
private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
)

@Composable
fun WeatherTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
