package com.fomo.app.data.repository

import com.fomo.app.data.model.Post
import com.fomo.app.data.model.PostDraft
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class PostRepository(
    private val firestore: FirebaseFirestore,
    private val isOnline: () -> Boolean,
) {

    fun observePosts(): Flow<PostStreamState> = callbackFlow {
        trySend(PostStreamState.Loading)

        val registration = firestore.collection(POSTS_COLLECTION)
            .orderBy(CREATED_AT_FIELD, Query.Direction.DESCENDING)
            .limit(FEED_LIMIT)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null || snapshot == null) {
                    trySend(PostStreamState.Failure(PostFailureReason.UNKNOWN))
                    return@addSnapshotListener
                }

                if (snapshot.metadata.isFromCache) {
                    trySend(
                        if (isOnline()) PostStreamState.Loading
                        else PostStreamState.Failure(PostFailureReason.OFFLINE),
                    )
                    return@addSnapshotListener
                }

                val posts = snapshot.documents.mapNotNull(::mapPost)
                trySend(PostStreamState.Success(posts))
            }

        awaitClose { registration.remove() }
    }

    suspend fun createPost(
        user: FirebaseUser,
        draft: PostDraft,
        storage: FirebaseStorage?,
    ): Result<String> = runCatching {
        require(draft.caption.isNotBlank()) { "Caption is required." }
        require(draft.category.isNotBlank()) { "Category is required." }

        val imageUrl = draft.imageUri?.let { imageUri ->
            requireNotNull(storage) { "Firebase Storage is unavailable." }
            val mediaReference = storage.reference.child(
                "post_media/${user.uid}/${UUID.randomUUID()}",
            )
            mediaReference.putFile(imageUri).await()
            mediaReference.downloadUrl.await().toString()
        }

        val postData = hashMapOf<String, Any?>(
            AUTHOR_ID_FIELD to user.uid,
            AUTHOR_NAME_FIELD to user.displayName.orEmpty().ifBlank { "FOMO Member" },
            AUTHOR_HANDLE_FIELD to user.email?.substringBefore('@'),
            AVATAR_URL_FIELD to user.photoUrl?.toString(),
            CIRCLE_NAME_FIELD to draft.circleName?.trim()?.takeIf(String::isNotEmpty),
            CREATED_AT_FIELD to FieldValue.serverTimestamp(),
            CATEGORY_FIELD to draft.category.trim(),
            CAPTION_FIELD to draft.caption.trim(),
            IMAGE_URL_FIELD to imageUrl,
            MILESTONE_FIELD to draft.milestoneText?.trim()?.takeIf(String::isNotEmpty),
            LIKE_COUNT_FIELD to 0L,
            COMMENT_COUNT_FIELD to 0L,
        )

        firestore.collection(POSTS_COLLECTION).add(postData).await().id
    }

    suspend fun toggleLike(postId: String, userId: String): Result<Boolean> = runCatching {
        val postReference = firestore.collection(POSTS_COLLECTION).document(postId)
        val likeReference = postReference.collection(LIKES_COLLECTION).document(userId)

        firestore.runTransaction { transaction ->
            check(transaction.get(postReference).exists()) { "Post no longer exists." }
            val isCurrentlyLiked = transaction.get(likeReference).exists()
            if (isCurrentlyLiked) {
                transaction.delete(likeReference)
                transaction.update(postReference, LIKE_COUNT_FIELD, FieldValue.increment(-1L))
            } else {
                transaction.set(
                    likeReference,
                    mapOf(
                        USER_ID_FIELD to userId,
                        CREATED_AT_FIELD to FieldValue.serverTimestamp(),
                    ),
                )
                transaction.update(postReference, LIKE_COUNT_FIELD, FieldValue.increment(1L))
            }
            !isCurrentlyLiked
        }.await()
    }

    private fun mapPost(document: DocumentSnapshot): Post? {
        val authorName = document.getString(AUTHOR_NAME_FIELD)
            ?.trim()
            ?.takeIf(String::isNotEmpty)
            ?: return null
        val caption = document.getString(CAPTION_FIELD)
            ?.trim()
            ?.takeIf(String::isNotEmpty)
            ?: return null
        val category = document.getString(CATEGORY_FIELD)
            ?.trim()
            ?.takeIf(String::isNotEmpty)
            ?: return null
        val createdAt = document.getTimestamp(CREATED_AT_FIELD)?.toDate() ?: return null

        return Post(
            id = document.id,
            authorId = document.getString(AUTHOR_ID_FIELD),
            authorName = authorName,
            authorHandle = document.getString(AUTHOR_HANDLE_FIELD)
                ?.trim()
                ?.takeIf(String::isNotEmpty),
            avatarUrl = document.getString(AVATAR_URL_FIELD)
                ?.trim()
                ?.takeIf(String::isNotEmpty),
            circleName = document.getString(CIRCLE_NAME_FIELD)
                ?.trim()
                ?.takeIf(String::isNotEmpty),
            createdAt = createdAt,
            category = category,
            caption = caption,
            imageUrl = document.getString(IMAGE_URL_FIELD)
                ?.trim()
                ?.takeIf(String::isNotEmpty),
            milestoneText = document.getString(MILESTONE_FIELD)
                ?.trim()
                ?.takeIf(String::isNotEmpty),
            likeCount = document.getLong(LIKE_COUNT_FIELD) ?: 0L,
            commentCount = document.getLong(COMMENT_COUNT_FIELD) ?: 0L,
        )
    }

    companion object {
        private const val POSTS_COLLECTION = "posts"
        private const val LIKES_COLLECTION = "likes"
        private const val FEED_LIMIT = 100L

        private const val AUTHOR_ID_FIELD = "authorId"
        private const val AUTHOR_NAME_FIELD = "authorName"
        private const val AUTHOR_HANDLE_FIELD = "authorHandle"
        private const val AVATAR_URL_FIELD = "avatarUrl"
        private const val CIRCLE_NAME_FIELD = "circleName"
        private const val CREATED_AT_FIELD = "createdAt"
        private const val CATEGORY_FIELD = "category"
        private const val CAPTION_FIELD = "caption"
        private const val IMAGE_URL_FIELD = "imageUrl"
        private const val MILESTONE_FIELD = "milestoneText"
        private const val LIKE_COUNT_FIELD = "likeCount"
        private const val COMMENT_COUNT_FIELD = "commentCount"
        private const val USER_ID_FIELD = "userId"
    }
}
