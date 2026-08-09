package com.fomo.app.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.tasks.await

class RegistrationRepository(
    private val auth: FirebaseAuth,
    private val userRepository: UserRepository,
) {

    suspend fun register(
        fullName: String,
        email: String,
        password: String,
    ): Result<FirebaseUser> = runCatching {
        val authResult = auth.createUserWithEmailAndPassword(email, password).await()
        val user = requireNotNull(authResult.user) {
            "Firebase completed registration without a user."
        }
        user.updateProfile(
            UserProfileChangeRequest.Builder()
                .setDisplayName(fullName)
                .build(),
        ).await()

        // Profile creation is retried from MainActivity too, so a temporary Firestore
        // failure never prevents an already-created Firebase account from entering FOMO.
        userRepository.ensureCurrentUserProfile(
            user = user,
            preferredDisplayName = fullName,
        )
        user
    }
}
