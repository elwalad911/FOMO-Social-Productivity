package com.fomo.app.data.repository

import com.fomo.app.data.model.UserProfile
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.Timestamp
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Date

class UserRepository(
    private val firestore: FirebaseFirestore,
) {

    suspend fun ensureCurrentUserProfile(
        user: FirebaseUser,
        preferredDisplayName: String? = null,
    ): Result<Unit> = runCatching {
        val displayName = preferredDisplayName
            ?.trim()
            ?.takeIf(String::isNotEmpty)
            ?: user.displayName.orEmpty().trim().ifBlank { DEFAULT_MEMBER_NAME }
        val email = user.email?.trim()?.takeIf(String::isNotEmpty)
        val handle = email
            ?.substringBefore('@')
            ?.sanitizeHandle()
            ?.takeIf(String::isNotEmpty)
            ?: displayName.sanitizeHandle().ifBlank { DEFAULT_HANDLE }
        val joinedAtMillis = user.metadata?.creationTimestamp
            ?.takeIf { timestamp -> timestamp > 0L }
            ?: System.currentTimeMillis()

        val profile = mapOf(
            DISPLAY_NAME_FIELD to displayName,
            HANDLE_FIELD to handle,
            EMAIL_FIELD to email,
            AVATAR_URL_FIELD to user.photoUrl?.toString(),
            JOINED_AT_FIELD to Timestamp(Date(joinedAtMillis)),
            UPDATED_AT_FIELD to FieldValue.serverTimestamp(),
        )

        firestore.collection(USERS_COLLECTION)
            .document(user.uid)
            .set(profile, SetOptions.merge())
            .await()
    }

    fun observePeople(excludedUserId: String): Flow<UserListStreamState> = callbackFlow {
        trySend(UserListStreamState.Loading)
        val registration = firestore.collection(USERS_COLLECTION)
            .orderBy(DISPLAY_NAME_FIELD, Query.Direction.ASCENDING)
            .limit(PEOPLE_LIMIT)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    trySend(UserListStreamState.Failure(error))
                    return@addSnapshotListener
                }

                val users = snapshot.documents
                    .mapNotNull(::mapUser)
                    .filterNot { profile -> profile.id == excludedUserId }
                trySend(UserListStreamState.Success(users))
            }

        awaitClose { registration.remove() }
    }

    fun observeUser(userId: String): Flow<UserProfileStreamState> = callbackFlow {
        trySend(UserProfileStreamState.Loading)
        val registration = firestore.collection(USERS_COLLECTION)
            .document(userId)
            .addSnapshotListener { snapshot, error ->
                when {
                    error != null -> trySend(UserProfileStreamState.Failure(error))
                    snapshot == null || !snapshot.exists() -> {
                        trySend(UserProfileStreamState.NotFound)
                    }
                    else -> {
                        val profile = mapUser(snapshot)
                        trySend(
                            if (profile == null) UserProfileStreamState.NotFound
                            else UserProfileStreamState.Success(profile),
                        )
                    }
                }
            }

        awaitClose { registration.remove() }
    }

    private fun mapUser(document: DocumentSnapshot): UserProfile? {
        val displayName = document.getString(DISPLAY_NAME_FIELD)
            ?.trim()
            ?.takeIf(String::isNotEmpty)
            ?: return null
        val handle = document.getString(HANDLE_FIELD)
            ?.trim()
            ?.takeIf(String::isNotEmpty)
            ?: displayName.sanitizeHandle().ifBlank { DEFAULT_HANDLE }

        return UserProfile(
            id = document.id,
            displayName = displayName,
            handle = handle,
            email = document.getString(EMAIL_FIELD)?.trim()?.takeIf(String::isNotEmpty),
            avatarUrl = document.getString(AVATAR_URL_FIELD)?.trim()?.takeIf(String::isNotEmpty),
            bio = document.getString(BIO_FIELD)?.trim()?.takeIf(String::isNotEmpty),
            joinedAt = document.getTimestamp(JOINED_AT_FIELD)?.toDate(),
        )
    }

    private fun String.sanitizeHandle(): String {
        return lowercase()
            .replace(Regex("[^a-z0-9._]"), "")
            .take(MAX_HANDLE_LENGTH)
    }

    private companion object {
        const val USERS_COLLECTION = "users"
        const val PEOPLE_LIMIT = 50L
        const val MAX_HANDLE_LENGTH = 30
        const val DEFAULT_MEMBER_NAME = "FOMO Member"
        const val DEFAULT_HANDLE = "fomo.member"
        const val DISPLAY_NAME_FIELD = "displayName"
        const val HANDLE_FIELD = "handle"
        const val EMAIL_FIELD = "email"
        const val AVATAR_URL_FIELD = "avatarUrl"
        const val BIO_FIELD = "bio"
        const val JOINED_AT_FIELD = "joinedAt"
        const val UPDATED_AT_FIELD = "updatedAt"
    }
}
