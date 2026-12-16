package com.orbitmessenger.app.data

data class Conversation(
    val id: String,
    val name: String,
    val message: String,
    val time: String,
    val unread: Int = 0,
    val online: Boolean = false
)

data class ChatMessage(
    val id: String,
    val text: String,
    val sentByMe: Boolean,
    val time: String
)

data class Room(
    val id: String,
    val title: String,
    val category: String,
    val listeners: Int,
    val isLive: Boolean = true
)
