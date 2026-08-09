package com.fomo.app.data.repository

import com.fomo.app.data.model.UserProfile

sealed interface UserListStreamState {
    data object Loading : UserListStreamState
    data class Success(val users: List<UserProfile>) : UserListStreamState
    data class Failure(val cause: Throwable?) : UserListStreamState
}

sealed interface UserProfileStreamState {
    data object Loading : UserProfileStreamState
    data class Success(val profile: UserProfile) : UserProfileStreamState
    data object NotFound : UserProfileStreamState
    data class Failure(val cause: Throwable?) : UserProfileStreamState
}
