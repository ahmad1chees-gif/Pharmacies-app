package com.example.systems.pharmacy

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.core.di.AppContainer
import com.example.domain.model.MotionPreference
import com.example.domain.model.ThemePreference
import com.example.ui.shell.WorkspaceShell
import com.example.ui.shellv2.PharmacyShellV2

/**
 * Containment host for Pharmacy OS (Iraq Edition).
 *
 * Launches [PharmacyShellV2] by default (Phase 1 active path) while preserving the untouched
 * legacy [WorkspaceShell] for safe programmatic or interactive rollback during review.
 */
@Composable
fun PharmacySystemHost(
    appContainer: AppContainer,
    themePreference: ThemePreference,
    onSelectTheme: (ThemePreference) -> Unit,
    modifier: Modifier = Modifier,
    motionPreference: MotionPreference = MotionPreference.AUTO,
    onSelectMotionPreference: (MotionPreference) -> Unit = {},
    onSwitchSystem: (() -> Unit)? = null,
    useShellV2: Boolean = true
) {
    var activeShellIsV2 by rememberSaveable(useShellV2) { mutableStateOf(useShellV2) }

    if (activeShellIsV2) {
        PharmacyShellV2(
            appContainer = appContainer,
            themePreference = themePreference,
            onSelectTheme = onSelectTheme,
            modifier = modifier,
            motionPreference = motionPreference,
            onSelectMotionPreference = onSelectMotionPreference,
            onSwitchToLegacyShell = { activeShellIsV2 = false },
            onSwitchSystem = onSwitchSystem
        )
    } else {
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
}
