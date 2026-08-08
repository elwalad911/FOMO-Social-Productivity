package com.fomo.app.ui.profile

import androidx.annotation.StringRes
import com.fomo.app.data.model.Post
import com.fomo.app.data.model.ProgressStats

sealed interface ProfileUiState {
    data object Loading : ProfileUiState
    data class Content(
        val displayName: String,
        val email: String,
        val photoUrl: String?,
        val stats: ProgressStats,
        val posts: List<Post>,
        @StringRes val warningRes: Int? = null,
    ) : ProfileUiState
    data class Error(@StringRes val messageRes: Int) : ProfileUiState
}
