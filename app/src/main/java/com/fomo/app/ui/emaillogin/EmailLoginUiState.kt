package com.fomo.app.ui.emaillogin

sealed interface EmailLoginUiState {
    data object Idle : EmailLoginUiState
    data object Submitting : EmailLoginUiState
    data object Success : EmailLoginUiState
    data class Error(val reason: EmailLoginError) : EmailLoginUiState
}

enum class EmailLoginError {
    CONFIGURATION,
    INVALID_EMAIL,
    EMPTY_PASSWORD,
    INVALID_CREDENTIALS,
    NETWORK,
    UNKNOWN,
}
