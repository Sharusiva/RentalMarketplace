package com.example.rentalmarketplace

// The photo bytes are not kept here. Lists of messages only carry
data class Message(
    val id: Int,
    val propertyId: Int,
    val senderId: Int,
    val receiverId: Int,
    val body: String,
    val sentAt: Long,
    val hasImage: Boolean = false,
    // When the receiver opened it; null means not read yet.
    val readAt: Long? = null,
    // Voice message; the audio bytes are fetched separately, like photos.
    val hasAudio: Boolean = false,
    val audioDurationMs: Long = 0
)

// messages in it the current user has not read yet.
data class InboxItem(
    val latestMessage: Message,
    val unreadCount: Int
)
