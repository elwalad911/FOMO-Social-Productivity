package com.fomo.app.ui.messages

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fomo.app.FomoApplication
import com.fomo.app.R
import com.fomo.app.data.repository.UserListStreamState
import com.fomo.app.data.repository.UserRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class DirectMessagesViewModel(
    application: Application,
) : AndroidViewModel(application) {

    val uiState = run {
        val user = FomoApplication.firebaseAuthOrNull()?.currentUser
        val firestore = FomoApplication.firestoreOrNull()
        if (user == null || firestore == null) {
            flowOf(DirectMessagesUiState.Error(R.string.direct_messages_load_error))
        } else {
            UserRepository(firestore)
                .observePeople(excludedUserId = user.uid)
                .map(::mapStreamState)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
        initialValue = DirectMessagesUiState.Loading,
    )

    private fun mapStreamState(state: UserListStreamState): DirectMessagesUiState {
        return when (state) {
            UserListStreamState.Loading -> DirectMessagesUiState.Loading
            is UserListStreamState.Success -> {
                if (state.users.isEmpty()) DirectMessagesUiState.Empty
                else DirectMessagesUiState.Success(state.users)
            }
            is UserListStreamState.Failure -> {
                DirectMessagesUiState.Error(R.string.direct_messages_load_error)
            }
        }
    }
}
