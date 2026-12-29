package com.example.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// --- Premium Healthcare SaaS Brand Palette ---
// Deep clinical emerald used with restraint for primary actions, active navigation, and key highlights.
val PharmaGreenDark = Color(0xFF0B5D42)          // Primary Brand Emerald
val PharmaGreenDarkDeep = Color(0xFF084430)      // Pressed / Deep Emphasis Emerald
val PharmaGreenLight = Color(0xFF1E7E5F)         // Secondary Emerald Accent
val PharmaGreenContainer = Color(0xFFE6F4EE)     // Soft Mint Active Surface
val PharmaGreenOnContainer = Color(0xFF083A29)

// --- Neutral Cool-Gray Surfaces (Eye-comfort SaaS Hierarchy) ---
val PureWhite = Color(0xFFFFFFFF)                // Elevated Card & Sheet Surface
val SoftGrayBackground = Color(0xFFF3F6F5)       // Page Canvas (calm cool-tinted neutral)
val LightGraySurface = Color(0xFFECF1EF)         // Sunken / Subtle Input & Header Surface
val LightSurfaceHover = Color(0xFFE4ECE9)        // Hover / Subtle Pressed Surface
val LightGrayDivider = Color(0xFFDDE5E2)         // Crisp Hairline Border & Divider
val TextPrimaryLight = Color(0xFF111C18)         // High-contrast Primary Ink
val TextSecondaryLight = Color(0xFF4F605A)       // Muted Secondary Ink (WCAG AA compliant)
val TextTertiaryLight = Color(0xFF6F807A)        // Hints & Tertiary Labels

// --- Semantic Status Palette (4 Distinct Hues: Success, Info, Warning, Critical) ---
val SuccessGreen = Color(0xFF0E7A53)
val SuccessGreenContainer = Color(0xFFE6F5EE)
val SuccessOnContainer = Color(0xFF084730)

val InfoBlue = Color(0xFF1B6CA8)                 // Distinct Steel Blue for Info & Metadata
val InfoBlueContainer = Color(0xFFEAF3FB)
val InfoOnContainer = Color(0xFF0E3F66)

val WarningOrange = Color(0xFFB86207)            // Calibrated Clinical Amber
val WarningOrangeContainer = Color(0xFFFEF4E2)
val WarningOnContainer = Color(0xFF6E3504)

val CriticalRed = Color(0xFFB92B2B)              // Crisp Clinical Crimson
val CriticalRedContainer = Color(0xFFFCECEC)
val CriticalOnContainer = Color(0xFF6E1616)

// --- Dark Theme Tokens (Refined Clinical Emerald Slate) ---
val DarkBackground = Color(0xFF0C1211)
val DarkSurface = Color(0xFF131B19)
val DarkSurfaceVariant = Color(0xFF1A2522)
val DarkSurfaceHover = Color(0xFF212F2B)
val DarkDivider = Color(0xFF263530)
val DarkGreenPrimary = Color(0xFF5BC999)
val DarkGreenOnPrimary = Color(0xFF052B1B)
val DarkGreenContainer = Color(0xFF123F2D)
val DarkGreenOnContainer = Color(0xFFCCF2E0)
val DarkTextPrimary = Color(0xFFE8F0ED)
val DarkTextSecondary = Color(0xFFA0B3AC)
val DarkTextTertiary = Color(0xFF7B8E87)

val DarkInfoBlue = Color(0xFF6CB8F0)
val DarkInfoContainer = Color(0xFF12314A)
val DarkInfoOnContainer = Color(0xFFD0EAFF)

val DarkWarning = Color(0xFFF5B74C)
val DarkWarningContainer = Color(0xFF3E2608)
val DarkWarningOnContainer = Color(0xFFFFE5B4)

val DarkCritical = Color(0xFFF27979)
val DarkCriticalContainer = Color(0xFF441717)
val DarkCriticalOnContainer = Color(0xFFFFD5D5)

@Immutable
data class PharmaExtendedColors(
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val critical: Color,
    val criticalContainer: Color,
    val onCriticalContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
    val divider: Color,
    val borderStrong: Color,
    val cardSurface: Color,
    val elevatedSurface: Color,
    val subtleSurface: Color,
    val hoverSurface: Color,
    val textTertiary: Color,
    val chartBaseline: Color,
    val chartBaselineTop: Color,
    val chartLive: Color,
    val chartLiveTop: Color,
    val chartSelectionHalo: Color,
    val chartAccent: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroGlow: Color,
    val heroBorder: Color,
    val heroOnSurface: Color,
    val heroOnSurfaceMuted: Color,
    val heroIconSurface: Color,
    val heroPositivePill: Color,
    val heroWarningPill: Color,
    val heroActiveDot: Color,
    val heroSparkline: Color,
    val heroDivider: Color,
    val ambientGlow: Color,
    val specularBorder: Color
)

