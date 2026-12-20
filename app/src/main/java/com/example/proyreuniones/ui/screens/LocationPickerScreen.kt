package com.example.proyreuniones.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.example.proyreuniones.ui.theme.PaleBlue
import com.example.proyreuniones.ui.theme.White
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import java.io.File
import java.util.Locale

private val DEFAULT_CENTER = GeoPoint(19.4326, -99.1332)

// Mapa base de calles de Esri: gratuito y sin API key (el servidor usa el orden z/y/x).
private val TILE_SOURCE = object : OnlineTileSourceBase(
    "EsriWorldStreetMap", 0, 19, 256, ".png",
    arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/"),
    "Tiles © Esri — Source: Esri, HERE, Garmin, © OpenStreetMap contributors"
) {
    override fun getTileURLString(pMapTileIndex: Long): String =
        baseUrl + MapTileIndex.getZoom(pMapTileIndex) + "/" +
            MapTileIndex.getY(pMapTileIndex) + "/" + MapTileIndex.getX(pMapTileIndex)
}

/** Estado de la búsqueda GPS: permite cancelarla y ignorar respuestas tardías. */
private class GpsRequest {
    @Volatile var disposed = false
    var cancellation: CancellationSignal? = null
    var legacyListener: LocationListener? = null
}

/** Guarda las capas dibujadas en el mapa para poder reemplazarlas. */
private class MapLayers {
    var selected: Marker? = null
    var gpsDot: Marker? = null
    var gpsCircle: Polygon? = null
}

