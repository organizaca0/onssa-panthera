package org.onssa.model

data class Contact(
    val id: String,
    val name: String,
    val lastMessage: String,
    val profilePicUrl: String? = null,
    val timestamp: String? = null,
    val unreadCount: Int = 0,
    val isPinned: Boolean = false
)
