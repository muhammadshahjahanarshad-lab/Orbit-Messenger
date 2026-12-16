package com.orbitmessenger.app.data

data class Conversation(
    val id: String,
    val name: String,
    val message: String,
    val time: String,
    val unread: Int = 0,
    val online: Boolean = false,
    val peerId: String = "",
    val updatedAtMillis: Long = 0
)

data class ChatMessage(
    val id: String,
    val text: String,
    val senderId: String,
    val time: String
)

data class Room(
    val id: String,
    val title: String,
    val category: String,
    val listeners: Int,
    val isLive: Boolean = true
)
