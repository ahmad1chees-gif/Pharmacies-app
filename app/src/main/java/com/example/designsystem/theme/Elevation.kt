package com.example.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Restrained elevation & border hierarchy for Premium Healthcare SaaS.
 * Avoids heavy Material drop shadows in favor of subtle tonal shifts + crisp hairline borders.
 */
@Immutable
data class PharmaElevation(
    val flat: Dp = 0.dp,
    val card: Dp = 0.dp,
    val interactive: Dp = 1.dp,
    val floating: Dp = 2.dp,
    val modal: Dp = 6.dp,
    val hairlineWidth: Dp = 1.dp,
    val activeIndicatorWidth: Dp = 3.dp
)

/**
 * Calm, fast motion durations aligned with responsive clinical workflows.
 */
object PharmaMotion {
    const val FAST_MS: Int = 140
    const val STANDARD_MS: Int = 200
    const val EMPHASIZED_MS: Int = 260
}
