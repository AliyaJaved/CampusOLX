package com.example.campusolx.models

import android.os.Parcelable
import com.google.firebase.Timestamp
import kotlinx.parcelize.Parcelize
import kotlinx.parcelize.RawValue

@Parcelize
data class Note(
    val noteId: String = "",
    val title: String = "",
    val subject: String = "",
    val description: String = "",
    val semester: String = "",
    val branch: String = "",
    val price: Int = 0,
    val rating: Float = 0f,
    val imageUrl: String = "",
    val fileUrl: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val userId: String = "",
    val downloadCount: Int = 0,
    var isWishlisted: Boolean = false,
    var status: String = "approved",
    val createdAt: @RawValue Timestamp? = null
) : Parcelable
