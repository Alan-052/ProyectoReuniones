package com.example.proyreuniones.ui.screens

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.proyreuniones.ui.theme.Blue
import com.example.proyreuniones.ui.theme.White

/**
 * Pantalla aparte para ver un video del chat. Mientras está abierta el chat no está en pantalla,
 * así que no compite por memoria ni por red: solo se descarga el video elegido.
 */
@Composable
fun VideoPlayerScreen(videoUrl: String, title: String, onBack: () -> Unit) {
    var loading by remember(videoUrl) { mutableStateOf(true) }
    var failed by remember(videoUrl) { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(Color.Black)) {
        Row(Modifier.fillMaxWidth().background(Blue).padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← Chat", color = White, fontWeight = FontWeight.Bold) }
            Text(title, color = White, modifier = Modifier.weight(1f).padding(end = 12.dp), maxLines = 1)
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    VideoView(context).apply {
                        val controller = MediaController(context)
                        controller.setAnchorView(this)
                        setMediaController(controller)
                        setOnPreparedListener { loading = false; start() }
                        setOnErrorListener { _, _, _ -> loading = false; failed = true; true }
                        setVideoURI(Uri.parse(videoUrl))
                    }
                },
                onRelease = { view -> view.stopPlayback() }
            )
            if (loading && !failed) CircularProgressIndicator(color = White)
            if (failed) Text("No se pudo reproducir el video.\nRevisa tu conexión e inténtalo de nuevo.", color = White, modifier = Modifier.padding(24.dp))
        }
    }
}
