package com.fomo.app.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fomo.app.FomoApplication
import com.fomo.app.R
import com.fomo.app.data.repository.PostFailureReason
import com.fomo.app.data.repository.PostRepository
import com.fomo.app.data.repository.PostStreamState
import com.fomo.app.util.NetworkUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeFeedViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val refreshSignal = MutableStateFlow(0)
    private val _messages = MutableSharedFlow<Int>()
    val messages: SharedFlow<Int> = _messages.asSharedFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState = refreshSignal
        .flatMapLatest {
            val firestore = FomoApplication.firestoreOrNull()
            when {
                firestore == null ->
                    flowOf(HomeFeedUiState.Error(R.string.feed_configuration_error))
                !NetworkUtils.isOnline(getApplication()) ->
                    flowOf(HomeFeedUiState.Error(R.string.feed_online_required))
                else ->
                    PostRepository(
                        firestore = firestore,
                        isOnline = { NetworkUtils.isOnline(getApplication()) },
                    ).observePosts().map(::mapStreamState)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
            initialValue = HomeFeedUiState.Loading,
        )

    fun retry() {
        refreshSignal.update { value -> value + 1 }
    }

    fun toggleLike(postId: String) {
        val firestore = FomoApplication.firestoreOrNull() ?: return
        val user = FomoApplication.firebaseAuthOrNull()?.currentUser ?: return
        viewModelScope.launch {
            val result = PostRepository(
                firestore = firestore,
                isOnline = { NetworkUtils.isOnline(getApplication()) },
            ).toggleLike(postId, user.uid)
            if (result.isFailure) {
                _messages.emit(R.string.post_like_error)
            }
        }
    }

    private fun mapStreamState(state: PostStreamState): HomeFeedUiState {
        return when (state) {
            PostStreamState.Loading -> HomeFeedUiState.Loading
            is PostStreamState.Success -> {
                if (state.posts.isEmpty()) HomeFeedUiState.Empty
                else HomeFeedUiState.Success(state.posts)
            }
            is PostStreamState.Failure -> HomeFeedUiState.Error(
                if (state.reason == PostFailureReason.OFFLINE) {
                    R.string.feed_online_required
                } else {
                    R.string.feed_load_error
                },
            )
        }
    }
}
