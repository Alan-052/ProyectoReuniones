package com.example.proyreuniones.model

data class Meeting(
    val id: String = "",
    val title: String,
    val description: String,
    val date: String,
    val start: String,
    val end: String,
    val image: String = "Imagen de referencia",
    val imageUrl: String = "",
    val location: String = "Ubicación GPS de ejemplo",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val creatorUid: String = "",
    val creatorName: String = "",
    val groupId: String = "general"
)
