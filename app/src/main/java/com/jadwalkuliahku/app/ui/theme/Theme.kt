package com.jadwalkuliahku.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class WeatherColors(
    val level0Bg: Color = WeatherLevel0Bg,
    val level0Border: Color = WeatherLevel0Border,
    val level0Text: Color = WeatherLevel0Text,
    val level1Bg: Color = WeatherLevel1Bg,
    val level1Border: Color = WeatherLevel1Border,
    val level1Text: Color = WeatherLevel1Text,
    val level2Bg: Color = WeatherLevel2Bg,
    val level2Border: Color = WeatherLevel2Border,
    val level2Text: Color = WeatherLevel2Text,
    val onlineBg: Color = ModeOnlineBg,
    val onlineBorder: Color = ModeOnlineBorder,
    val onlineText: Color = ModeOnlineText,
    val offlineBg: Color = ModeOfflineBg,
    val offlineBorder: Color = ModeOfflineBorder,
    val offlineText: Color = ModeOfflineText
)

val LightWeatherColors = WeatherColors()

val DarkWeatherColors = WeatherColors(
    level0Bg = WeatherLevel0BgDark,
    level0Border = WeatherLevel0BorderDark,
    level0Text = WeatherLevel0TextDark,
    level1Bg = WeatherLevel1BgDark,
    level1Border = WeatherLevel1BorderDark,
    level1Text = WeatherLevel1TextDark,
    level2Bg = WeatherLevel2BgDark,
    level2Border = WeatherLevel2BorderDark,
    level2Text = WeatherLevel2TextDark,
    onlineBg = ModeOnlineBgDark,
    onlineBorder = ModeOnlineBorderDark,
    onlineText = ModeOnlineTextDark,
    offlineBg = ModeOfflineBgDark,
    offlineBorder = ModeOfflineBorderDark,
    offlineText = ModeOfflineTextDark
)

val LocalWeatherColors = staticCompositionLocalOf { WeatherColors() }

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

private val LightColorScheme = lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = Color.White,
    primaryContainer = SapphireBlue,
    onPrimaryContainer = Color.White,
    secondary = TealSecondary,
    onSecondary = Color.White,
    background = SurfaceBgLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceCardLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceHighlightLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight
)

private val DarkColorScheme = darkColorScheme(
    primary = SapphireBlue,
    onPrimary = Color.White,
    primaryContainer = IndigoPrimary,
    onPrimaryContainer = Color.White,
    secondary = TealSecondary,
    onSecondary = Color.White,
    background = SurfaceBgDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceCardDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceHighlightDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark
)

@Composable
fun JadwalKuliahTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val weatherColors = if (darkTheme) DarkWeatherColors else LightWeatherColors
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(
        LocalWeatherColors provides weatherColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
