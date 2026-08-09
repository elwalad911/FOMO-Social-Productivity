package com.fomo.app.data.model

import java.util.Date

data class UserProfile(
    val id: String,
    val displayName: String,
    val handle: String,
    val email: String?,
    val avatarUrl: String?,
    val bio: String?,
    val joinedAt: Date?,
)
