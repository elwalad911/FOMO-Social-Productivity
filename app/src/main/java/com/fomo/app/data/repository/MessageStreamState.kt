package com.fomo.app.data.repository

import com.fomo.app.data.model.ChatMessage

sealed interface MessageStreamState {
    data object Loading : MessageStreamState
    data class Success(val messages: List<ChatMessage>) : MessageStreamState
    data class Failure(val cause: Throwable?) : MessageStreamState
}
