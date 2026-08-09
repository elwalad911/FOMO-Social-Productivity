package com.fomo.app.ui.messages

import androidx.annotation.StringRes
import com.fomo.app.data.model.ChatMessage
import com.fomo.app.data.model.UserProfile

data class DirectChatUiState(
    val peer: UserProfile? = null,
    val messages: List<ChatMessage> = emptyList(),
    val isLoading: Boolean = true,
    val isSending: Boolean = false,
    @StringRes val errorRes: Int? = null,
)
