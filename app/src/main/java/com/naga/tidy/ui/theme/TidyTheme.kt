package com.naga.tidy.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun c(value: Long) = Color(value)

private val DarkScheme: ColorScheme = darkColorScheme(
    primary = c(TidyPalette.CYAN),
    onPrimary = c(TidyPalette.MIDNIGHT),
    primaryContainer = Color(0xFF0E3B4A),
    onPrimaryContainer = Color(0xFFC4F4FD),
    secondary = c(TidyPalette.VIOLET),
    onSecondary = c(TidyPalette.MIDNIGHT),
    secondaryContainer = Color(0xFF2B2358),
    onSecondaryContainer = Color(0xFFE0D7FF),
    tertiary = c(TidyPalette.MINT),
    onTertiary = c(TidyPalette.MIDNIGHT),
    background = c(TidyPalette.MIDNIGHT),
    onBackground = c(TidyPalette.ICE),
    surface = c(TidyPalette.MIDNIGHT),
    onSurface = c(TidyPalette.ICE),
    surfaceVariant = c(TidyPalette.NAVY_ELEVATED),
    onSurfaceVariant = c(TidyPalette.SLATE),
    surfaceTint = c(TidyPalette.CYAN),
    surfaceContainerLowest = c(TidyPalette.MIDNIGHT),
    surfaceContainerLow = c(TidyPalette.NAVY),
    surfaceContainer = c(TidyPalette.NAVY),
    surfaceContainerHigh = c(TidyPalette.NAVY_ELEVATED),
    surfaceContainerHighest = c(TidyPalette.NAVY_HIGHEST),
    outline = c(TidyPalette.DARK_OUTLINE),
    outlineVariant = c(TidyPalette.DARK_OUTLINE_VARIANT),
    error = c(TidyPalette.CORAL),
    onError = c(TidyPalette.MIDNIGHT),
    errorContainer = Color(0xFF4A1F2A),
    onErrorContainer = Color(0xFFFFD9DE),
    inverseSurface = c(TidyPalette.ICE),
    inverseOnSurface = c(TidyPalette.MIDNIGHT),
    inversePrimary = c(TidyPalette.LIGHT_CYAN),
    scrim = Color.Black
)

private val LightScheme: ColorScheme = lightColorScheme(
    primary = c(TidyPalette.LIGHT_CYAN),
    onPrimary = c(TidyPalette.WHITE),
    primaryContainer = Color(0xFFCFF3FA),
    onPrimaryContainer = Color(0xFF00424F),
    secondary = c(TidyPalette.LIGHT_VIOLET),
    onSecondary = c(TidyPalette.WHITE),
    secondaryContainer = Color(0xFFE6DFFF),
    onSecondaryContainer = Color(0xFF2A1A73),
    tertiary = c(TidyPalette.LIGHT_SUCCESS),
    onTertiary = c(TidyPalette.WHITE),
    background = c(TidyPalette.LIGHT_BG),
    onBackground = c(TidyPalette.DEEP_NAVY),
    surface = c(TidyPalette.LIGHT_BG),
    onSurface = c(TidyPalette.DEEP_NAVY),
    surfaceVariant = c(TidyPalette.LIGHT_CONTAINER_HIGH),
    onSurfaceVariant = c(TidyPalette.LIGHT_TEXT_SECONDARY),
    surfaceTint = c(TidyPalette.LIGHT_CYAN),
    surfaceContainerLowest = c(TidyPalette.WHITE),
    surfaceContainerLow = c(TidyPalette.WHITE),
    surfaceContainer = c(TidyPalette.WHITE),
    surfaceContainerHigh = c(TidyPalette.LIGHT_CONTAINER_HIGH),
    surfaceContainerHighest = c(TidyPalette.LIGHT_CONTAINER_HIGHEST),
    outline = c(TidyPalette.LIGHT_OUTLINE),
    outlineVariant = c(TidyPalette.LIGHT_OUTLINE_VARIANT),
    error = c(TidyPalette.LIGHT_DANGER),
    onError = c(TidyPalette.WHITE),
    errorContainer = Color(0xFFFFDADF),
    onErrorContainer = Color(0xFF5C0A1B),
    inverseSurface = c(TidyPalette.DEEP_NAVY),
    inverseOnSurface = c(TidyPalette.ICE),
    inversePrimary = c(TidyPalette.CYAN),
    scrim = Color.Black
)

/** Tokens that Material 3's colour scheme has no slot for. */
@Immutable
class TidyExtras(
    val isDark: Boolean,
    /** Accent that is safe to use as text or a thin line on the theme's surfaces. */
    val accent: Color,
    val accentSecondary: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val onDanger: Color,
    /** Bright cyan to violet fill, used for selected highlights and primary actions. */
    val gradient: Brush,
    /** Text/icon colour that sits on [gradient]; dark navy passes AA across the whole ramp. */
    val onGradient: Color,
    val cardBrush: Brush,
    val cardBorder: Color,
    val glowCyan: Color,
    val glowViolet: Color,
    val shadowTint: Color,
    /** Series colours for category charts, one per [com.naga.tidy.data.Category]. */
    val chart: List<Color>
)

