package com.techvisiondz.notey.ui.theme

import androidx.compose.ui.graphics.Color

/*
 * Notey 2.0 visual identity — "Sunlit Paper".
 *
 * The palette is taken from the official logo: a warm amber-to-orange
 * gradient with a crisp white page on top. Amber is the voice of the app,
 * cream paper is its body, and ink is used only where reading matters.
 *
 * Light mode is bright paper with soft sunrise light. Dark mode is a warm
 * graphite room lit by a low amber lamp, never a simple inversion.
 */

// Acclaim — brand gradient stops (also used by the launcher icon)
val SunriseGold = Color(0xFFFFC53D)
val SunriseAmber = Color(0xFFFF9A2E)
val SunriseEmber = Color(0xFFF2691C)
val SunriseCoral = Color(0xFFE2491C)

// Light — ink on cream
val Ember = Color(0xFFC2410C)
val OnEmber = Color(0xFFFFFFFF)
val ApricotMist = Color(0xFFFFE7D1)
val OnApricotMist = Color(0xFF481700)

val WarmGraphite = Color(0xFF5C5349)
val OnWarmGraphite = Color(0xFFFFFFFF)
val Linen = Color(0xFFF1E7DA)
val OnLinen = Color(0xFF241E18)

val Terracotta = Color(0xFF9A3412)
val OnTerracotta = Color(0xFFFFFFFF)
val Peach = Color(0xFFFFDBC7)
val OnPeach = Color(0xFF3D1200)

val Cream = Color(0xFFFFFBF4)
val Ink = Color(0xFF1B1712)
val Paper = Color(0xFFFFFDF9)
val Veil = Color(0xFFFAF3E9)
val VeilHigh = Color(0xFFF4ECE0)
val VeilHighest = Color(0xFFEDE3D5)
val PureWhite = Color(0xFFFFFFFF)
val WarmMuted = Color(0xFF5D5449)
val Hairline = Color(0xFFE7DDCF)
val WarmOutline = Color(0xFF9A8F81)

val LightError = Color(0xFFB3261E)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFF9DEDC)
val LightOnErrorContainer = Color(0xFF410E0B)

// Dark — amber light on graphite
val AmberGlow = Color(0xFFFFB27A)
val OnAmberGlow = Color(0xFF3D1A00)
val DeepEmber = Color(0xFF6A3210)
val OnDeepEmber = Color(0xFFFFDCC2)

val SandBright = Color(0xFFD8C6AE)
val OnSandBright = Color(0xFF392E22)
val StoneBrown = Color(0xFF4A3B2A)
val OnStoneBrown = Color(0xFFF6E7D5)

val CoralBright = Color(0xFFFFB59F)
val OnCoralBright = Color(0xFF561F0A)
val BrickDark = Color(0xFF6E2A12)
val OnBrickDark = Color(0xFFFFDBC7)

val Midnight = Color(0xFF0E0C0A)
val OnMidnight = Color(0xFFF2E9DC)
val DarkSurface = Color(0xFF141210)
val DarkCard = Color(0xFF1B1814)
val DarkVeil = Color(0xFF201C17)
val DarkVeilHigh = Color(0xFF2A251F)
val DarkVeilHighest = Color(0xFF353028)
val DarkMuted = Color(0xFFCFC4B4)
val DarkHairline = Color(0xFF38322A)
val DarkOutline = Color(0xFF9A8E7D)

val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)
val DarkErrorContainer = Color(0xFF93000A)
val DarkOnErrorContainer = Color(0xFFFFDAD6)

/** Extra brand tokens that Material 3 has no slot for. */
data class NoteyBrandPalette(
    val sunrise: List<Color>,
    val glow: Color,
    val glowWarm: Color,
    val glassFill: Color,
    val glassBorder: Color,
    val scrimGradient: List<Color>
)

val LightBrandPalette = NoteyBrandPalette(
    sunrise = listOf(SunriseGold, SunriseAmber, SunriseEmber),
    glow = Color(0x33FFB347),
    glowWarm = Color(0x26FF7A29),
    glassFill = Color(0xCCFFFFFF),
    glassBorder = Color(0x66FFFFFF),
    scrimGradient = listOf(Color(0x00FFFBF4), Cream)
)

val DarkBrandPalette = NoteyBrandPalette(
    sunrise = listOf(SunriseGold, SunriseAmber, SunriseCoral),
    glow = Color(0x33FF9A2E),
    glowWarm = Color(0x2ED88A3A),
    glassFill = Color(0xCC221E19),
    glassBorder = Color(0x33FFF1E0),
    scrimGradient = listOf(Color(0x000E0C0A), Midnight)
)
