package com.example.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val PharmaLightColorScheme = lightColorScheme(
    primary = PharmaGreenDark,
    onPrimary = PureWhite,
    primaryContainer = PharmaGreenContainer,
    onPrimaryContainer = PharmaGreenOnContainer,
    secondary = PharmaGreenLight,
    onSecondary = PureWhite,
    secondaryContainer = LightGraySurface,
    onSecondaryContainer = TextPrimaryLight,
    tertiary = WarningOrange,
    onTertiary = PureWhite,
    tertiaryContainer = WarningOrangeContainer,
    onTertiaryContainer = WarningOnContainer,
    background = SoftGrayBackground,
    onBackground = TextPrimaryLight,
    surface = PureWhite,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightGraySurface,
    onSurfaceVariant = TextSecondaryLight,
    outline = LightGrayDivider,
    outlineVariant = LightGrayDivider,
    error = CriticalRed,
    onError = PureWhite,
    errorContainer = CriticalRedContainer,
    onErrorContainer = CriticalOnContainer
)

private val PharmaDarkColorScheme = darkColorScheme(
    primary = DarkGreenPrimary,
    onPrimary = DarkGreenOnPrimary,
    primaryContainer = DarkGreenContainer,
    onPrimaryContainer = DarkGreenOnContainer,
    secondary = DarkGreenPrimary,
    onSecondary = DarkGreenOnPrimary,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = DarkWarning,
    onTertiary = DarkWarningContainer,
    tertiaryContainer = DarkWarningContainer,
    onTertiaryContainer = DarkWarning,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkDivider,
    outlineVariant = DarkDivider,
    error = DarkCritical,
    onError = DarkCriticalContainer,
    errorContainer = DarkCriticalContainer,
    onErrorContainer = DarkCritical
)

val LocalPharmaColors = staticCompositionLocalOf { LightPharmaExtendedColors }
val LocalPharmaSpacing = staticCompositionLocalOf { PharmaSpacing() }

object PharmaTheme {
    val extendedColors: PharmaExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalPharmaColors.current

    val spacing: PharmaSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalPharmaSpacing.current
}

/**
 * Unified Design System theme for Pharmaceutical Ecosystem.
 * Intentionally enforces brand colors (no wallpaper dynamic color override) and
 * Arabic RTL layout direction across the entire Compose hierarchy.
 */
@Composable
fun PharmaceuticalEcosystemTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    layoutDirection: LayoutDirection = LayoutDirection.Rtl,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) PharmaDarkColorScheme else PharmaLightColorScheme
    val extendedColors = if (darkTheme) DarkPharmaExtendedColors else LightPharmaExtendedColors

    CompositionLocalProvider(
        LocalPharmaColors provides extendedColors,
        LocalPharmaSpacing provides PharmaSpacing(),
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PharmaTypography,
            shapes = PharmaShapes,
            content = content
        )
    }
}
