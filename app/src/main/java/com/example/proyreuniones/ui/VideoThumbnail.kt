package com.example.proyreuniones.ui

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import java.io.ByteArrayOutputStream
import kotlin.math.max

/**
 * Obtiene un cuadro del video (ya guardado en el teléfono) y lo devuelve como JPEG pequeño.
 * Es una operación local y rápida; debe llamarse fuera del hilo principal.
 * Devuelve null si no se pudo leer el video.
 */
fun createVideoThumbnail(context: Context, uri: Uri, maxSide: Int = 480): ByteArray? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        // Medio segundo evita el primer cuadro, que muchas veces es negro; si falla, se usa el inicio.
        val frame = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            ?: return null
        val scale = maxSide.toFloat() / max(frame.width, frame.height)
        val bitmap = if (scale < 1f) {
            Bitmap.createScaledBitmap(frame, (frame.width * scale).toInt().coerceAtLeast(1), (frame.height * scale).toInt().coerceAtLeast(1), true)
        } else frame
        ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
            out.toByteArray()
        }
    } catch (_: Exception) {
        null
    } finally {
        try { retriever.release() } catch (_: Exception) { }
    }
}
