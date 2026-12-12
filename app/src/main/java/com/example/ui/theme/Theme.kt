package com.example.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** GoldyLive roles Material's ColorScheme has no slot for: market trend and hero card. */
@Immutable
data class GoldSemanticColors(
    val isDark: Boolean,
    val priceUp: Color,
    val onPriceUp: Color,
    val priceUpContainer: Color,
    val onPriceUpContainer: Color,
    val priceDown: Color,
    val onPriceDown: Color,
    val priceDownContainer: Color,
    val onPriceDownContainer: Color,
    val hero: Color,
    val onHero: Color,
    val onHeroVariant: Color,
    val heroAccent: Color,
    val heroShape: Color
)

private val DarkSemantic = GoldSemanticColors(
    isDark = true,
    priceUp = GoldDark.up, onPriceUp = GoldDark.onUp,
    priceUpContainer = GoldDark.upContainer, onPriceUpContainer = GoldDark.onUpContainer,
    priceDown = GoldDark.down, onPriceDown = GoldDark.onDown,
    priceDownContainer = GoldDark.downContainer, onPriceDownContainer = GoldDark.onDownContainer,
    hero = GoldDark.hero, onHero = GoldDark.onHero, onHeroVariant = GoldDark.onHeroVariant,
    heroAccent = GoldDark.heroAccent, heroShape = GoldDark.heroShape
)

private val LightSemantic = GoldSemanticColors(
    isDark = false,
    priceUp = GoldLight.up, onPriceUp = GoldLight.onUp,
    priceUpContainer = GoldLight.upContainer, onPriceUpContainer = GoldLight.onUpContainer,
    priceDown = GoldLight.down, onPriceDown = GoldLight.onDown,
    priceDownContainer = GoldLight.downContainer, onPriceDownContainer = GoldLight.onDownContainer,
    hero = GoldLight.hero, onHero = GoldLight.onHero, onHeroVariant = GoldLight.onHeroVariant,
    heroAccent = GoldLight.heroAccent, heroShape = GoldLight.heroShape
)

val LocalGoldSemanticColors = staticCompositionLocalOf { DarkSemantic }

internal val GoldDarkColorScheme = darkColorScheme(
    primary = GoldDark.primary,
    onPrimary = GoldDark.onPrimary,
    primaryContainer = GoldDark.primaryContainer,
    onPrimaryContainer = GoldDark.onPrimaryContainer,
    inversePrimary = GoldDark.inversePrimary,
    secondary = GoldDark.secondary,
    onSecondary = GoldDark.onSecondary,
    secondaryContainer = GoldDark.secondaryContainer,
    onSecondaryContainer = GoldDark.onSecondaryContainer,
    tertiary = GoldDark.tertiary,
    onTertiary = GoldDark.onTertiary,
    tertiaryContainer = GoldDark.tertiaryContainer,
    onTertiaryContainer = GoldDark.onTertiaryContainer,
    background = GoldDark.surface,
    onBackground = GoldDark.onSurface,
    surface = GoldDark.surface,
    onSurface = GoldDark.onSurface,
    surfaceVariant = GoldDark.surfaceContainerHighest,
    onSurfaceVariant = GoldDark.onSurfaceVariant,
    surfaceTint = GoldDark.primary,
    inverseSurface = GoldDark.inverseSurface,
    inverseOnSurface = GoldDark.inverseOnSurface,
    error = GoldDark.error,
    onError = GoldDark.onError,
    errorContainer = GoldDark.errorContainer,
    onErrorContainer = GoldDark.onErrorContainer,
    outline = GoldDark.outline,
    outlineVariant = GoldDark.outlineVariant,
    scrim = GoldDark.scrim,
    surfaceBright = GoldDark.surfaceBright,
    surfaceDim = GoldDark.surfaceDim,
    surfaceContainerLowest = GoldDark.surfaceContainerLowest,
    surfaceContainerLow = GoldDark.surfaceContainerLow,
    surfaceContainer = GoldDark.surfaceContainer,
    surfaceContainerHigh = GoldDark.surfaceContainerHigh,
    surfaceContainerHighest = GoldDark.surfaceContainerHighest
)

internal val GoldLightColorScheme = lightColorScheme(
    primary = GoldLight.primary,
    onPrimary = GoldLight.onPrimary,
    primaryContainer = GoldLight.primaryContainer,
    onPrimaryContainer = GoldLight.onPrimaryContainer,
    inversePrimary = GoldLight.inversePrimary,
    secondary = GoldLight.secondary,
    onSecondary = GoldLight.onSecondary,
    secondaryContainer = GoldLight.secondaryContainer,
    onSecondaryContainer = GoldLight.onSecondaryContainer,
    tertiary = GoldLight.tertiary,
    onTertiary = GoldLight.onTertiary,
    tertiaryContainer = GoldLight.tertiaryContainer,
    onTertiaryContainer = GoldLight.onTertiaryContainer,
    background = GoldLight.surface,
    onBackground = GoldLight.onSurface,
    surface = GoldLight.surface,
    onSurface = GoldLight.onSurface,
    surfaceVariant = GoldLight.surfaceContainerHighest,
    onSurfaceVariant = GoldLight.onSurfaceVariant,
    surfaceTint = GoldLight.primary,
    inverseSurface = GoldLight.inverseSurface,
    inverseOnSurface = GoldLight.inverseOnSurface,
    error = GoldLight.error,
    onError = GoldLight.onError,
    errorContainer = GoldLight.errorContainer,
    onErrorContainer = GoldLight.onErrorContainer,
    outline = GoldLight.outline,
    outlineVariant = GoldLight.outlineVariant,
    scrim = GoldLight.scrim,
    surfaceBright = GoldLight.surfaceBright,
    surfaceDim = GoldLight.surfaceDim,
    surfaceContainerLowest = GoldLight.surfaceContainerLowest,
    surfaceContainerLow = GoldLight.surfaceContainerLow,
    surfaceContainer = GoldLight.surfaceContainer,
    surfaceContainerHigh = GoldLight.surfaceContainerHigh,
    surfaceContainerHighest = GoldLight.surfaceContainerHighest
)

/** M3 shape scale: xs 4, sm 8, md 12, lg 16, xl 28. */
private val GoldyShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

enum class GoldThemeMode(val label: String) {
    DARK("Obsidian Gold"),
    LIGHT("Ivory Gold"),
    SYSTEM("System")
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SonarDorTheme(
    themeMode: GoldThemeMode = GoldThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        GoldThemeMode.DARK -> true
        GoldThemeMode.LIGHT -> false
        GoldThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    CompositionLocalProvider(LocalGoldSemanticColors provides if (useDark) DarkSemantic else LightSemantic) {
        // Official M3 Expressive theme: expressive spring motion for every M3 component.
        MaterialExpressiveTheme(
            colorScheme = if (useDark) GoldDarkColorScheme else GoldLightColorScheme,
            motionScheme = MotionScheme.expressive(),
            typography = SonarDorTypography,
            shapes = GoldyShapes,
            content = content
        )
    }
}
