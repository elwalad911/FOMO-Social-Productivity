package com.fomo.app.data.model

import android.net.Uri

data class PostDraft(
    val caption: String,
    val category: String,
    val circleName: String?,
    val milestoneText: String?,
    val imageUri: Uri?,
)
