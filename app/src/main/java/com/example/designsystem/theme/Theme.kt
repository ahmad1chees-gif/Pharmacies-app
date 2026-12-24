package com.example.designsystem.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.domain.model.MotionPreference

private val PharmaLightColorScheme = lightColorScheme(
    primary = PharmaGreenDark,
    onPrimary = PureWhite,
    primaryContainer = PharmaGreenContainer,
    onPrimaryContainer = PharmaGreenOnContainer,
    secondary = PharmaGreenLight,
    onSecondary = PureWhite,
    secondaryContainer = LightGraySurface,
    onSecondaryContainer = TextPrimaryLight,
    tertiary = InfoBlue,
    onTertiary = PureWhite,
    tertiaryContainer = InfoBlueContainer,
    onTertiaryContainer = InfoOnContainer,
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
    tertiary = DarkInfoBlue,
    onTertiary = DarkInfoContainer,
    tertiaryContainer = DarkInfoContainer,
    onTertiaryContainer = DarkInfoOnContainer,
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
    onErrorContainer = DarkCriticalOnContainer
)

val LocalPharmaColors = staticCompositionLocalOf { LightPharmaExtendedColors }
val LocalPharmaSpacing = staticCompositionLocalOf { PharmaSpacing() }
val LocalPharmaElevation = staticCompositionLocalOf { PharmaElevation() }
val LocalPharmaReducedMotion = staticCompositionLocalOf { false }

object PharmaTheme {
    val extendedColors: PharmaExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalPharmaColors.current

    val spacing: PharmaSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalPharmaSpacing.current

    val elevation: PharmaElevation
        @Composable
        @ReadOnlyComposable
        get() = LocalPharmaElevation.current

    val reducedMotion: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalPharmaReducedMotion.current

    val shapes: Shapes
        @Composable
        @ReadOnlyComposable
        get() = MaterialTheme.shapes
}

/**
 * Safely reads the device animation scale (API 24+ / API 29 compatible).
 * Returns true when system animations are disabled (scale == 0f).
 */
@Composable
fun rememberSystemReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        } catch (_: Throwable) {
            false
        }
    }
}

/**
 * Unified Premium Healthcare SaaS theme for Pharmaceutical Ecosystem.
 * Preserves brand colors (no wallpaper dynamic override), local Cairo & IBM Plex Sans Arabic fonts,
 * Arabic RTL layout direction, and reduced-motion preference across the entire Compose hierarchy.
 */
@Composable
fun PharmaceuticalEcosystemTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    motionPreference: MotionPreference = MotionPreference.AUTO,
    layoutDirection: LayoutDirection = LayoutDirection.Rtl,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) PharmaDarkColorScheme else PharmaLightColorScheme
    val extendedColors = if (darkTheme) DarkPharmaExtendedColors else LightPharmaExtendedColors
    val systemReduced = rememberSystemReducedMotion()
    val effectiveReducedMotion = when (motionPreference) {
        MotionPreference.REDUCED -> true
        MotionPreference.AUTO -> systemReduced
    }

    CompositionLocalProvider(
        LocalPharmaColors provides extendedColors,
        LocalPharmaSpacing provides PharmaSpacing(),
        LocalPharmaElevation provides PharmaElevation(),
        LocalPharmaReducedMotion provides effectiveReducedMotion,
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
