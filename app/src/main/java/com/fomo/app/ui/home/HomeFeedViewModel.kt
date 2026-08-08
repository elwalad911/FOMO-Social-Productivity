package com.fomo.app.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fomo.app.FomoApplication
import com.fomo.app.R
import com.fomo.app.data.repository.PostRepository
import com.fomo.app.util.NetworkUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

class HomeFeedViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val refreshSignal = MutableStateFlow(0)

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
                    ).observePosts()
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
}
