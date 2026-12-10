package com.techvisiondz.notey.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/*
 * Notey 2.0 theme.
 *
 * Every surface is an explicit container tone so layered cards, sheets and
 * glass panels keep their depth in both light and dark mode. Dynamic colour
 * stays opt-in: the brand must look the same on every device.
 */
private val LightColorScheme = lightColorScheme(
    primary = Ember,
    onPrimary = OnEmber,
    primaryContainer = ApricotMist,
    onPrimaryContainer = OnApricotMist,
    secondary = WarmGraphite,
    onSecondary = OnWarmGraphite,
    secondaryContainer = Linen,
    onSecondaryContainer = OnLinen,
    tertiary = Terracotta,
    onTertiary = OnTerracotta,
    tertiaryContainer = Peach,
    onTertiaryContainer = OnPeach,
    background = Cream,
    onBackground = Ink,
    surface = Cream,
    onSurface = Ink,
    surfaceVariant = Veil,
    onSurfaceVariant = WarmMuted,
    surfaceTint = Ember,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = Paper,
    surfaceContainer = Veil,
    surfaceContainerHigh = VeilHigh,
    surfaceContainerHighest = VeilHighest,
    outline = WarmOutline,
    outlineVariant = Hairline,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    inverseSurface = Ink,
    inverseOnSurface = Cream,
    inversePrimary = AmberGlow,
    scrim = Color.Black
)

private val DarkColorScheme = darkColorScheme(
    primary = AmberGlow,
    onPrimary = OnAmberGlow,
    primaryContainer = DeepEmber,
    onPrimaryContainer = OnDeepEmber,
    secondary = SandBright,
    onSecondary = OnSandBright,
    secondaryContainer = StoneBrown,
    onSecondaryContainer = OnStoneBrown,
    tertiary = CoralBright,
    onTertiary = OnCoralBright,
    tertiaryContainer = BrickDark,
    onTertiaryContainer = OnBrickDark,
    background = Midnight,
    onBackground = OnMidnight,
    surface = DarkSurface,
    onSurface = OnMidnight,
    surfaceVariant = DarkVeil,
    onSurfaceVariant = DarkMuted,
    surfaceTint = AmberGlow,
    surfaceContainerLowest = Midnight,
    surfaceContainerLow = DarkCard,
    surfaceContainer = DarkVeil,
    surfaceContainerHigh = DarkVeilHigh,
    surfaceContainerHighest = DarkVeilHighest,
    outline = DarkOutline,
    outlineVariant = DarkHairline,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    inverseSurface = OnMidnight,
    inverseOnSurface = Midnight,
    inversePrimary = Ember,
    scrim = Color.Black
)

/** Brand tokens that Material 3 has no slot for (gradients, glow, glass). */
val LocalNoteyBrand = staticCompositionLocalOf { LightBrandPalette }

/** True when the current theme is dark; used by glass and glow components. */
val LocalNoteyDark = staticCompositionLocalOf { false }

@Composable
fun NoteyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic colour is opt-in; Notey keeps its sunrise palette by default.
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    CompositionLocalProvider(
        LocalNoteyBrand provides if (darkTheme) DarkBrandPalette else LightBrandPalette,
        LocalNoteyDark provides darkTheme
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NoteyTypography,
            shapes = NoteyShapes,
            content = content
        )
    }
}
