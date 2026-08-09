package com.fomo.app.ui.messages

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fomo.app.FomoApplication
import com.fomo.app.R
import com.fomo.app.data.model.UserProfile
import com.fomo.app.data.repository.ConversationRepository
import com.fomo.app.data.repository.MessageStreamState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DirectChatViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val peer = MutableStateFlow<UserProfile?>(null)
    private val isSending = MutableStateFlow(false)
    private val _messages = MutableSharedFlow<Int>()
    val messages: SharedFlow<Int> = _messages.asSharedFlow()

    private val repository: ConversationRepository?
        get() = FomoApplication.firestoreOrNull()?.let(::ConversationRepository)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val messageStream = peer
        .filterNotNull()
        .flatMapLatest { selectedPeer ->
            val userId = FomoApplication.firebaseAuthOrNull()?.currentUser?.uid
            if (userId == null) {
                flowOf(MessageStreamState.Failure(null))
            } else {
                repository?.observeDirectMessages(userId, selectedPeer.id)
                    ?: flowOf(MessageStreamState.Failure(null))
            }
        }

    val uiState = combine(peer.filterNotNull(), messageStream, isSending) {
            selectedPeer, stream, sending ->
        when (stream) {
            MessageStreamState.Loading -> DirectChatUiState(
                peer = selectedPeer,
                isLoading = true,
                isSending = sending,
            )
            is MessageStreamState.Success -> DirectChatUiState(
                peer = selectedPeer,
                messages = stream.messages,
                isLoading = false,
                isSending = sending,
            )
            is MessageStreamState.Failure -> DirectChatUiState(
                peer = selectedPeer,
                isLoading = false,
                isSending = sending,
                errorRes = R.string.direct_chat_load_error,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
        initialValue = DirectChatUiState(),
    )

    fun start(profile: UserProfile) {
        if (peer.value?.id != profile.id) {
            peer.value = profile
        }
    }

    fun sendMessage(body: String) {
        if (body.isBlank() || isSending.value) return
        val user = FomoApplication.firebaseAuthOrNull()?.currentUser
        val selectedPeer = peer.value
        val conversationRepository = repository
        if (user == null || selectedPeer == null || conversationRepository == null) {
            viewModelScope.launch { _messages.emit(R.string.direct_chat_send_error) }
            return
        }

        viewModelScope.launch {
            isSending.value = true
            val result = conversationRepository.sendDirectMessage(
                user = user,
                peer = selectedPeer,
                body = body,
            )
            isSending.value = false
            if (result.isFailure) {
                _messages.emit(R.string.direct_chat_send_error)
            }
        }
    }
}
