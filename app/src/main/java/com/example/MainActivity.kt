package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.domain.model.ShowcasePreferences
import com.example.domain.model.ThemePreference
import com.example.presentation.PharmaApp

/**
 * Single Activity host for Pharmaceutical Ecosystem.
 * All UI, state management, navigation, and local preferences work are separated into dedicated layers.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as PharmaApplication).appContainer

        setContent {
            val prefs by appContainer.showcasePreferencesRepository.preferences
                .collectAsStateWithLifecycle(initialValue = ShowcasePreferences())

            val darkTheme = when (prefs.themePreference) {
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }

            PharmaceuticalEcosystemTheme(darkTheme = darkTheme) {
                PharmaApp(appContainer = appContainer)
            }
        }
    }
}