@Composable
fun LocationPickerScreen(
    onConfirm: (String) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    var coordinates by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Toca el mapa para elegir el punto o pulsa «Mi GPS».") }
    val layers = remember { MapLayers() }
    val gps = remember { GpsRequest() }

    // Mapa nativo (osmdroid). El user-agent propio evita que OpenStreetMap bloquee las teselas.
    val mapView = remember {
        Configuration.getInstance().apply {
            userAgentValue = "ProyReuniones/1.0 (Android; app de reuniones)"
            osmdroidBasePath = File(context.cacheDir, "osmdroid")
            osmdroidTileCache = File(context.cacheDir, "osmdroid/tiles")
        }
        MapView(context).apply {
            setTileSource(TILE_SOURCE)
            setTilesScaledToDpi(true)
            setMultiTouchControls(true)
            minZoomLevel = 3.0
            controller.setZoom(5.0)
            controller.setCenter(DEFAULT_CENTER)
        }
    }

    // Ciclo de vida del mapa
    val lifecycleOwner = context as? LifecycleOwner
    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        mapView.onResume()
        onDispose {
            // Cancela cualquier búsqueda de GPS pendiente: si su respuesta llegara con el mapa ya
            // destruido, intentaría dibujar sobre una vista liberada y cerraría la app.
            gps.disposed = true
            try { gps.cancellation?.cancel() } catch (_: Exception) {}
            gps.legacyListener?.let { listener ->
                try {
                    (context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager)?.removeUpdates(listener)
                } catch (_: Exception) {}
            }
            lifecycleOwner?.lifecycle?.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    fun applyLocation(lat: Double, lon: Double, label: String) {
        if (lat !in -90.0..90.0 || lon !in -180.0..180.0) {
            status = "Las coordenadas recibidas no son válidas."
            return
        }
        coordinates = String.format(Locale.US, "%.6f, %.6f", lat, lon)
        status = label

        val point = GeoPoint(lat, lon)
        layers.selected?.let { mapView.overlays.remove(it) }
        val marker = Marker(mapView).apply {
            position = point
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            infoWindow = null
        }
        mapView.overlays.add(marker)
        layers.selected = marker

        mapView.controller.animateTo(point)
        if (mapView.zoomLevelDouble < 14.0) mapView.controller.setZoom(16.0)
        mapView.invalidate()
    }

    fun showGps(lat: Double, lon: Double, accuracy: Float) {
        val point = GeoPoint(lat, lon)
        layers.gpsCircle?.let { mapView.overlays.remove(it) }
        layers.gpsDot?.let { mapView.overlays.remove(it) }
        layers.gpsCircle = null

        if (accuracy > 0f) {
            val circle = Polygon(mapView).apply {
                points = Polygon.pointsAsCircle(point, accuracy.toDouble())
                fillPaint.color = AndroidColor.argb(32, 23, 105, 170)
                outlinePaint.color = AndroidColor.rgb(23, 105, 170)
                outlinePaint.strokeWidth = 3f
                infoWindow = null
            }
            mapView.overlays.add(circle)
            layers.gpsCircle = circle
        }

        val dotDrawable = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(AndroidColor.rgb(23, 105, 170))
            setStroke(6, AndroidColor.WHITE)
            setSize(48, 48)
        }
        val dot = Marker(mapView).apply {
            position = point
            icon = dotDrawable
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            infoWindow = null
        }
        mapView.overlays.add(dot)
        layers.gpsDot = dot
    }

    fun onGpsFix(location: Location) {
        if (gps.disposed) return
        showGps(location.latitude, location.longitude, if (location.hasAccuracy()) location.accuracy else 0f)
        applyLocation(location.latitude, location.longitude, "Ubicación GPS obtenida.")
    }

    fun locateWithGps() {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) {
            status = "Necesito permiso de ubicación para consultar el GPS."
            return
        }
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val provider = when {
            fine && manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> null
        }
        if (provider == null) {
            status = "Activa la ubicación del dispositivo e inténtalo de nuevo."
            return
        }
        status = "Buscando tu ubicación..."
        try {
            @Suppress("MissingPermission")
            manager.getLastKnownLocation(provider)?.let { onGpsFix(it) }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                gps.cancellation?.cancel()
                val signal = CancellationSignal()
                gps.cancellation = signal
                @Suppress("MissingPermission")
                manager.getCurrentLocation(provider, signal, ContextCompat.getMainExecutor(context)) { location ->
                    if (!gps.disposed) {
                        if (location != null) onGpsFix(location)
                        else if (coordinates.isBlank()) {
                            status = "No se pudo obtener el GPS. Puedes elegir el punto tocando el mapa."
                        }
                    }
                }
            } else {
                gps.legacyListener?.let { old ->
                    try { manager.removeUpdates(old) } catch (_: Exception) {}
                }
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        onGpsFix(location)
                    }
                    @Deprecated("Deprecated in Android")
                    override fun onStatusChanged(provider: String?, statusCode: Int, extras: android.os.Bundle?) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {}
                }
                gps.legacyListener = listener
                @Suppress("MissingPermission", "DEPRECATION")
                manager.requestSingleUpdate(provider, listener, context.mainLooper)
            }
        } catch (_: SecurityException) {
            status = "No se concedió el permiso de ubicación."
        } catch (_: Exception) {
            status = "No se pudo obtener el GPS. Puedes elegir el punto tocando el mapa."
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.values.any { it }) locateWithGps()
        else status = "Permiso denegado. Puedes seleccionar el lugar manualmente en el mapa."
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Text("Ubicación de la reunión", color = White, fontSize = 23.sp)
        Text(status, color = White, modifier = Modifier.padding(vertical = 8.dp))
        AndroidView(
            modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds(),
            factory = {
                // Un toque en el mapa selecciona el punto
                val tapReceiver = object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                        applyLocation(p.latitude, p.longitude, "Punto seleccionado en el mapa.")
                        return true
                    }
                    override fun longPressHelper(p: GeoPoint): Boolean = false
                }
                mapView.overlays.add(0, MapEventsOverlay(tapReceiver))
                mapView.overlays.add(CopyrightOverlay(context))
                mapView.layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                mapView
            }
        )
        Text(
            if (coordinates.isBlank()) "Aún no has seleccionado una ubicación."
            else "Coordenadas: $coordinates",
            color = White,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    if (fine || coarse) locateWithGps()
                    else permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = White, contentColor = Color.DarkGray)
            ) { Text("📍 Mi GPS") }
            Button(
                onClick = onCancel,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = PaleBlue, contentColor = Color.DarkGray)
            ) { Text("Cancelar") }
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { if (coordinates.isNotBlank()) onConfirm(coordinates) },
            enabled = coordinates.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6CFF72), contentColor = Color.DarkGray)
        ) { Text("Usar esta ubicación") }
    }
}
