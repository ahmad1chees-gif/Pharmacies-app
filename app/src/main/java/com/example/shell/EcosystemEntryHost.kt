package com.example.shell

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.core.di.AppContainer
import com.example.core.session.EcosystemContext
import com.example.core.session.EcosystemSystem
import com.example.designsystem.theme.PharmaMotion
import com.example.domain.model.MotionPreference
import com.example.domain.model.ThemePreference
import com.example.systems.pharmacy.PharmacySystemHost
import com.example.systems.wholesaler.WholesalerSystemHost

/**
 * Root dual-system entry host (Phase 1, 2, & 3).
 *
 * Hosts:
 * - [SystemSelectorScreen] portal
 * - [PharmacySystemHost] wrapping the existing 10-module Pharmacy workspace untouched
 * - [WholesalerSystemHost] wrapping the independent 5-module Wholesaler foundation (Phase 3)
 *
 * Switching between systems never resets [AppContainer.pharmacyStore] or [AppContainer.wholesalerStore],
 * so each system's in-memory simulation state persists independently during the session.
 */
@Composable
fun EcosystemEntryHost(
    appContainer: AppContainer,
    themePreference: ThemePreference,
    onSelectTheme: (ThemePreference) -> Unit,
    modifier: Modifier = Modifier,
    motionPreference: MotionPreference = MotionPreference.AUTO,
    onSelectMotionPreference: (MotionPreference) -> Unit = {},
    initialSystem: EcosystemSystem = EcosystemSystem.SYSTEM_GATE
) {
    var activeSystemId by rememberSaveable { mutableStateOf(initialSystem.id) }
    val ecosystemContext = remember(activeSystemId) {
        EcosystemContext(activeSystem = EcosystemSystem.fromId(activeSystemId))
    }

    val navigateToSystem: (EcosystemSystem) -> Unit = { target ->
        activeSystemId = target.id
    }

    AnimatedContent(
        targetState = ecosystemContext.activeSystem,
        transitionSpec = {
            fadeIn(tween(PharmaMotion.STANDARD_MS)) togetherWith
                fadeOut(tween(PharmaMotion.FAST_MS))
        },
        label = "ecosystem_system_transition",
        modifier = modifier.fillMaxSize()
    ) { system ->
        when (system) {
            EcosystemSystem.SYSTEM_GATE -> SystemSelectorScreen(
                themePreference = themePreference,
                onSelectTheme = onSelectTheme,
                motionPreference = motionPreference,
                onSelectMotionPreference = onSelectMotionPreference,
                onEnterPharmacy = { navigateToSystem(EcosystemSystem.PHARMACY) },
                onEnterWholesalerPreview = { navigateToSystem(EcosystemSystem.WHOLESALER_PREVIEW) }
            )

            EcosystemSystem.PHARMACY -> PharmacySystemHost(
                appContainer = appContainer,
                themePreference = themePreference,
                onSelectTheme = onSelectTheme,
                motionPreference = motionPreference,
                onSelectMotionPreference = onSelectMotionPreference,
                onSwitchSystem = { navigateToSystem(EcosystemSystem.SYSTEM_GATE) }
            )

            EcosystemSystem.WHOLESALER_PREVIEW -> WholesalerSystemHost(
                appContainer = appContainer,
                themePreference = themePreference,
                onSelectTheme = onSelectTheme,
                motionPreference = motionPreference,
                onSelectMotionPreference = onSelectMotionPreference,
                onSwitchSystem = { navigateToSystem(EcosystemSystem.SYSTEM_GATE) }
            )
        }
    }
}
