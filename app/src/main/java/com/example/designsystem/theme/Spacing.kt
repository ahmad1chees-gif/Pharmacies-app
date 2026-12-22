package com.example.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Standardized 4/8.dp spacing grid and responsive breakpoints for consistent layout rhythm.
 */
@Immutable
data class PharmaSpacing(
    val none: Dp = 0.dp,
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 20.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
    val xxxl: Dp = 48.dp,
    val screenHorizontal: Dp = 16.dp,
    val screenVertical: Dp = 14.dp,
    val cardPadding: Dp = 16.dp,
    val cardCompactPadding: Dp = 12.dp,
    val sectionGap: Dp = 16.dp,
    val elementGap: Dp = 8.dp,
    val minTouchTarget: Dp = 48.dp,
    val maxContentWidth: Dp = 840.dp,
    val maxWorkspaceWidth: Dp = 1440.dp,
    // Canonical responsive breakpoints
    val compactMaxWidth: Dp = 599.dp,
    val mediumMinWidth: Dp = 600.dp,
    val expandedMinWidth: Dp = 840.dp,
    val tabletWideMinWidth: Dp = 1024.dp
)
