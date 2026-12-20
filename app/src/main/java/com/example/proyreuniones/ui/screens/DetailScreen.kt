package com.example.proyreuniones.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import coil.compose.AsyncImage
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyreuniones.model.Meeting
import com.example.proyreuniones.ui.theme.Blue
import com.example.proyreuniones.ui.theme.Orange
import com.example.proyreuniones.ui.theme.PaleBlue
import com.example.proyreuniones.ui.theme.White
import java.util.Locale

/** Abre Google Maps con un marcador en la ubicación; si no está instalada, usa el navegador. */
private fun openInGoogleMaps(context: Context, lat: Double, lon: Double, label: String): Boolean {
    val coords = String.format(Locale.US, "%.6f,%.6f", lat, lon)
    val mapsApp = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("geo:0,0?q=$coords(${Uri.encode(label)})")
    ).setPackage("com.google.android.apps.maps")
    return try {
        context.startActivity(mapsApp)
        true
    } catch (_: ActivityNotFoundException) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=$coords"))
            )
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}

@Composable
fun DetailScreen(
    meeting: Meeting?,
    localPhotoPath: String? = null,
    isAdmin: Boolean,
    canDelete: Boolean,
    message: String,
    onDelete: () -> Unit,
    onBack: () -> Unit,
    onLocationClick: (String) -> Unit
) {
    val context = LocalContext.current
    if (meeting == null) {
        // Cambiar el estado durante la composición está prohibido: se hace como efecto.
        LaunchedEffect(Unit) { onBack() }
    } else {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            Text(meeting.title, Modifier.fillMaxWidth().background(White).padding(14.dp), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Box(Modifier.fillMaxWidth().height(190.dp).padding(top = 3.dp).background(White), contentAlignment = Alignment.Center) {
                if (localPhotoPath != null || meeting.imageUrl.isNotBlank()) {
                    AsyncImage(
                        // Primero la foto guardada en el teléfono (Room); si no hay, la de Firebase Storage.
                        model = localPhotoPath?.let { java.io.File(it) } ?: meeting.imageUrl,
                        contentDescription = "Fotografía de ${meeting.title}",
                        modifier = Modifier.fillMaxSize().padding(4.dp),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Text("Esta reunión no tiene fotografía adjunta", color = Color.Gray, textAlign = TextAlign.Center)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp).background(White).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "📍 GPS",
                    Modifier.clickable {
                        // Usa las coordenadas guardadas o, si no hay, las lee del texto "lat, lon"
                        val parts = meeting.location.split(",")
                        val lat = meeting.latitude ?: parts.getOrNull(0)?.trim()?.toDoubleOrNull()
                        val lon = meeting.longitude ?: parts.getOrNull(1)?.trim()?.toDoubleOrNull()
                        val valid = lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0
                        if (!valid || !openInGoogleMaps(context, lat!!, lon!!, meeting.title)) {
                            onLocationClick(meeting.location)
                        }
                    }.padding(8.dp),
                    color = Blue
                )
                Column {
                    Text(meeting.date)
                    Text("${meeting.start} - ${meeting.end}")
                }
            }
            Text("Descripción de la reunión", Modifier.fillMaxWidth().background(White).padding(10.dp), fontWeight = FontWeight.Bold)
            Column(Modifier.weight(1f).fillMaxWidth().background(White).padding(12.dp)) {
                Text(meeting.description)
                Spacer(Modifier.height(12.dp))
                Text("Creada por: ${meeting.creatorName}", color = Color.DarkGray, fontSize = 12.sp)
                if (canDelete && !isAdmin) {
                    Text("Puedes borrar esta reunión porque la creaste tú.", color = Color.DarkGray, fontSize = 12.sp)
                } else if (isAdmin) {
                    Text("Como administrador, puedes borrar cualquier reunión.", color = Color.DarkGray, fontSize = 12.sp)
                }
            }
            if (message.isNotBlank()) Text(message, color = White, fontSize = 12.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (canDelete) {
                    Button(onClick = onDelete, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Orange)) {
                        Text("Borrar reunión")
                    }
                }
                Button(onClick = onBack, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = PaleBlue, contentColor = Color.DarkGray)) {
                    Text("Regresar")
                }
            }
        }
    }
}
