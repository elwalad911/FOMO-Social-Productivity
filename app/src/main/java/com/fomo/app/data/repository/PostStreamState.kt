package com.fomo.app.data.repository

import com.fomo.app.data.model.Post

sealed interface PostStreamState {
    data object Loading : PostStreamState
    data class Success(val posts: List<Post>) : PostStreamState
    data class Failure(val reason: PostFailureReason) : PostStreamState
}

enum class PostFailureReason {
    OFFLINE,
    UNKNOWN,
}
