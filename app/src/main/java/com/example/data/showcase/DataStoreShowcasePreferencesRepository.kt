package com.example.data.showcase

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.MotionPreference
import com.example.domain.model.ShowcasePreferences
import com.example.domain.model.ThemePreference
import com.example.domain.repository.ShowcasePreferencesRepository
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.showcasePreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pharma_showcase_prefs"
)

/**
 * Lightweight local-only preferences storage using Jetpack DataStore Preferences.
 * Stores strictly UI display state (theme preference, last route, explored showcase section IDs).
 * Zero commercial or patient data is ever stored here.
 */
class DataStoreShowcasePreferencesRepository(
    private val context: Context
) : ShowcasePreferencesRepository {

    override val preferences: Flow<ShowcasePreferences> =
        context.showcasePreferencesDataStore.data
            .catch { throwable ->
                if (throwable is CancellationException) throw throwable
                if (throwable is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw throwable
                }
            }
            .map { prefs ->
                ShowcasePreferences(
                    themePreference = ThemePreference.fromStorageKey(prefs[KEY_THEME_PREFERENCE]),
                    motionPreference = MotionPreference.fromStorageKey(prefs[KEY_MOTION_PREFERENCE]),
                    lastVisitedRoute = prefs[KEY_LAST_VISITED_ROUTE].orEmpty(),
                    exploredSectionIds = prefs[KEY_EXPLORED_SECTION_IDS].orEmpty()
                )
            }

    override suspend fun setThemePreference(preference: ThemePreference) {
        context.showcasePreferencesDataStore.edit { prefs ->
            prefs[KEY_THEME_PREFERENCE] = preference.storageKey
        }
    }

    override suspend fun setMotionPreference(preference: MotionPreference) {
        context.showcasePreferencesDataStore.edit { prefs ->
            prefs[KEY_MOTION_PREFERENCE] = preference.storageKey
        }
    }

    override suspend fun setLastVisitedRoute(route: String) {
        context.showcasePreferencesDataStore.edit { prefs ->
            prefs[KEY_LAST_VISITED_ROUTE] = route
        }
    }

    override suspend fun markSectionExplored(sectionId: String) {
        context.showcasePreferencesDataStore.edit { prefs ->
            val updated = prefs[KEY_EXPLORED_SECTION_IDS].orEmpty() + sectionId
            prefs[KEY_EXPLORED_SECTION_IDS] = updated
        }
    }

    override suspend fun resetExplorationProgress() {
        context.showcasePreferencesDataStore.edit { prefs ->
            prefs.remove(KEY_EXPLORED_SECTION_IDS)
            prefs.remove(KEY_LAST_VISITED_ROUTE)
        }
    }

    companion object {
        private val KEY_THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        private val KEY_MOTION_PREFERENCE = stringPreferencesKey("motion_preference")
        private val KEY_LAST_VISITED_ROUTE = stringPreferencesKey("last_visited_route")
        private val KEY_EXPLORED_SECTION_IDS = stringSetPreferencesKey("explored_section_ids")
    }
}
