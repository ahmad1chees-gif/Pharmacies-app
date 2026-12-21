package com.example.presentation.showcase

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.domain.model.ShowcasePreferences
import com.example.domain.model.ThemePreference
import com.example.domain.repository.ShowcasePreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class ShowcaseUiState(
    val preferences: ShowcasePreferences = ShowcasePreferences(),
    val statusNotice: String? = null
)

class ShowcaseViewModel(
    private val preferencesRepository: ShowcasePreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShowcaseUiState())
    val uiState: StateFlow<ShowcaseUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.preferences
                .catch { throwable ->
                    if (throwable is CancellationException) throw throwable
                    _uiState.value = _uiState.value.copy(
                        statusNotice = "تعذر قراءة تفضيلات العرض المحلية."
                    )
                }
                .collect { prefs ->
                    _uiState.value = _uiState.value.copy(
                        preferences = prefs,
                        statusNotice = null
                    )
                }
        }
    }

    fun setThemePreference(preference: ThemePreference) {
        viewModelScope.launch {
            try {
                preferencesRepository.setThemePreference(preference)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(statusNotice = "تعذر حفظ تفضيل المظهر.")
            }
        }
    }

    fun recordRouteVisited(route: String) {
        if (route.isBlank()) return
        viewModelScope.launch {
            try {
                preferencesRepository.setLastVisitedRoute(route)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Non-critical display preference update; ignore silently without crashing UI.
            }
        }
    }

    fun markSectionExplored(sectionId: String) {
        if (sectionId.isBlank()) return
        viewModelScope.launch {
            try {
                preferencesRepository.markSectionExplored(sectionId)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Non-critical display preference update; ignore silently without crashing UI.
            }
        }
    }

    fun resetExplorationProgress() {
        viewModelScope.launch {
            try {
                preferencesRepository.resetExplorationProgress()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(statusNotice = "تعذر إعادة ضبط سجل الاستكشاف.")
            }
        }
    }

    class Factory(
        private val preferencesRepository: ShowcasePreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ShowcaseViewModel(preferencesRepository) as T
        }
    }
}
