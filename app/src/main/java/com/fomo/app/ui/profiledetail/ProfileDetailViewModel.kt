package com.fomo.app.ui.profiledetail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fomo.app.FomoApplication
import com.fomo.app.R
import com.fomo.app.data.repository.UserProfileStreamState
import com.fomo.app.data.repository.UserRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProfileDetailViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow<ProfileDetailUiState>(ProfileDetailUiState.Loading)
    val uiState: StateFlow<ProfileDetailUiState> = _uiState.asStateFlow()
    private var profileJob: Job? = null

    fun load(userId: String) {
        if (profileJob != null) return
        val firestore = FomoApplication.firestoreOrNull()
        if (firestore == null) {
            _uiState.value = ProfileDetailUiState.Error(R.string.profile_detail_load_error)
            return
        }

        profileJob = viewModelScope.launch {
            UserRepository(firestore).observeUser(userId).collect { state ->
                _uiState.value = when (state) {
                    UserProfileStreamState.Loading -> ProfileDetailUiState.Loading
                    is UserProfileStreamState.Success -> ProfileDetailUiState.Success(state.profile)
                    UserProfileStreamState.NotFound -> {
                        ProfileDetailUiState.Error(R.string.profile_detail_not_found)
                    }
                    is UserProfileStreamState.Failure -> {
                        ProfileDetailUiState.Error(R.string.profile_detail_load_error)
                    }
                }
            }
        }
    }
}
