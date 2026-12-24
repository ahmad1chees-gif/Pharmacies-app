package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.ShowcasePreferences
import com.example.domain.model.ThemePreference
import com.example.ui.shell.WorkspaceShell
import kotlinx.coroutines.launch

/**
 * Single Activity host for Pharmaceutical Ecosystem.
 * Launches directly into the unified simulation [WorkspaceShell] while keeping
 * theme preferences strictly local in DataStore.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as PharmaApplication).appContainer

        setContent {
            val scope = rememberCoroutineScope()
            val prefs by appContainer.showcasePreferencesRepository.preferences
                .collectAsStateWithLifecycle(initialValue = ShowcasePreferences())

            val darkTheme = when (prefs.themePreference) {
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }

            PharmaceuticalEcosystemTheme(
                darkTheme = darkTheme,
                motionPreference = prefs.motionPreference
            ) {
                WorkspaceShell(
                    appContainer = appContainer,
                    themePreference = prefs.themePreference,
                    onSelectTheme = { nextTheme ->
                        scope.launch {
                            appContainer.showcasePreferencesRepository.setThemePreference(nextTheme)
                        }
                    },
                    motionPreference = prefs.motionPreference,
                    onSelectMotionPreference = { nextMotion ->
                        scope.launch {
                            appContainer.showcasePreferencesRepository.setMotionPreference(nextMotion)
                        }
                    }
                )
            }
        }
    }
}
