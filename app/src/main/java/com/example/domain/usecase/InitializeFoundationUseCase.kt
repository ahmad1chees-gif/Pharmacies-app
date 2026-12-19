package com.example.domain.usecase

import com.example.core.result.AppResult
import com.example.domain.repository.SystemStatusRepository

class InitializeFoundationUseCase(
    private val repository: SystemStatusRepository
) {
    suspend operator fun invoke(): AppResult<Unit> = repository.ensureFoundationInitialized()
}
