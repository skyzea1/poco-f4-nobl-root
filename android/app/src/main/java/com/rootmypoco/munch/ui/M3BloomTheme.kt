package com.rootmypoco.munch.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** M3 Bloom palette: tonal containers, expressive rounded shapes, dark and light appearances. */
data class BloomPalette(
    val dark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val ink: Color,
    val muted: Color,
    val primary: Color,
    val onPrimary: Color,
    val lavender: Color,
    val onLavender: Color,
    val pink: Color,
    val onPink: Color,
    val peach: Color,
    val onPeach: Color,
    val mint: Color,
    val onMint: Color,
    val sky: Color,
    val onSky: Color,
    val lemon: Color,
    val onLemon: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
    val outline: Color,
    val terminalBg: Color,
    val terminalInk: Color,
    val terminalMuted: Color,
    val terminalGreen: Color,
    val terminalCyan: Color,
    val terminalWarm: Color,
    val dock: Color,
    val dockInactive: Color,
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val heroText: Color,
    val heroSub: Color,
    val scrim: Color,
)

private val DarkBloom = BloomPalette(
    dark = true, background = Color(0xFF141019), surface = Color(0xFF1E1829), surfaceRaised = Color(0xFF281F38), ink = Color(0xFFF4EDFF), muted = Color(0xFFC6B8DA),
    primary = Color(0xFFD0BCFF), onPrimary = Color(0xFF281747), lavender = Color(0xFF392E56), onLavender = Color(0xFFF1E8FF), pink = Color(0xFF4E3145), onPink = Color(0xFFFFD8E4), peach = Color(0xFF51372D), onPeach = Color(0xFFFFDCC8), mint = Color(0xFF1E463D), onMint = Color(0xFFC9F7E6), sky = Color(0xFF263E5B), onSky = Color(0xFFD7EAFF), lemon = Color(0xFF4C4221), onLemon = Color(0xFFFFF0B8), success = Color(0xFF8EF0CC), warning = Color(0xFFFFD0A1), danger = Color(0xFFFFB4AB), dangerContainer = Color(0xFF4C2834), onDangerContainer = Color(0xFFFFE0E4), outline = Color(0xFF514269), terminalBg = Color(0xFF17131F), terminalInk = Color(0xFFF6EDFF), terminalMuted = Color(0xFFBCAED0), terminalGreen = Color(0xFF9FF0D1), terminalCyan = Color(0xFFA7D4FF), terminalWarm = Color(0xFFFFBE9D), dock = Color(0xFF211930), dockInactive = Color(0xFFBCAED0), heroStart = Color(0xFF3D2C63), heroMid = Color(0xFF302548), heroEnd = Color(0xFF4D3049), heroText = Color(0xFFF5ECFF), heroSub = Color(0xFFD3C4E8), scrim = Color(0xFF000000),
)

private val LightBloom = BloomPalette(
    dark = false, background = Color(0xFFFEF7FF), surface = Color(0xFFFFF8FF), surfaceRaised = Color(0xFFFFFFFF), ink = Color(0xFF231B2D), muted = Color(0xFF65566F),
    primary = Color(0xFF6845B8), onPrimary = Color(0xFFFFFFFF), lavender = Color(0xFFE9DDFF), onLavender = Color(0xFF3C2A62), pink = Color(0xFFFFD8E4), onPink = Color(0xFF5E1F3D), peach = Color(0xFFFFDCC8), onPeach = Color(0xFF6B3215), mint = Color(0xFFC9F2DF), onMint = Color(0xFF0D513E), sky = Color(0xFFD4E8FF), onSky = Color(0xFF123F70), lemon = Color(0xFFFFEB9A), onLemon = Color(0xFF514100), success = Color(0xFF0D6248), warning = Color(0xFF9A4520), danger = Color(0xFFB3261E), dangerContainer = Color(0xFFFFDAD6), onDangerContainer = Color(0xFF410002), outline = Color(0xFFD8C7F5), terminalBg = Color(0xFF2B1E3F), terminalInk = Color(0xFFF6EDFF), terminalMuted = Color(0xFFBCAED0), terminalGreen = Color(0xFF9FF0D1), terminalCyan = Color(0xFFA7D4FF), terminalWarm = Color(0xFFFFBE9D), dock = Color(0xFFFDF7FF), dockInactive = Color(0xFF65566F), heroStart = Color(0xFFE9DDFF), heroMid = Color(0xFFF3DCFF), heroEnd = Color(0xFFFFD8E4), heroText = Color(0xFF231B2D), heroSub = Color(0xFF51425E), scrim = Color(0xFF231B2D),
)

val LocalBloomPalette = staticCompositionLocalOf { DarkBloom }

object BloomTheme { val colors: BloomPalette @Composable get() = LocalBloomPalette.current }

private val BloomTypography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = 36.sp, lineHeight = 39.sp, letterSpacing = (-1.2).sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = 29.sp, lineHeight = 33.sp, letterSpacing = (-0.8).sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 23.sp, lineHeight = 28.sp, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 24.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 11.5.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 0.5.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 9.5.sp, lineHeight = 13.sp, letterSpacing = 0.6.sp),
)

private val BloomShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp), small = RoundedCornerShape(16.dp), medium = RoundedCornerShape(24.dp), large = RoundedCornerShape(32.dp), extraLarge = RoundedCornerShape(40.dp),
)

@Composable
fun RootMyPocoTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val bloom = if (darkTheme) DarkBloom else LightBloom
    val scheme = if (darkTheme) darkColorScheme(
        primary = bloom.primary, onPrimary = bloom.onPrimary, primaryContainer = bloom.lavender, onPrimaryContainer = bloom.onLavender,
        secondary = Color(0xFFFFB3D0), onSecondary = Color(0xFF4E1D34), secondaryContainer = bloom.pink, onSecondaryContainer = bloom.onPink,
        tertiary = bloom.success, onTertiary = Color(0xFF0D2B23), tertiaryContainer = bloom.mint, onTertiaryContainer = bloom.onMint,
        background = bloom.background, onBackground = bloom.ink, surface = bloom.surface, onSurface = bloom.ink, surfaceVariant = bloom.lavender, onSurfaceVariant = bloom.onLavender,
        outline = bloom.outline, error = bloom.danger, onError = Color(0xFF690005), errorContainer = bloom.dangerContainer, onErrorContainer = bloom.onDangerContainer,
    ) else lightColorScheme(
        primary = bloom.primary, onPrimary = bloom.onPrimary, primaryContainer = bloom.lavender, onPrimaryContainer = bloom.onLavender,
        secondary = Color(0xFF8D2550), onSecondary = Color.White, secondaryContainer = bloom.pink, onSecondaryContainer = bloom.onPink,
        tertiary = bloom.success, onTertiary = Color.White, tertiaryContainer = bloom.mint, onTertiaryContainer = bloom.onMint,
        background = bloom.background, onBackground = bloom.ink, surface = bloom.surface, onSurface = bloom.ink, surfaceVariant = bloom.lavender, onSurfaceVariant = bloom.onLavender,
        outline = bloom.outline, error = bloom.danger, onError = Color.White, errorContainer = bloom.dangerContainer, onErrorContainer = bloom.onDangerContainer,
    )
    androidx.compose.runtime.CompositionLocalProvider(LocalBloomPalette provides bloom) {
        MaterialTheme(colorScheme = scheme, typography = BloomTypography, shapes = BloomShapes, content = content)
    }
}
