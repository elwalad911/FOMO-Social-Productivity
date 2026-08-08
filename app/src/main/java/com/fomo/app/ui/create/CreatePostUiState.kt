package com.fomo.app.ui.create

import androidx.annotation.StringRes

sealed interface CreatePostUiState {
    data object Editing : CreatePostUiState
    data object Publishing : CreatePostUiState
    data class Published(val postId: String) : CreatePostUiState
    data class Error(@StringRes val messageRes: Int) : CreatePostUiState
}
