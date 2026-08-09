package com.fomo.app.data.repository

import com.fomo.app.data.model.ChatMessage
import com.fomo.app.data.model.UserProfile
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Date

class ConversationRepository(
    private val firestore: FirebaseFirestore,
) {

    fun observeCircleMessages(circleId: String): Flow<MessageStreamState> {
        val messages = firestore.collection(CIRCLES_COLLECTION)
            .document(circleId)
            .collection(MESSAGES_COLLECTION)
        return observeMessages(messages)
    }

    fun observeDirectMessages(
        currentUserId: String,
        peerId: String,
    ): Flow<MessageStreamState> {
        val messages = firestore.collection(CHATS_COLLECTION)
            .document(directChatId(currentUserId, peerId))
            .collection(MESSAGES_COLLECTION)
        return observeMessages(messages)
    }

    suspend fun sendCircleMessage(
        circleId: String,
        user: FirebaseUser,
        body: String,
    ): Result<Unit> = runCatching {
        val cleanBody = requireValidBody(body)
        firestore.collection(CIRCLES_COLLECTION)
            .document(circleId)
            .collection(MESSAGES_COLLECTION)
            .add(messageData(user, cleanBody))
            .await()
        Unit
    }

    suspend fun sendDirectMessage(
        user: FirebaseUser,
        peer: UserProfile,
        body: String,
    ): Result<Unit> = runCatching {
        val cleanBody = requireValidBody(body)
        val chatReference = firestore.collection(CHATS_COLLECTION)
            .document(directChatId(user.uid, peer.id))
        val messageReference = chatReference.collection(MESSAGES_COLLECTION).document()
        val participantIds = listOf(user.uid, peer.id).distinct().sorted()
        require(participantIds.size == 2) { "A direct chat needs two different people." }

        val chatData = mapOf(
            PARTICIPANT_IDS_FIELD to participantIds,
            PARTICIPANT_NAMES_FIELD to mapOf(
                user.uid to user.displayName.orEmpty().ifBlank { DEFAULT_MEMBER_NAME },
                peer.id to peer.displayName,
            ),
            LAST_MESSAGE_FIELD to cleanBody,
            UPDATED_AT_FIELD to FieldValue.serverTimestamp(),
        )
        val batch = firestore.batch()
        batch.set(chatReference, chatData, SetOptions.merge())
        batch.set(messageReference, messageData(user, cleanBody))
        batch.commit().await()
    }

    private fun observeMessages(
        messages: CollectionReference,
    ): Flow<MessageStreamState> = callbackFlow {
        trySend(MessageStreamState.Loading)
        val registration = messages
            .orderBy(CREATED_AT_FIELD, Query.Direction.ASCENDING)
            .limitToLast(MESSAGE_LIMIT)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    trySend(MessageStreamState.Failure(error))
                    return@addSnapshotListener
                }

                trySend(
                    MessageStreamState.Success(
                        snapshot.documents.mapNotNull(::mapMessage),
                    ),
                )
            }

        awaitClose { registration.remove() }
    }

    private fun messageData(user: FirebaseUser, body: String): Map<String, Any?> {
        return mapOf(
            SENDER_ID_FIELD to user.uid,
            SENDER_NAME_FIELD to user.displayName.orEmpty().ifBlank { DEFAULT_MEMBER_NAME },
            SENDER_AVATAR_FIELD to user.photoUrl?.toString(),
            BODY_FIELD to body,
            CREATED_AT_FIELD to FieldValue.serverTimestamp(),
        )
    }

    private fun mapMessage(document: DocumentSnapshot): ChatMessage? {
        val senderId = document.getString(SENDER_ID_FIELD)
            ?.trim()
            ?.takeIf(String::isNotEmpty)
            ?: return null
        val body = document.getString(BODY_FIELD)
            ?.trim()
            ?.takeIf(String::isNotEmpty)
            ?: return null

        return ChatMessage(
            id = document.id,
            senderId = senderId,
            senderName = document.getString(SENDER_NAME_FIELD)
                ?.trim()
                ?.takeIf(String::isNotEmpty)
                ?: DEFAULT_MEMBER_NAME,
            senderAvatarUrl = document.getString(SENDER_AVATAR_FIELD)
                ?.trim()
                ?.takeIf(String::isNotEmpty),
            body = body,
            createdAt = document.getTimestamp(CREATED_AT_FIELD)?.toDate() ?: Date(),
        )
    }

    private fun requireValidBody(body: String): String {
        val cleanBody = body.trim()
        require(cleanBody.isNotEmpty()) { "Message cannot be empty." }
        require(cleanBody.length <= MAX_MESSAGE_LENGTH) { "Message is too long." }
        return cleanBody
    }

    private fun directChatId(firstUserId: String, secondUserId: String): String {
        return listOf(firstUserId, secondUserId).sorted().joinToString(separator = "__")
    }

    private companion object {
        const val CIRCLES_COLLECTION = "circles"
        const val CHATS_COLLECTION = "chats"
        const val MESSAGES_COLLECTION = "messages"
        const val MESSAGE_LIMIT = 150L
        const val MAX_MESSAGE_LENGTH = 500
        const val DEFAULT_MEMBER_NAME = "FOMO Member"

        const val SENDER_ID_FIELD = "senderId"
        const val SENDER_NAME_FIELD = "senderName"
        const val SENDER_AVATAR_FIELD = "senderAvatarUrl"
        const val BODY_FIELD = "body"
        const val CREATED_AT_FIELD = "createdAt"
        const val PARTICIPANT_IDS_FIELD = "participantIds"
        const val PARTICIPANT_NAMES_FIELD = "participantNames"
        const val LAST_MESSAGE_FIELD = "lastMessage"
        const val UPDATED_AT_FIELD = "updatedAt"
    }
}
