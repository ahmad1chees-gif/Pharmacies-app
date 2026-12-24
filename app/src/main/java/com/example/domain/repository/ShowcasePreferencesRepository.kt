package com.example.domain.repository

import com.example.domain.model.MotionPreference
import com.example.domain.model.ShowcasePreferences
import com.example.domain.model.ThemePreference
import kotlinx.coroutines.flow.Flow

interface ShowcasePreferencesRepository {
    val preferences: Flow<ShowcasePreferences>
    suspend fun setThemePreference(preference: ThemePreference)
    suspend fun setMotionPreference(preference: MotionPreference)
    suspend fun setLastVisitedRoute(route: String)
    suspend fun markSectionExplored(sectionId: String)
    suspend fun resetExplorationProgress()
}
