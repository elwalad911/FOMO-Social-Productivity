package com.fomo.app.ui.circles

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fomo.app.FomoApplication
import com.fomo.app.R
import com.fomo.app.data.model.CircleSummary
import com.fomo.app.data.repository.ConversationRepository
import com.fomo.app.data.repository.MessageStreamState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CircleDiscussionViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val selectedCircle = MutableStateFlow(CIRCLES.first())
    private val refreshSignal = MutableStateFlow(0)
    private val isSending = MutableStateFlow(false)
    private val _messages = MutableSharedFlow<Int>()
    val messages: SharedFlow<Int> = _messages.asSharedFlow()

    private val repository: ConversationRepository?
        get() = FomoApplication.firestoreOrNull()?.let(::ConversationRepository)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val messageStream = combine(selectedCircle, refreshSignal) { circle, _ -> circle }
        .flatMapLatest { circle ->
            repository?.observeCircleMessages(circle.id)
                ?: flowOf(MessageStreamState.Failure(null))
        }

    val uiState = combine(
        selectedCircle,
        messageStream,
        isSending,
    ) { circle, stream, sending ->
        when (stream) {
            MessageStreamState.Loading -> CircleDiscussionUiState(
                circles = CIRCLES,
                selectedCircle = circle,
                isLoading = true,
                isSending = sending,
            )
            is MessageStreamState.Success -> CircleDiscussionUiState(
                circles = CIRCLES,
                selectedCircle = circle,
                messages = stream.messages,
                isLoading = false,
                isSending = sending,
            )
            is MessageStreamState.Failure -> CircleDiscussionUiState(
                circles = CIRCLES,
                selectedCircle = circle,
                isLoading = false,
                isSending = sending,
                errorRes = R.string.circle_load_error,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
        initialValue = CircleDiscussionUiState(
            circles = CIRCLES,
            selectedCircle = CIRCLES.first(),
        ),
    )

    fun selectCircle(circleId: String) {
        val circle = CIRCLES.firstOrNull { item -> item.id == circleId } ?: return
        selectedCircle.value = circle
    }

    fun retry() {
        refreshSignal.update { value -> value + 1 }
    }

    fun sendMessage(body: String) {
        if (body.isBlank() || isSending.value) return
        val user = FomoApplication.firebaseAuthOrNull()?.currentUser
        val conversationRepository = repository
        if (user == null || conversationRepository == null) {
            viewModelScope.launch { _messages.emit(R.string.circle_send_error) }
            return
        }

        viewModelScope.launch {
            isSending.value = true
            val result = conversationRepository.sendCircleMessage(
                circleId = selectedCircle.value.id,
                user = user,
                body = body,
            )
            isSending.value = false
            _messages.emit(
                if (result.isSuccess) R.string.message_sent else R.string.circle_send_error,
            )
        }
    }

    private companion object {
        val CIRCLES = listOf(
            CircleSummary(
                id = "focus-club",
                name = "Focus Club",
                description = "Deep work, study sessions, and calm accountability",
                memberCount = 128,
                onlineCount = 12,
            ),
            CircleSummary(
                id = "seven-day-read",
                name = "7-Day Read",
                description = "A small reading rhythm, one chapter at a time",
                memberCount = 84,
                onlineCount = 7,
            ),
            CircleSummary(
                id = "habit-lab",
                name = "Habit Lab",
                description = "Test tiny habits and share what actually works",
                memberCount = 96,
                onlineCount = 9,
            ),
        )
    }
}
