package com.example.presentation.system

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.result.AppResult
import com.example.domain.usecase.InitializeFoundationUseCase
import com.example.domain.usecase.ObserveFoundationStatusUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class SystemInfoViewModel(
    private val initializeFoundation: InitializeFoundationUseCase,
    private val observeFoundationStatus: ObserveFoundationStatusUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow<SystemInfoUiState>(SystemInfoUiState.Loading)
    val uiState: StateFlow<SystemInfoUiState> = _uiState.asStateFlow()

    private val layers = observeFoundationStatus.architectureLayers()

    init {
        observeState()
    }

    fun refreshDatabaseStatus() {
        val current = _uiState.value
        if (current is SystemInfoUiState.Ready) {
            _uiState.value = current.copy(isRefreshing = true)
        } else {
            _uiState.value = SystemInfoUiState.Loading
        }

        viewModelScope.launch {
            val result = initializeFoundation()
            if (result is AppResult.Error) {
                _uiState.value = SystemInfoUiState.Error(result.message)
            } else {
                val updated = _uiState.value
                if (updated is SystemInfoUiState.Ready) {
                    _uiState.value = updated.copy(isRefreshing = false)
                }
            }
        }
    }

    private fun observeState() {
        viewModelScope.launch {
            observeFoundationStatus()
                .catch { throwable ->
                    _uiState.value = SystemInfoUiState.Error(
                        throwable.localizedMessage ?: "تعذر قراءة تفاصيل البنية المحلية"
                    )
                }
                .collect { snapshot ->
                    _uiState.value = SystemInfoUiState.Ready(
                        snapshot = snapshot,
                        layers = layers,
                        isRefreshing = false
                    )
                }
        }
    }

    class Factory(
        private val initializeFoundation: InitializeFoundationUseCase,
        private val observeFoundationStatus: ObserveFoundationStatusUseCase
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SystemInfoViewModel(initializeFoundation, observeFoundationStatus) as T
        }
    }
}
