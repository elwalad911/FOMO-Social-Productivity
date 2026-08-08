package com.fomo.app.data.model

import java.util.Date

data class Post(
    val id: String,
    val authorId: String?,
    val authorName: String,
    val authorHandle: String?,
    val avatarUrl: String?,
    val circleName: String?,
    val createdAt: Date,
    val category: String,
    val caption: String,
    val imageUrl: String?,
    val milestoneText: String?,
    val likeCount: Long = 0,
    val commentCount: Long = 0,
)
