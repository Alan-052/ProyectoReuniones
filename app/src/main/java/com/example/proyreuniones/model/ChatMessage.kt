package com.example.proyreuniones.model

data class ChatMessage(
    val id: String,
    val senderUid: String,
    val senderName: String,
    val text: String,
    val createdAtMillis: Long = 0L,
    val attachmentUrl: String = "",
    val attachmentType: String = "",
    val attachmentName: String = "",
    /** Miniatura (imagen pequeña) de los videos; vacía en videos antiguos. */
    val thumbnailUrl: String = ""
)
