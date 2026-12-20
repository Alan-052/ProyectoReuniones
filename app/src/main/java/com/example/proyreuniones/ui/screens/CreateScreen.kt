package com.example.proyreuniones.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.proyreuniones.ui.MeetingFormat
import com.example.proyreuniones.ui.components.fieldColors
import com.example.proyreuniones.ui.theme.PaleBlue
import com.example.proyreuniones.ui.theme.White
import java.util.Calendar

/**
 * Campo de solo lectura que abre un selector (fecha u hora).
 * El toque se captura con una capa transparente encima: un TextField (sobre todo si está
 * readOnly o disabled) no entrega el clic al Modifier.clickable del padre de forma fiable.
 */
@Composable
private fun PickerField(
    value: String,
    label: String,
    placeholder: String,
    icon: ImageVector,
    iconDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            modifier = Modifier.fillMaxWidth(),
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            colors = fieldColors(),
            singleLine = true,
            readOnly = true,
            trailingIcon = { Icon(icon, contentDescription = iconDescription) }
        )
        Box(Modifier.matchParentSize().clickable(onClick = onClick))
    }
}

@Composable
fun CreateScreen(
    title: String,
    onTitleChange: (String) -> Unit,
    description: String,
    onDescriptionChange: (String) -> Unit,
    date: String,
    onDateChange: (String) -> Unit,
    start: String,
    onStartChange: (String) -> Unit,
    end: String,
    onEndChange: (String) -> Unit,
    image: String,
    onPickGallery: () -> Unit,
    onTakePhoto: () -> Unit,
    onChooseLocation: () -> Unit,
    location: String,
    message: String,
    saving: Boolean,
    onCancel: () -> Unit,
    onSubmit: () -> Unit
) {
    val context = LocalContext.current

    fun openDatePicker() {
        val today = Calendar.getInstance()
        val chosen = Calendar.getInstance().apply {
            MeetingFormat.parseDate(date)?.let { time = it }
        }
        // Si la fecha actual del campo ya pasó, el selector se abre en hoy.
        val initial = if (MeetingFormat.isPast(date)) today else chosen
        try {
            DatePickerDialog(
                context,
                { _, year, month, day -> onDateChange(MeetingFormat.formatDate(year, month + 1, day)) },
                initial.get(Calendar.YEAR), initial.get(Calendar.MONTH), initial.get(Calendar.DAY_OF_MONTH)
            ).apply { datePicker.minDate = System.currentTimeMillis() - 1000L }.show()
        } catch (_: Exception) {
            // Si la ventana ya no existe (la pantalla se cerró), no hay nada que mostrar.
        }
    }

    fun openTimePicker(current: String, onSelected: (String) -> Unit) {
        val now = Calendar.getInstance()
        val parts = current.split(":")
        val hour = (parts.getOrNull(0)?.toIntOrNull() ?: now.get(Calendar.HOUR_OF_DAY)).coerceIn(0, 23)
        val minute = (parts.getOrNull(1)?.toIntOrNull() ?: 0).coerceIn(0, 59)
        try {
            TimePickerDialog(
                context,
                { _, selectedHour, selectedMinute -> onSelected(MeetingFormat.formatTime(selectedHour, selectedMinute)) },
                hour, minute, true
            ).show()
        } catch (_: Exception) {
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp)) {
        Text("Crear reunión", color = White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(title, onTitleChange, Modifier.fillMaxWidth(), label = { Text("Título de la reunión") }, colors = fieldColors(), singleLine = true)
        OutlinedTextField(description, onDescriptionChange, Modifier.fillMaxWidth().height(130.dp), label = { Text("Descripción de la reunión") }, colors = fieldColors())
        PickerField(
            value = date,
            label = "Fecha de la reunión",
            placeholder = "Selecciona una fecha",
            icon = Icons.Default.CalendarMonth,
            iconDescription = "Elegir fecha",
            onClick = { openDatePicker() },
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            PickerField(
                value = start,
                label = "Hora inicio",
                placeholder = "Selecciona",
                icon = Icons.Default.AccessTime,
                iconDescription = "Elegir hora de inicio",
                onClick = { openTimePicker(start, onStartChange) },
                modifier = Modifier.weight(1f)
            )
            PickerField(
                value = end,
                label = "Hora de fin",
                placeholder = "Selecciona",
                icon = Icons.Default.AccessTime,
                iconDescription = "Elegir hora de fin",
                onClick = { openTimePicker(end, onEndChange) },
                modifier = Modifier.weight(1f)
            )
        }
        Text("Fotografía de la reunión (opcional)", color = White, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onPickGallery,
                enabled = !saving,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = White, contentColor = Color.DarkGray)
            ) { Text("Elegir de galería") }
            OutlinedButton(
                onClick = onTakePhoto,
                enabled = !saving,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = White, contentColor = Color.DarkGray)
            ) { Text("Tomar foto") }
        }
        if (image.isNotBlank()) {
            Text("Fotografía seleccionada ✓", color = White, modifier = Modifier.padding(vertical = 4.dp))
            AsyncImage(
                model = image,
                contentDescription = "Vista previa de la fotografía",
                modifier = Modifier.fillMaxWidth().height(140.dp),
                contentScale = ContentScale.Fit
            )
        }
        Text("Ubicación de la reunión", color = White, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
        OutlinedButton(
            onClick = onChooseLocation,
            enabled = !saving,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = White, contentColor = Color.DarkGray)
        ) { Text(if (location.isBlank()) "Abrir mapa y elegir ubicación" else "Cambiar ubicación en el mapa") }
        if (location.isNotBlank()) {
            Text("Ubicación seleccionada: $location", color = White, modifier = Modifier.padding(top = 4.dp))
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onCancel,
                enabled = !saving,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = PaleBlue, contentColor = Color.DarkGray)
            ) { Text("Cancelar") }
            Button(
                onClick = onSubmit,
                enabled = !saving,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF6CFF72), contentColor = Color.DarkGray,
                    disabledContainerColor = Color(0xFFB9F5BC), disabledContentColor = Color.Gray
                )
            ) { Text(if (saving) "Guardando..." else "Subir") }
        }
        if (message.isNotBlank()) Text(message, color = White, modifier = Modifier.padding(8.dp))
    }
}
