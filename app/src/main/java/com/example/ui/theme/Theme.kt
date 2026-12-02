package com.example.ui.theme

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
import com.example.domain.model.AppThemeMode

@Immutable
data class MidadExtendedColors(
    val canvas: Color,
    val vellum: Color,
    val recessed: Color,
    val rule: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val verified: Color,
    val verifiedSoft: Color,
    val codeBg: Color,
    val codeHeader: Color,
    val codeInk: Color,
    val codeAccent: Color,
    val errorBg: Color,
    val errorInk: Color,
    val isDark: Boolean
)

private val PaperExtendedColors = MidadExtendedColors(
    canvas = PaperCanvas,
    vellum = PaperSurface,
    recessed = PaperSurfaceVariant,
    rule = PaperRule,
    inkPrimary = PaperInkPrimary,
    inkSecondary = PaperInkSecondary,
    inkMuted = PaperInkMuted,
    accent = TerracottaPrimary,
    accentSoft = TerracottaSoft,
    onAccent = TerracottaOn,
    verified = ForestEmerald,
    verifiedSoft = ForestEmeraldSoft,
    codeBg = EspressoCodeBg,
    codeHeader = EspressoCodeHeader,
    codeInk = EspressoCodeInk,
    codeAccent = EspressoCodeAccent,
    errorBg = PaperErrorBg,
    errorInk = PaperErrorInk,
    isDark = false
)

private val InkExtendedColors = MidadExtendedColors(
    canvas = InkCanvas,
    vellum = InkSurface,
    recessed = InkSurfaceVariant,
    rule = InkRule,
    inkPrimary = InkTextPrimary,
    inkSecondary = InkTextSecondary,
    inkMuted = InkTextMuted,
    accent = TerracottaEmber,
    accentSoft = TerracottaEmberSoft,
    onAccent = TerracottaEmberOn,
    verified = SageEmerald,
    verifiedSoft = SageEmeraldSoft,
    codeBg = InkCodeBg,
    codeHeader = InkCodeHeader,
    codeInk = EspressoCodeInk,
    codeAccent = EspressoCodeAccent,
    errorBg = InkErrorBg,
    errorInk = InkErrorInk,
    isDark = true
)

val LocalMidadColors = staticCompositionLocalOf { PaperExtendedColors }

private val PaperColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = TerracottaOn,
    primaryContainer = TerracottaSoft,
    onPrimaryContainer = PaperInkPrimary,
    secondary = ForestEmerald,
    onSecondary = Color.White,
    secondaryContainer = ForestEmeraldSoft,
    onSecondaryContainer = ForestEmerald,
    background = PaperCanvas,
    onBackground = PaperInkPrimary,
    surface = PaperSurface,
    onSurface = PaperInkPrimary,
    surfaceVariant = PaperSurfaceVariant,
    onSurfaceVariant = PaperInkSecondary,
    outline = PaperRule,
    outlineVariant = PaperRule,
    error = PaperErrorInk,
    errorContainer = PaperErrorBg,
    onErrorContainer = PaperErrorInk
)

private val InkColorScheme = darkColorScheme(
    primary = TerracottaEmber,
    onPrimary = TerracottaEmberOn,
    primaryContainer = TerracottaEmberSoft,
    onPrimaryContainer = InkTextPrimary,
    secondary = SageEmerald,
    onSecondary = InkCanvas,
    secondaryContainer = SageEmeraldSoft,
    onSecondaryContainer = SageEmerald,
    background = InkCanvas,
    onBackground = InkTextPrimary,
    surface = InkSurface,
    onSurface = InkTextPrimary,
    surfaceVariant = InkSurfaceVariant,
    onSurfaceVariant = InkTextSecondary,
    outline = InkRule,
    outlineVariant = InkRule,
    error = InkErrorInk,
    errorContainer = InkErrorBg,
    onErrorContainer = InkErrorInk
)

private val MidadShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

object MidadTheme {
    val colors: MidadExtendedColors
        @Composable get() = LocalMidadColors.current
}

@Composable
fun MidadAppTheme(
    themeMode: AppThemeMode = AppThemeMode.PAPER,
    content: @Composable () -> Unit
) {
    val isDark = themeMode == AppThemeMode.INK
    val extended = if (isDark) InkExtendedColors else PaperExtendedColors
    val colorScheme = if (isDark) InkColorScheme else PaperColorScheme

    CompositionLocalProvider(LocalMidadColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MidadTypography,
            shapes = MidadShapes,
            content = content
        )
    }
}
