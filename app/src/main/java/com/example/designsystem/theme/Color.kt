package com.example.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Core Pharmaceutical Ecosystem brand palette
val PharmaGreenDark = Color(0xFF0F5132)       // الهوية الرئيسية: أخضر صيدلاني داكن
val PharmaGreenDarkDeep = Color(0xFF0A3923)
val PharmaGreenLight = Color(0xFF2E7D5B)      // العناصر الثانوية: أخضر فاتح متوازن
val PharmaGreenContainer = Color(0xFFE6F2EC)  // خلفية ناعمة لعناصر الهوية
val PharmaGreenOnContainer = Color(0xFF0A3622)

// Neutrals
val PureWhite = Color(0xFFFFFFFF)             // الخلفيات والبطاقات
val SoftGrayBackground = Color(0xFFF6F8F6)    // الخلفية الأساسية الهادئة
val LightGraySurface = Color(0xFFEDF1EE)      // الخلفيات الثانوية
val LightGrayDivider = Color(0xFFDCE3DE)      // الحدود الخفيفة والفواصل
val TextPrimaryLight = Color(0xFF16211B)
val TextSecondaryLight = Color(0xFF526259)

// Semantic Status Colors
val WarningOrange = Color(0xFFD97706)         // تنبيهات تتطلب الانتباه
val WarningOrangeContainer = Color(0xFFFEF3C7)
val WarningOnContainer = Color(0xFF78350F)

val CriticalRed = Color(0xFFC62828)           // أخطاء ومخاطر حرجة
val CriticalRedContainer = Color(0xFFFDECEA)
val CriticalOnContainer = Color(0xFF7F1D1D)

// Dark Theme Tokens (calm clinical emerald dark)
val DarkBackground = Color(0xFF0D1410)
val DarkSurface = Color(0xFF141E18)
val DarkSurfaceVariant = Color(0xFF1D2A22)
val DarkDivider = Color(0xFF2A3A31)
val DarkGreenPrimary = Color(0xFF6CC79A)
val DarkGreenOnPrimary = Color(0xFF062C1A)
val DarkGreenContainer = Color(0xFF13452D)
val DarkGreenOnContainer = Color(0xFFCCF0DC)
val DarkTextPrimary = Color(0xFFE8F0EB)
val DarkTextSecondary = Color(0xFFA9B9B0)
val DarkWarning = Color(0xFFFBBF24)
val DarkWarningContainer = Color(0xFF452806)
val DarkCritical = Color(0xFFF87171)
val DarkCriticalContainer = Color(0xFF4C1414)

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
    val divider: Color,
    val cardSurface: Color,
    val subtleSurface: Color
)

val LightPharmaExtendedColors = PharmaExtendedColors(
    warning = WarningOrange,
    warningContainer = WarningOrangeContainer,
    onWarningContainer = WarningOnContainer,
    success = PharmaGreenDark,
    successContainer = PharmaGreenContainer,
    onSuccessContainer = PharmaGreenOnContainer,
    critical = CriticalRed,
    criticalContainer = CriticalRedContainer,
    onCriticalContainer = CriticalOnContainer,
    divider = LightGrayDivider,
    cardSurface = PureWhite,
    subtleSurface = LightGraySurface
)

val DarkPharmaExtendedColors = PharmaExtendedColors(
    warning = DarkWarning,
    warningContainer = DarkWarningContainer,
    onWarningContainer = DarkWarning,
    success = DarkGreenPrimary,
    successContainer = DarkGreenContainer,
    onSuccessContainer = DarkGreenOnContainer,
    critical = DarkCritical,
    criticalContainer = DarkCriticalContainer,
    onCriticalContainer = DarkCritical,
    divider = DarkDivider,
    cardSurface = DarkSurface,
    subtleSurface = DarkSurfaceVariant
)
