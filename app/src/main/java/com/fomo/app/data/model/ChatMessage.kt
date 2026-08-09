package com.fomo.app.data.model

import java.util.Date

data class ChatMessage(
    val id: String,
    val senderId: String,
    val senderName: String,
    val senderAvatarUrl: String?,
    val body: String,
    val createdAt: Date,
)
