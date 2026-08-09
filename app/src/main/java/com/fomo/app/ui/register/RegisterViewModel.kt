package com.fomo.app.ui.register

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fomo.app.FomoApplication
import com.fomo.app.data.repository.RegistrationRepository
import com.fomo.app.data.repository.UserRepository
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RegisterViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow<RegisterUiState>(RegisterUiState.Idle)
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun register(
        fullName: String,
        email: String,
        password: String,
        confirmPassword: String,
    ) {
        if (_uiState.value == RegisterUiState.Submitting) return

        val cleanName = fullName.trim()
        val cleanEmail = email.trim()
        val validationError = when {
            cleanName.length < MIN_NAME_LENGTH -> RegisterError.INVALID_NAME
            !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() -> RegisterError.INVALID_EMAIL
            password.length < MIN_PASSWORD_LENGTH -> RegisterError.WEAK_PASSWORD
            password != confirmPassword -> RegisterError.PASSWORD_MISMATCH
            else -> null
        }
        if (validationError != null) {
            _uiState.value = RegisterUiState.Error(validationError)
            return
        }

        val auth = FomoApplication.firebaseAuthOrNull()
        val firestore = FomoApplication.firestoreOrNull()
        if (auth == null || firestore == null) {
            _uiState.value = RegisterUiState.Error(RegisterError.CONFIGURATION)
            return
        }

        viewModelScope.launch {
            _uiState.value = RegisterUiState.Submitting
            val result = RegistrationRepository(
                auth = auth,
                userRepository = UserRepository(firestore),
            ).register(
                fullName = cleanName,
                email = cleanEmail,
                password = password,
            )
            _uiState.value = result.fold(
                onSuccess = { RegisterUiState.Success },
                onFailure = { throwable ->
                    RegisterUiState.Error(throwable.toRegisterError())
                },
            )
        }
    }

    fun clearError() {
        if (_uiState.value is RegisterUiState.Error) {
            _uiState.value = RegisterUiState.Idle
        }
    }

    private fun Throwable.toRegisterError(): RegisterError {
        return when (this) {
            is FirebaseAuthUserCollisionException -> RegisterError.EMAIL_IN_USE
            is FirebaseAuthWeakPasswordException -> RegisterError.WEAK_PASSWORD
            is FirebaseAuthException -> {
                if (errorCode.contains("NETWORK", ignoreCase = true)) {
                    RegisterError.NETWORK
                } else {
                    RegisterError.UNKNOWN
                }
            }
            else -> RegisterError.UNKNOWN
        }
    }

    private companion object {
        const val MIN_NAME_LENGTH = 2
        const val MIN_PASSWORD_LENGTH = 6
    }
}
