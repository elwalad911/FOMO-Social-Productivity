package com.fomo.app.ui.profiledetail

import androidx.annotation.StringRes
import com.fomo.app.data.model.UserProfile

sealed interface ProfileDetailUiState {
    data object Loading : ProfileDetailUiState
    data class Success(val profile: UserProfile) : ProfileDetailUiState
    data class Error(@StringRes val messageRes: Int) : ProfileDetailUiState
}
