package com.fomo.app.ui.create

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fomo.app.FomoApplication
import com.fomo.app.R
import com.fomo.app.data.model.PostDraft
import com.fomo.app.data.repository.PostRepository
import com.fomo.app.util.NetworkUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CreatePostViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow<CreatePostUiState>(CreatePostUiState.Editing)
    val uiState: StateFlow<CreatePostUiState> = _uiState.asStateFlow()

    private val _selectedImage = MutableStateFlow<Uri?>(null)
    val selectedImage: StateFlow<Uri?> = _selectedImage.asStateFlow()

    fun setSelectedImage(uri: Uri?) {
        _selectedImage.value = uri
    }

    fun publish(
        caption: String,
        category: String,
        circleName: String,
        milestoneText: String,
    ) {
        if (_uiState.value is CreatePostUiState.Publishing) return
        if (caption.trim().length < MIN_CAPTION_LENGTH) {
            _uiState.value = CreatePostUiState.Error(R.string.create_caption_error)
            return
        }
        if (category.isBlank()) {
            _uiState.value = CreatePostUiState.Error(R.string.create_category_error)
            return
        }
        if (!NetworkUtils.isOnline(getApplication())) {
            _uiState.value = CreatePostUiState.Error(R.string.feed_online_required)
            return
        }

        val user = FomoApplication.firebaseAuthOrNull()?.currentUser
        val firestore = FomoApplication.firestoreOrNull()
        if (user == null || firestore == null) {
            _uiState.value = CreatePostUiState.Error(R.string.feed_configuration_error)
            return
        }

        viewModelScope.launch {
            _uiState.value = CreatePostUiState.Publishing
            val result = PostRepository(
                firestore = firestore,
                isOnline = { NetworkUtils.isOnline(getApplication()) },
            ).createPost(
                user = user,
                draft = PostDraft(
                    caption = caption,
                    category = category,
                    circleName = circleName,
                    milestoneText = milestoneText,
                    imageUri = _selectedImage.value,
                ),
                storage = FomoApplication.firebaseStorageOrNull(),
            )
            _uiState.value = result.fold(
                onSuccess = CreatePostUiState::Published,
                onFailure = { CreatePostUiState.Error(R.string.create_publish_error) },
            )
        }
    }

    fun resetComposer() {
        _selectedImage.value = null
        _uiState.value = CreatePostUiState.Editing
    }

    fun resumeEditing() {
        if (_uiState.value is CreatePostUiState.Error) {
            _uiState.value = CreatePostUiState.Editing
        }
    }

    private companion object {
        const val MIN_CAPTION_LENGTH = 3
    }
}
