package com.fomo.app.ui.explore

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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

class ExploreViewModel(application: Application) : AndroidViewModel(application) {

    private val query = MutableStateFlow("")
    private val refreshSignal = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val postStream = refreshSignal.flatMapLatest {
        val firestore = FomoApplication.firestoreOrNull()
        when {
            firestore == null -> flowOf(
                PostStreamState.Failure(PostFailureReason.UNKNOWN),
            )
            else -> PostRepository(
                firestore = firestore,
                isOnline = { NetworkUtils.isOnline(getApplication()) },
            ).observePosts()
        }
    }

    val uiState = combine(postStream, query) { state, currentQuery ->
        when (state) {
            PostStreamState.Loading -> ExploreUiState.Loading
            is PostStreamState.Failure -> ExploreUiState.Error(
                if (state.reason == PostFailureReason.OFFLINE) {
                    R.string.feed_online_required
                } else {
                    R.string.explore_load_error
                },
            )
            is PostStreamState.Success -> {
                val normalizedQuery = currentQuery.trim()
                val filtered = if (normalizedQuery.isEmpty()) {
                    state.posts
                } else {
                    state.posts.filter { post ->
                        post.authorName.contains(normalizedQuery, ignoreCase = true) ||
                            post.caption.contains(normalizedQuery, ignoreCase = true) ||
                            post.category.contains(normalizedQuery, ignoreCase = true) ||
                            post.circleName.orEmpty().contains(normalizedQuery, ignoreCase = true)
                    }
                }
                if (filtered.isEmpty()) ExploreUiState.Empty
                else ExploreUiState.Content(filtered)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExploreUiState.Loading,
    )

    fun updateQuery(value: String) {
        query.value = value
    }

    fun retry() {
        refreshSignal.update { it + 1 }
    }
}
