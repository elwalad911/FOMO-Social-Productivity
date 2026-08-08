package com.fomo.app.ui.explore

import androidx.annotation.StringRes
import com.fomo.app.data.model.Post

sealed interface ExploreUiState {
    data object Loading : ExploreUiState
    data object Empty : ExploreUiState
    data class Content(val posts: List<Post>) : ExploreUiState
    data class Error(@StringRes val messageRes: Int) : ExploreUiState
}
