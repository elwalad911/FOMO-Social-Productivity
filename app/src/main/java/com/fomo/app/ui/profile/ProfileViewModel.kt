package com.fomo.app.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fomo.app.FomoApplication
import com.fomo.app.R
import com.fomo.app.data.repository.PostFailureReason
import com.fomo.app.data.repository.PostRepository
import com.fomo.app.data.repository.PostStreamState
import com.fomo.app.util.NetworkUtils
import com.fomo.app.util.ProgressStatsCalculator
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val refreshSignal = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState = refreshSignal.flatMapLatest {
        val firestore = FomoApplication.firestoreOrNull()
        val user = FomoApplication.firebaseAuthOrNull()?.currentUser
        if (firestore == null || user == null) {
            flowOf(ProfileUiState.Error(R.string.feed_configuration_error))
        } else {
            PostRepository(
                firestore = firestore,
                isOnline = { NetworkUtils.isOnline(getApplication()) },
            ).observePosts().map { state ->
                when (state) {
                    PostStreamState.Loading -> ProfileUiState.Loading
                    is PostStreamState.Failure -> buildContent(
                        user = user,
                        posts = emptyList(),
                        warningRes = if (state.reason == PostFailureReason.OFFLINE) {
                            R.string.feed_online_required
                        } else {
                            R.string.profile_load_error
                        },
                    )
                    is PostStreamState.Success -> {
                        val ownedPosts = ProgressStatsCalculator.postsOwnedBy(
                            posts = state.posts,
                            userId = user.uid,
                            displayName = user.displayName,
                        )
                        buildContent(
                            user = user,
                            posts = ownedPosts,
                        )
                    }
                }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState.Loading,
    )

    fun retry() {
        refreshSignal.update { it + 1 }
    }

    fun signOut() {
        FomoApplication.firebaseAuthOrNull()?.signOut()
    }

    private fun buildContent(
        user: FirebaseUser,
        posts: List<com.fomo.app.data.model.Post>,
        warningRes: Int? = null,
    ): ProfileUiState.Content = ProfileUiState.Content(
        displayName = user.displayName.orEmpty().ifBlank {
            getApplication<Application>().getString(R.string.profile_fallback_name)
        },
        email = user.email.orEmpty(),
        photoUrl = user.photoUrl?.toString(),
        stats = ProgressStatsCalculator.calculate(posts),
        posts = posts,
        warningRes = warningRes,
    )
}
