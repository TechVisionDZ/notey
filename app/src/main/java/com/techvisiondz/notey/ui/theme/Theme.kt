package com.techvisiondz.notey.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/*
 * Branded schemes with explicit surface-container tones. Dynamic colour is
 * available as an opt-in for integrators, but Notey ships with its own
 * identity so the app feels the same on every device.
 */
private val LightColorScheme = lightColorScheme(
    primary = Evergreen,
    onPrimary = OnEvergreen,
    primaryContainer = Mint,
    onPrimaryContainer = OnMint,
    secondary = Bronze,
    onSecondary = OnBronze,
    secondaryContainer = Sand,
    onSecondaryContainer = OnSand,
    tertiary = Terracotta,
    onTertiary = OnTerracotta,
    tertiaryContainer = Clay,
    onTertiaryContainer = OnClay,
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = Parchment,
    onSurfaceVariant = WarmMuted,
    surfaceTint = Evergreen,
    surfaceContainerLowest = PaperWhite,
    surfaceContainerLow = CardPaper,
    surfaceContainer = Parchment,
    surfaceContainerHigh = ParchmentHigh,
    surfaceContainerHighest = ParchmentHighest,
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    inverseSurface = Ink,
    inverseOnSurface = Paper,
    inversePrimary = MintBright,
    scrim = androidx.compose.ui.graphics.Color.Black
)

private val DarkColorScheme = darkColorScheme(
    primary = MintBright,
    onPrimary = OnMintBright,
    primaryContainer = DeepPine,
    onPrimaryContainer = OnDeepPine,
    secondary = SandBright,
    onSecondary = OnSandBright,
    secondaryContainer = BronzeDark,
    onSecondaryContainer = OnBronzeDark,
    tertiary = ClayBright,
    onTertiary = OnClayBright,
    tertiaryContainer = TerracottaDark,
    onTertiaryContainer = OnTerracottaDark,
    background = Charcoal,
    onBackground = OnCharcoal,
    surface = DarkSurface,
    onSurface = OnCharcoal,
    surfaceVariant = DarkParchment,
    onSurfaceVariant = DarkMuted,
    surfaceTint = MintBright,
    surfaceContainerLowest = Charcoal,
    surfaceContainerLow = DarkCard,
    surfaceContainer = DarkParchment,
    surfaceContainerHigh = DarkParchmentHigh,
    surfaceContainerHighest = DarkParchmentHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    inverseSurface = OnCharcoal,
    inverseOnSurface = Charcoal,
    inversePrimary = Evergreen,
    scrim = androidx.compose.ui.graphics.Color.Black
)

@Composable
fun NoteyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic colour is opt-in; Notey keeps its brand palette by default.
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NoteyTypography,
        shapes = NoteyShapes,
        content = content
    )
}
