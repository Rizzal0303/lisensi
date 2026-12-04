package com.example.ui.theme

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

@Immutable
data class LiquidGlassPalette(
    val isDark: Boolean,
    val backdropBase: Color,
    val backdropSecondary: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color,
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassSubtleFill: Color,
    val glassDockFill: Color,
    val rimBright: Color,
    val rimMid: Color,
    val rimSoft: Color,
    val innerSheen: Color,
    val activeCapsuleFill: Color,
    val fieldFill: Color,
)

private val LightGlassPalette = LiquidGlassPalette(
    isDark = false,
    backdropBase = MistBackgroundLight,
    backdropSecondary = PearlFrostLight,
    orbPrimary = EmeraldVibrant.copy(alpha = 0.24f),
    orbSecondary = CyanVibrant.copy(alpha = 0.26f),
    orbTertiary = IndigoSoft.copy(alpha = 0.20f),
    glassFillTop = GlassFillTopLight,
    glassFillBottom = GlassFillBottomLight,
    glassSubtleFill = GlassSubtleFillLight,
    glassDockFill = GlassDockFillLight,
    rimBright = GlassRimBrightLight,
    rimMid = GlassRimMidLight,
    rimSoft = GlassRimShadowLight,
    innerSheen = Color.White.copy(alpha = 0.72f),
    activeCapsuleFill = Color.White.copy(alpha = 0.90f),
    fieldFill = Color.White.copy(alpha = 0.56f),
)

private val DarkGlassPalette = LiquidGlassPalette(
    isDark = true,
    backdropBase = DeepNavy,
    backdropSecondary = MidnightAbyss,
    orbPrimary = EmeraldVibrant.copy(alpha = 0.22f),
    orbSecondary = CyanVibrant.copy(alpha = 0.20f),
    orbTertiary = IndigoSecondary.copy(alpha = 0.24f),
    glassFillTop = GlassFillTopDark,
    glassFillBottom = GlassFillBottomDark,
    glassSubtleFill = GlassSubtleFillDark,
    glassDockFill = GlassDockFillDark,
    rimBright = GlassRimBrightDark,
    rimMid = GlassRimMidDark,
    rimSoft = GlassRimShadowDark,
    innerSheen = Color.White.copy(alpha = 0.14f),
    activeCapsuleFill = Color.White.copy(alpha = 0.16f),
    fieldFill = SlateSurfaceDark.copy(alpha = 0.55f),
)

val LocalLiquidGlass = staticCompositionLocalOf { DarkGlassPalette }

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldAurora,
    onPrimary = DeepNavy,
    primaryContainer = EmeraldDarkContainer,
    onPrimaryContainer = EmeraldSoftContainer,
    secondary = IndigoSoft,
    onSecondary = DeepNavy,
    secondaryContainer = IndigoContainerDark,
    onSecondaryContainer = IndigoContainerLight,
    tertiary = CyanVibrant,
    onTertiary = DeepNavy,
    tertiaryContainer = CyanContainerDark,
    onTertiaryContainer = CyanContainerLight,
    background = DeepNavy,
    onBackground = InkPrimaryDark,
    surface = SlateSurfaceDark,
    onSurface = InkPrimaryDark,
    surfaceVariant = SlateCardDark,
    onSurfaceVariant = InkSecondaryDark,
    outline = SlateBorderDark,
    outlineVariant = SlateBorderDark.copy(alpha = 0.5f),
    error = CrimsonVibrant,
    onError = DeepNavy,
    errorContainer = CrimsonContainerDark,
    onErrorContainer = CrimsonContainerLight,
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoftContainer,
    onPrimaryContainer = EmeraldDarkContainer,
    secondary = IndigoSecondary,
    onSecondary = Color.White,
    secondaryContainer = IndigoContainerLight,
    onSecondaryContainer = IndigoContainerDark,
    tertiary = CyanTertiary,
    onTertiary = Color.White,
    tertiaryContainer = CyanContainerLight,
    onTertiaryContainer = CyanContainerDark,
    background = MistBackgroundLight,
    onBackground = InkPrimaryLight,
    surface = CrispWhite,
    onSurface = InkPrimaryLight,
    surfaceVariant = SoftSlateSurfaceLight,
    onSurfaceVariant = InkSecondaryLight,
    outline = SlateBorderLight,
    outlineVariant = SlateBorderLight.copy(alpha = 0.7f),
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonContainerLight,
    onErrorContainer = CrimsonContainerDark,
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun GoBillingKeyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val glassPalette = if (darkTheme) DarkGlassPalette else LightGlassPalette

    CompositionLocalProvider(LocalLiquidGlass provides glassPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
