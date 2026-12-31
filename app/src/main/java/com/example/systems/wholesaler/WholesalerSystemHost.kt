package com.example.systems.wholesaler

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.core.di.AppContainer
import com.example.domain.model.MotionPreference
import com.example.domain.model.ThemePreference
import com.example.systems.wholesaler.shell.WholesalerShell

/**
 * Thin host boundary for the Pharmaceutical Wholesaler Management System (Phase 3).
 * Connects strictly to [AppContainer.wholesalerStore] with zero dependency on Pharmacy's SimulationStore.
 */
@Composable
fun WholesalerSystemHost(
    appContainer: AppContainer,
    themePreference: ThemePreference,
    onSelectTheme: (ThemePreference) -> Unit,
    motionPreference: MotionPreference,
    onSelectMotionPreference: (MotionPreference) -> Unit,
    onSwitchSystem: () -> Unit,
    modifier: Modifier = Modifier
) {
    WholesalerShell(
        store = appContainer.wholesalerStore,
        themePreference = themePreference,
        onSelectTheme = onSelectTheme,
        motionPreference = motionPreference,
        onSelectMotionPreference = onSelectMotionPreference,
        onSwitchSystem = onSwitchSystem,
        modifier = modifier
    )
}