val LightPharmaExtendedColors = PharmaExtendedColors(
    warning = WarningOrange,
    warningContainer = WarningOrangeContainer,
    onWarningContainer = WarningOnContainer,
    success = SuccessGreen,
    successContainer = SuccessGreenContainer,
    onSuccessContainer = SuccessOnContainer,
    critical = CriticalRed,
    criticalContainer = CriticalRedContainer,
    onCriticalContainer = CriticalOnContainer,
    info = InfoBlue,
    infoContainer = InfoBlueContainer,
    onInfoContainer = InfoOnContainer,
    divider = LightGrayDivider,
    borderStrong = Color(0xFFC5D2CD),
    cardSurface = PureWhite,
    elevatedSurface = PureWhite,
    subtleSurface = LightGraySurface,
    hoverSurface = LightSurfaceHover,
    textTertiary = TextTertiaryLight,
    chartBaseline = Color(0xFF7D9DB5),
    chartBaselineTop = Color(0xFF9FBBD0),
    chartLive = PharmaGreenDark,
    chartLiveTop = Color(0xFF1E8A66),
    chartSelectionHalo = Color(0x1F0B5D42),
    chartAccent = InfoBlue,
    heroStart = Color(0xFF0C6849),
    heroEnd = Color(0xFF073E2C),
    heroGlow = Color(0x3828A97C),
    heroBorder = Color(0x2EFFFFFF),
    heroOnSurface = PureWhite,
    heroOnSurfaceMuted = Color(0xD1E6F5EE),
    heroIconSurface = Color(0x24FFFFFF),
    heroPositivePill = Color(0x337CE0B4),
    heroWarningPill = Color(0x33F5B74C),
    heroActiveDot = Color(0xFF7CE0B4),
    heroSparkline = Color(0xE695EFC7),
    heroDivider = Color(0x29FFFFFF),
    ambientGlow = Color(0x120B5D42),
    specularBorder = Color(0x99FFFFFF)
)

val DarkPharmaExtendedColors = PharmaExtendedColors(
    warning = DarkWarning,
    warningContainer = DarkWarningContainer,
    onWarningContainer = DarkWarningOnContainer,
    success = DarkGreenPrimary,
    successContainer = DarkGreenContainer,
    onSuccessContainer = DarkGreenOnContainer,
    critical = DarkCritical,
    criticalContainer = DarkCriticalContainer,
    onCriticalContainer = DarkCriticalOnContainer,
    info = DarkInfoBlue,
    infoContainer = DarkInfoContainer,
    onInfoContainer = DarkInfoOnContainer,
    divider = DarkDivider,
    borderStrong = Color(0xFF334741),
    cardSurface = DarkSurface,
    elevatedSurface = Color(0xFF17221F),
    subtleSurface = DarkSurfaceVariant,
    hoverSurface = DarkSurfaceHover,
    textTertiary = DarkTextTertiary,
    chartBaseline = Color(0xFF47667B),
    chartBaselineTop = Color(0xFF6A8EA7),
    chartLive = DarkGreenPrimary,
    chartLiveTop = Color(0xFF83E4BA),
    chartSelectionHalo = Color(0x265BC999),
    chartAccent = DarkInfoBlue,
    heroStart = Color(0xFF11402E),
    heroEnd = Color(0xFF0A241A),
    heroGlow = Color(0x335BC999),
    heroBorder = Color(0x3D5BC999),
    heroOnSurface = DarkTextPrimary,
    heroOnSurfaceMuted = Color(0xCCB9D8CB),
    heroIconSurface = Color(0x225BC999),
    heroPositivePill = Color(0x385BC999),
    heroWarningPill = Color(0x3DF5B74C),
    heroActiveDot = Color(0xFF7CE0B4),
    heroSparkline = Color(0xE683E4BA),
    heroDivider = Color(0x2E5BC999),
    ambientGlow = Color(0x175BC999),
    specularBorder = Color(0x265BC999)
)
