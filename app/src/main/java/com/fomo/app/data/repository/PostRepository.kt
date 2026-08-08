package com.fomo.app.data.repository

import com.fomo.app.R
import com.fomo.app.data.model.Post
import com.fomo.app.ui.home.HomeFeedUiState
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class PostRepository(
    private val firestore: FirebaseFirestore,
    private val isOnline: () -> Boolean,
) {

    fun observePosts(): Flow<HomeFeedUiState> = callbackFlow {
        trySend(HomeFeedUiState.Loading)

        val registration = firestore.collection(POSTS_COLLECTION)
            .orderBy(CREATED_AT_FIELD, Query.Direction.DESCENDING)
            .limit(FEED_LIMIT)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    trySend(HomeFeedUiState.Error(R.string.feed_load_error))
                    return@addSnapshotListener
                }

                if (snapshot == null) {
                    trySend(HomeFeedUiState.Error(R.string.feed_load_error))
                    return@addSnapshotListener
                }

                if (snapshot.metadata.isFromCache) {
                    if (isOnline()) {
                        trySend(HomeFeedUiState.Loading)
                    } else {
                        trySend(HomeFeedUiState.Error(R.string.feed_online_required))
                    }
                    return@addSnapshotListener
                }

                val posts = snapshot.documents.mapNotNull { document ->
                    val authorName = document.getString(AUTHOR_NAME_FIELD)
                        ?.trim()
                        ?.takeIf(String::isNotEmpty)
                        ?: return@mapNotNull null
                    val caption = document.getString(CAPTION_FIELD)
                        ?.trim()
                        ?.takeIf(String::isNotEmpty)
                        ?: return@mapNotNull null
                    val category = document.getString(CATEGORY_FIELD)
                        ?.trim()
                        ?.takeIf(String::isNotEmpty)
                        ?: return@mapNotNull null
                    val createdAt = document.getTimestamp(CREATED_AT_FIELD)?.toDate()
                        ?: return@mapNotNull null

                    Post(
                        id = document.id,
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
                    )
                }

                trySend(
                    if (posts.isEmpty()) HomeFeedUiState.Empty
                    else HomeFeedUiState.Success(posts),
                )
            }

        awaitClose {
            registration.remove()
        }
    }

    companion object {
        private const val POSTS_COLLECTION = "posts"
        private const val FEED_LIMIT = 50L

        private const val AUTHOR_NAME_FIELD = "authorName"
        private const val AUTHOR_HANDLE_FIELD = "authorHandle"
        private const val AVATAR_URL_FIELD = "avatarUrl"
        private const val CIRCLE_NAME_FIELD = "circleName"
        private const val CREATED_AT_FIELD = "createdAt"
        private const val CATEGORY_FIELD = "category"
        private const val CAPTION_FIELD = "caption"
        private const val IMAGE_URL_FIELD = "imageUrl"
        private const val MILESTONE_FIELD = "milestoneText"
    }
}
