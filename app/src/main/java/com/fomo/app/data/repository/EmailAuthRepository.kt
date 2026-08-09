package com.fomo.app.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.tasks.await

class EmailAuthRepository(
    private val auth: FirebaseAuth,
) {

    suspend fun signIn(email: String, password: String): Result<FirebaseUser> = runCatching {
        val result = auth.signInWithEmailAndPassword(email, password).await()
        requireNotNull(result.user) { "Firebase completed sign-in without a user." }
    }
}
