package com.fomo.app.ui.circles

import androidx.annotation.StringRes
import com.fomo.app.data.model.ChatMessage
import com.fomo.app.data.model.CircleSummary

data class CircleDiscussionUiState(
    val circles: List<CircleSummary>,
    val selectedCircle: CircleSummary,
    val messages: List<ChatMessage> = emptyList(),
    val isLoading: Boolean = true,
    val isSending: Boolean = false,
    @StringRes val errorRes: Int? = null,
)
