package com.fomo.app.ui.messages

import androidx.annotation.StringRes
import com.fomo.app.data.model.UserProfile

sealed interface DirectMessagesUiState {
    data object Loading : DirectMessagesUiState
    data class Success(val people: List<UserProfile>) : DirectMessagesUiState
    data object Empty : DirectMessagesUiState
    data class Error(@StringRes val messageRes: Int) : DirectMessagesUiState
}
