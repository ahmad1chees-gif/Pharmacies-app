package com.example.systems.pharmacy

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.core.di.AppContainer
import com.example.domain.model.MotionPreference
import com.example.domain.model.ThemePreference
import com.example.ui.shell.WorkspaceShell

/**
 * Thin containment wrapper for the Pharmacy Management System (Phase 2).
 *
 * Strictly preserves the existing 10-module [WorkspaceShell], all testTags, demo data,
 * and [AppContainer.pharmacyStore] (alias to [AppContainer.simulationStore]) without
 * moving, renaming, or rebuilding any pharmacy module.
 */
@Composable
fun PharmacySystemHost(
    appContainer: AppContainer,
    themePreference: ThemePreference,
    onSelectTheme: (ThemePreference) -> Unit,
    modifier: Modifier = Modifier,
    motionPreference: MotionPreference = MotionPreference.AUTO,
    onSelectMotionPreference: (MotionPreference) -> Unit = {},
    onSwitchSystem: (() -> Unit)? = null
) {
    WorkspaceShell(
        appContainer = appContainer,
        themePreference = themePreference,
        onSelectTheme = onSelectTheme,
        modifier = modifier,
        motionPreference = motionPreference,
        onSelectMotionPreference = onSelectMotionPreference,
        onSwitchSystem = onSwitchSystem
    )
}