private val DarkExtras = TidyExtras(
    isDark = true,
    accent = c(TidyPalette.CYAN),
    accentSecondary = c(TidyPalette.VIOLET),
    success = c(TidyPalette.MINT),
    warning = c(TidyPalette.AMBER),
    danger = c(TidyPalette.CORAL),
    onDanger = c(TidyPalette.MIDNIGHT),
    gradient = Brush.horizontalGradient(listOf(c(TidyPalette.CYAN), c(TidyPalette.VIOLET))),
    onGradient = c(TidyPalette.MIDNIGHT),
    cardBrush = Brush.verticalGradient(
        listOf(Color(0xFF1A2440), c(TidyPalette.NAVY))
    ),
    cardBorder = Color(0x33FFFFFF),
    glowCyan = Color(0x2236D9F5),
    glowViolet = Color(0x229875FF),
    shadowTint = Color.Black,
    chart = listOf(
        c(TidyPalette.CYAN),
        c(TidyPalette.VIOLET),
        c(TidyPalette.MINT),
        c(TidyPalette.AMBER),
        c(TidyPalette.CORAL),
        Color(0xFF5FA8FF),
        c(TidyPalette.SLATE)
    )
)

private val LightExtras = TidyExtras(
    isDark = false,
    accent = c(TidyPalette.LIGHT_CYAN),
    accentSecondary = c(TidyPalette.LIGHT_VIOLET),
    success = c(TidyPalette.LIGHT_SUCCESS),
    warning = c(TidyPalette.LIGHT_WARNING),
    danger = c(TidyPalette.LIGHT_DANGER),
    onDanger = c(TidyPalette.WHITE),
    gradient = Brush.horizontalGradient(listOf(c(TidyPalette.CYAN), c(TidyPalette.VIOLET))),
    onGradient = c(TidyPalette.DEEP_NAVY),
    cardBrush = Brush.verticalGradient(listOf(c(TidyPalette.WHITE), c(TidyPalette.WHITE))),
    cardBorder = Color(0x1A0B1530),
    glowCyan = Color(0x2236D9F5),
    glowViolet = Color(0x179875FF),
    shadowTint = c(TidyPalette.DEEP_NAVY),
    chart = listOf(
        Color(0xFF0097B2),
        c(TidyPalette.LIGHT_VIOLET),
        Color(0xFF0A8F6A),
        Color(0xFFC77000),
        Color(0xFFD12F4B),
        Color(0xFF2F6FD6),
        Color(0xFF5F6E8C)
    )
)

val LocalTidyExtras = staticCompositionLocalOf<TidyExtras> { DarkExtras }

/** Access point for tokens that are not part of [MaterialTheme]. */
object Tidy {
    val extras: TidyExtras
        @Composable
        @ReadOnlyComposable
        get() = LocalTidyExtras.current
}

private val TidyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val Sans = FontFamily.SansSerif

private fun style(
    size: Int,
    line: Int,
    weight: FontWeight,
    tracking: Double = 0.0
) = TextStyle(
    fontFamily = Sans,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontWeight = weight,
    letterSpacing = tracking.sp
)

private val TidyTypography = Typography(
    displayLarge = style(48, 54, FontWeight.Bold, -1.0),
    displayMedium = style(40, 46, FontWeight.Bold, -0.8),
    displaySmall = style(34, 40, FontWeight.Bold, -0.6),
    headlineLarge = style(30, 36, FontWeight.Bold, -0.5),
    headlineMedium = style(26, 32, FontWeight.Bold, -0.4),
    headlineSmall = style(22, 28, FontWeight.SemiBold, -0.2),
    titleLarge = style(20, 26, FontWeight.SemiBold, -0.1),
    titleMedium = style(16, 22, FontWeight.SemiBold, 0.0),
    titleSmall = style(14, 20, FontWeight.SemiBold, 0.1),
    bodyLarge = style(16, 24, FontWeight.Normal, 0.1),
    bodyMedium = style(14, 21, FontWeight.Normal, 0.1),
    bodySmall = style(12, 17, FontWeight.Normal, 0.2),
    labelLarge = style(14, 20, FontWeight.SemiBold, 0.2),
    labelMedium = style(12, 16, FontWeight.Medium, 0.4),
    labelSmall = style(11, 16, FontWeight.Medium, 0.6)
)

@Composable
fun TidyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalTidyExtras provides (if (darkTheme) DarkExtras else LightExtras)
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = TidyTypography,
            shapes = TidyShapes,
            content = content
        )
    }
}
