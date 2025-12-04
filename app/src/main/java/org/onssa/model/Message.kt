package org.onssa.model

import java.util.UUID

enum class MessageStatus {
    Inflight, Sent, Read
}

data class Message(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isFromMe: Boolean,
    val timestamp: String,
    val status: MessageStatus = MessageStatus.Inflight
)
