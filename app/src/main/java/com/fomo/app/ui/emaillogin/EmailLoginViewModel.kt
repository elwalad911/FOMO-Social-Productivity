package com.fomo.app.ui.emaillogin

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fomo.app.FomoApplication
import com.fomo.app.data.repository.EmailAuthRepository
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class EmailLoginViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow<EmailLoginUiState>(EmailLoginUiState.Idle)
    val uiState: StateFlow<EmailLoginUiState> = _uiState.asStateFlow()

    fun signIn(email: String, password: String) {
        if (_uiState.value == EmailLoginUiState.Submitting) return
        val cleanEmail = email.trim()
        when {
            !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() -> {
                _uiState.value = EmailLoginUiState.Error(EmailLoginError.INVALID_EMAIL)
                return
            }
            password.isBlank() -> {
                _uiState.value = EmailLoginUiState.Error(EmailLoginError.EMPTY_PASSWORD)
                return
            }
        }

        val auth = FomoApplication.firebaseAuthOrNull()
        if (auth == null) {
            _uiState.value = EmailLoginUiState.Error(EmailLoginError.CONFIGURATION)
            return
        }

        viewModelScope.launch {
            _uiState.value = EmailLoginUiState.Submitting
            val result = EmailAuthRepository(auth).signIn(cleanEmail, password)
            _uiState.value = result.fold(
                onSuccess = { EmailLoginUiState.Success },
                onFailure = { throwable ->
                    EmailLoginUiState.Error(throwable.toLoginError())
                },
            )
        }
    }

    fun clearError() {
        if (_uiState.value is EmailLoginUiState.Error) {
            _uiState.value = EmailLoginUiState.Idle
        }
    }

    private fun Throwable.toLoginError(): EmailLoginError {
        return when (this) {
            is FirebaseAuthInvalidCredentialsException,
            is FirebaseAuthInvalidUserException -> EmailLoginError.INVALID_CREDENTIALS
            is FirebaseAuthException -> {
                if (errorCode.contains("NETWORK", ignoreCase = true)) {
                    EmailLoginError.NETWORK
                } else {
                    EmailLoginError.UNKNOWN
                }
            }
            else -> EmailLoginError.UNKNOWN
        }
    }
}
