package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.designsystem.theme.PharmaceuticalEcosystemTheme
import com.example.presentation.PharmaApp

/**
 * Single Activity host for Pharmaceutical Ecosystem.
 * All UI, state management, navigation, and database work are separated into dedicated layers.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as PharmaApplication).appContainer

        setContent {
            PharmaceuticalEcosystemTheme {
                PharmaApp(appContainer = appContainer)
            }
        }
    }
}
