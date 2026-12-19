package com.example.presentation.home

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

class HomeViewModel(
    private val initializeFoundation: InitializeFoundationUseCase,
    private val observeFoundationStatus: ObserveFoundationStatusUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val futureDomainSlots = observeFoundationStatus.futureDomainSlots()

    init {
        bootstrapAndObserve()
    }

    fun retry() {
        _uiState.value = HomeUiState.Loading
        bootstrapAndObserve()
    }

    private fun bootstrapAndObserve() {
        viewModelScope.launch {
            val initResult = initializeFoundation()
            if (initResult is AppResult.Error) {
                _uiState.value = HomeUiState.Error(initResult.message)
                return@launch
            }

            observeFoundationStatus()
                .catch { throwable ->
                    _uiState.value = HomeUiState.Error(
                        throwable.localizedMessage ?: "تعذر قراءة حالة القاعدة المحلية"
                    )
                }
                .collect { snapshot ->
                    _uiState.value = HomeUiState.Ready(
                        snapshot = snapshot,
                        futureDomainSlots = futureDomainSlots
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
            return HomeViewModel(initializeFoundation, observeFoundationStatus) as T
        }
    }
}
