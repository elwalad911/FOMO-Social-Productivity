package com.fomo.app.ui.register

sealed interface RegisterUiState {
    data object Idle : RegisterUiState
    data object Submitting : RegisterUiState
    data object Success : RegisterUiState
    data class Error(val reason: RegisterError) : RegisterUiState
}

enum class RegisterError {
    CONFIGURATION,
    INVALID_NAME,
    INVALID_EMAIL,
    WEAK_PASSWORD,
    PASSWORD_MISMATCH,
    EMAIL_IN_USE,
    NETWORK,
    UNKNOWN,
}
