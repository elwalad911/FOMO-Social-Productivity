package com.fomo.app.ui.home

import androidx.annotation.StringRes
import com.fomo.app.data.model.Post

sealed interface HomeFeedUiState {
    data object Loading : HomeFeedUiState
    data object Empty : HomeFeedUiState
    data class Success(val posts: List<Post>) : HomeFeedUiState
    data class Error(@StringRes val messageRes: Int) : HomeFeedUiState
}
