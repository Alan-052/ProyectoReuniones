package com.example.proyreuniones.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.proyreuniones.R
import com.example.proyreuniones.ui.theme.Blue
import com.example.proyreuniones.ui.theme.White

@Composable
fun CircleLogo() {
    Image(
        painter = painterResource(R.drawable.ic_logo),
        contentDescription = "Logo de System On Time",
        modifier = Modifier.size(100.dp)
    )
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.DarkGray,
    unfocusedTextColor = Color.DarkGray,
    focusedContainerColor = White,
    unfocusedContainerColor = White,
    focusedBorderColor = White,
    unfocusedBorderColor = White,
    focusedLabelColor = Color.DarkGray,
    unfocusedLabelColor = Color.Gray,
    cursorColor = Blue
)

fun monthName(m: Int) = listOf(
    "", "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
    "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
)[m.coerceIn(1, 12)]
