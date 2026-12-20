package com.example.proyreuniones.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.proyreuniones.model.ChatMessage
import com.example.proyreuniones.model.Meeting
import com.example.proyreuniones.ui.theme.Blue
import com.example.proyreuniones.ui.theme.PaleBlue
import com.example.proyreuniones.ui.theme.White

@Composable
fun HomeScreen(
    meetings: List<Meeting>, chatMessages: List<ChatMessage>, currentUid: String,
    currentName: String, message: String, groupTitle: String, onOpenGroups: () -> Unit, onOpenGeneral: () -> Unit, onLogout: () -> Unit,
    onNavigateToList: () -> Unit, onSendMessage: (String) -> Unit,
    onPickGallery: () -> Unit,
    onPickCamera: () -> Unit,
    onRecordVideo: () -> Unit,
    onOpenVideo: (url: String, title: String) -> Unit,
    // El estado de la lista vive fuera para conservar la posición al volver de ver un video.
    listState: LazyListState,
    scrolledCount: Int,
    onScrolled: (Int) -> Unit
) {
    var chat by remember { mutableStateOf("") }
    var showAttachmentMenu by remember { mutableStateOf(false) }
    // Solo baja al último mensaje cuando llegan mensajes nuevos, no al regresar del reproductor.
    LaunchedEffect(chatMessages.size) {
        if (chatMessages.isNotEmpty() && chatMessages.size != scrolledCount) {
            listState.animateScrollToItem(chatMessages.lastIndex)
            onScrolled(chatMessages.size)
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().background(Blue).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("◉", color = White, fontSize = 28.sp); Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(if (groupTitle == "General") "Chat general" else "Grupo: $groupTitle", color = White, fontWeight = FontWeight.Bold)
                Text(currentName, color = White.copy(alpha = 0.85f), fontSize = 12.sp)
            }
            TextButton(onClick = onOpenGroups) { Text("Grupos", color = White) }
            if (groupTitle != "General") TextButton(onClick = onOpenGeneral) { Text("General", color = White) }
            TextButton(onClick = onLogout) { Text("Salir", color = White) }
        }
        Row(Modifier.fillMaxWidth().background(White).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Próxima reunión", fontWeight = FontWeight.Bold)
                Text(meetings.minByOrNull { it.date }?.let { "${it.title} · ${it.date}" } ?: "Sin reuniones")
            }
            Button(onClick = onNavigateToList, colors = ButtonDefaults.buttonColors(containerColor = Blue)) { Text("Todas las reuniones", fontSize = 11.sp) }
        }
        if (message.isNotBlank()) Text(message, color = Color.DarkGray, fontSize = 12.sp,
            modifier = Modifier.fillMaxWidth().background(White).padding(horizontal = 12.dp, vertical = 5.dp))

        if (chatMessages.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFFF8FBFF)).padding(20.dp), contentAlignment = Alignment.Center) {
                Text("Aún no hay mensajes. ¡Escribe el primero o adjunta una imagen o video!", color = Color.DarkGray)
            }
        } else {
            LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth().background(Color(0xFFF8FBFF)).padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(chatMessages, key = { it.id }) { item ->
                    val own = item.senderUid == currentUid
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (own) Alignment.End else Alignment.Start) {
                        Text(if (own) "Tú" else item.senderName, fontSize = 11.sp, color = Color.DarkGray, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                        Surface(color = if (own) Color(0xFFB9DCC4) else PaleBlue,
                            shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = if (own) 14.dp else 3.dp, bottomEnd = if (own) 3.dp else 14.dp),
                            modifier = Modifier.widthIn(max = 300.dp)) {
                            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (item.text.isNotBlank()) Text(item.text, color = Color(0xFF202124))
                                when {
                                    item.attachmentUrl.isBlank() -> Unit
                                    item.attachmentType.startsWith("image/") -> AsyncImage(
                                        model = item.attachmentUrl, contentDescription = item.attachmentName.ifBlank { "Imagen adjunta al chat" },
                                        modifier = Modifier.widthIn(max = 260.dp).heightIn(max = 260.dp).fillMaxWidth())
                                    item.attachmentType.startsWith("video/") -> {
                                        // Solo una imagen con un símbolo de play: el video NO se carga en el chat.
                                        Box(
                                            modifier = Modifier.width(220.dp).height(150.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xFF263238))
                                                .clickable { onOpenVideo(item.attachmentUrl, if (own) "Tu video" else "Video de ${item.senderName}") },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (item.thumbnailUrl.isNotBlank()) AsyncImage(
                                                model = item.thumbnailUrl, contentDescription = "Vista previa del video",
                                                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                            Box(Modifier.size(52.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
                                                Icon(Icons.Filled.PlayArrow, contentDescription = "Reproducir video", tint = Color.White, modifier = Modifier.size(34.dp))
                                            }
                                            Text("VIDEO", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                                modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
                                                    .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                                                    .padding(horizontal = 5.dp, vertical = 1.dp))
                                        }
                                    }
                                    else -> Text("Archivo adjunto: ${item.attachmentName}", color = Color.DarkGray)
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().background(White).imePadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = chat, onValueChange = { if (it.length <= 1000) chat = it }, modifier = Modifier.weight(1f),
                placeholder = { Text("Escribe un mensaje...") }, singleLine = false, maxLines = 4)
            Spacer(Modifier.width(4.dp))
            Box {
                IconButton(onClick = { showAttachmentMenu = true }) { Text("＋", fontSize = 24.sp, color = Blue) }
                DropdownMenu(
                    expanded = showAttachmentMenu,
                    onDismissRequest = { showAttachmentMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Foto o video de galería") },
                        onClick = {
                            showAttachmentMenu = false
                            onPickGallery()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Tomar foto") },
                        onClick = {
                            showAttachmentMenu = false
                            onPickCamera()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Grabar video") },
                        onClick = {
                            showAttachmentMenu = false
                            onRecordVideo()
                        }
                    )
                }
            }
            Button(onClick = { val text = chat.trim(); if (text.isNotEmpty()) { onSendMessage(text); chat = "" } },
                enabled = chat.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = Blue)) { Text("➤") }
        }
    }
}
