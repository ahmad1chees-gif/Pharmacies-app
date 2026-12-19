package com.example.core.result

/**
 * Unified typed state wrapper for async local operations across repositories and ViewModels.
 */
sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val message: String, val cause: Throwable? = null) : AppResult<Nothing>
}
