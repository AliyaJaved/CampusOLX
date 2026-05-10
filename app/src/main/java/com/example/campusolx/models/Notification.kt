package com.example.campusolx.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class AppNotification(
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val type: String = "", // "note_upload", "purchase", "rating", etc.
    val relatedNoteId: String = "",
    val userId: String = ""
) : Parcelable
