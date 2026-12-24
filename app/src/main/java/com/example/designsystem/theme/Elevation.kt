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
    val focal: Dp = 1.dp,
    val interactive: Dp = 1.dp,
    val floating: Dp = 2.dp,
    val hero: Dp = 3.dp,
    val modal: Dp = 6.dp,
    val hairlineWidth: Dp = 1.dp,
    val activeIndicatorWidth: Dp = 3.dp
)

/**
 * Calm, fast motion tokens aligned with responsive clinical workflows.
 * All micro-interactions honor [LocalPharmaReducedMotion].
 */
object PharmaMotion {
    const val PRESS_MS: Int = 100
    const val FAST_MS: Int = 140
    const val ALERT_EXIT_MS: Int = 180
    const val STANDARD_MS: Int = 200
    const val EMPHASIZED_MS: Int = 260
    const val DATA_REVEAL_MS: Int = 420
    const val PRESS_SCALE: Float = 0.985f
    const val SPRING_DAMPING_LOW_BOUNCY: Float = 0.80f
    const val SPRING_STIFFNESS_MED_LOW: Float = 380f
}
