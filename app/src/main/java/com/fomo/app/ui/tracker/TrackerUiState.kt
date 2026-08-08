package com.fomo.app.ui.tracker

import androidx.annotation.StringRes
import com.fomo.app.data.model.Post
import com.fomo.app.data.model.ProgressStats

sealed interface TrackerUiState {
    data object Loading : TrackerUiState
    data class Content(
        val stats: ProgressStats,
        val topCategory: String?,
        val recentPosts: List<Post>,
    ) : TrackerUiState
    data class Error(@StringRes val messageRes: Int) : TrackerUiState
}
