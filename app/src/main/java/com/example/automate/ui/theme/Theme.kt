package com.example.automate.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = TealPrimaryLight,
    onPrimary = TealOnPrimaryLight,
    primaryContainer = TealContainerLight,
    onPrimaryContainer = TealOnContainerLight,
    secondary = SteelSecondaryLight,
    onSecondary = SteelOnSecondaryLight,
    secondaryContainer = SteelContainerLight,
    onSecondaryContainer = SteelOnContainerLight,
    tertiary = AmberTertiaryLight,
    onTertiary = AmberOnTertiaryLight,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = AmberOnTertiaryContainerLight,
    background = SurfaceLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    error = ErrorLight,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
)

private val DarkColorScheme = darkColorScheme(
    primary = TealPrimaryDark,
    onPrimary = TealOnPrimaryDark,
    primaryContainer = TealContainerDark,
    onPrimaryContainer = TealOnContainerDark,
    secondary = SteelSecondaryDark,
    onSecondary = SteelOnSecondaryDark,
    secondaryContainer = SteelContainerDark,
    onSecondaryContainer = SteelOnContainerDark,
    tertiary = AmberTertiaryDark,
    onTertiary = AmberOnTertiaryDark,
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = AmberOnTertiaryContainerDark,
    background = SurfaceDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    error = ErrorDark,
    onError = Color(0xFF690005),
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
)

/**
 * Кольори статусів, які не входять до `ColorScheme`.
 *
 * Передаються через `CompositionLocal`, тому екрани беруть колір рівня
 * серйозності з теми, а не визначають його самі. Так зелений і червоний
 * означають те саме на всіх екранах.
 */
data class StatusColors(
    val low: Color,
    val lowContainer: Color,
    val onLowContainer: Color,
    val medium: Color,
    val mediumContainer: Color,
    val onMediumContainer: Color,
    val high: Color,
    val highContainer: Color,
    val onHighContainer: Color,
    val unknown: Color,
    val unknownContainer: Color,
    val onUnknownContainer: Color,
)

private val LightStatusColors = StatusColors(
    low = SeverityLow,
    lowContainer = SeverityLowContainer,
    onLowContainer = SeverityLowOnContainer,
    medium = SeverityMedium,
    mediumContainer = SeverityMediumContainer,
    onMediumContainer = SeverityMediumOnContainer,
    high = SeverityHigh,
    highContainer = SeverityHighContainer,
    onHighContainer = SeverityHighOnContainer,
    unknown = SeverityUnknown,
    unknownContainer = SeverityUnknownContainer,
    onUnknownContainer = SeverityUnknownOnContainer,
)

private val DarkStatusColors = StatusColors(
    low = SeverityLowDark,
    lowContainer = SeverityLowContainerDark,
    onLowContainer = SeverityLowOnContainerDark,
    medium = SeverityMediumDark,
    mediumContainer = SeverityMediumContainerDark,
    onMediumContainer = SeverityMediumOnContainerDark,
    high = SeverityHighDark,
    highContainer = SeverityHighContainerDark,
    onHighContainer = SeverityHighOnContainerDark,
    unknown = SeverityUnknownDark,
    unknownContainer = SeverityUnknownContainerDark,
    onUnknownContainer = SeverityUnknownOnContainerDark,
)

val LocalStatusColors: ProvidableCompositionLocal<StatusColors> =
    staticCompositionLocalOf { LightStatusColors }

/**
 * Тема застосунку.
 *
 * Динамічного кольору Android 12+ тут немає свідомо. Кольори шпалер користувача
 * зробили б вигляд застосунку випадковим і, що важливіше, переозначили б
 * `error` та акцент, якими позначається серйозність несправності. Для
 * застосунку, де колір є частиною попередження, це неприйнятно (ADR-32).
 */
@Composable
fun AutoMateTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val statusColors = if (darkTheme) DarkStatusColors else LightStatusColors

    androidx.compose.runtime.CompositionLocalProvider(
        LocalStatusColors provides statusColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AutoMateShapes,
            content = content,
        )
    }
}
