package com.example.proyreuniones.ui.screens

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyreuniones.ui.components.CircleLogo
import com.example.proyreuniones.ui.components.fieldColors
import com.example.proyreuniones.ui.theme.White

@Composable
// Captura de datos: RegisterScreen()
fun RegisterScreen(
    message: String,
    onBackClick: () -> Unit,
    onRegisterSubmit: (name: String, email: String, password: String) -> Unit
) {
    var newName by remember { mutableStateOf("") }
    var newEmail by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircleLogo()
        Spacer(Modifier.height(18.dp))
        Text("Crear cuenta", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = newName, onValueChange = { newName = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("Nombre") },
            colors = fieldColors(), singleLine = true
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = newEmail, onValueChange = { newEmail = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("Correo") },
            colors = fieldColors(), singleLine = true
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = newPassword, onValueChange = { newPassword = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("Contraseña") },
            colors = fieldColors(), singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = confirmPassword, onValueChange = { confirmPassword = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("Confirmar contraseña") },
            colors = fieldColors(), singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = {
                // Validación del formulario: verificación de coincidencia de contraseñas
                if (newPassword != confirmPassword) {
                    localError = "Las contraseñas no coinciden."
                } else {
                    localError = ""
                    onRegisterSubmit(newName, newEmail, newPassword)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = White, contentColor = Color.DarkGray)
        ) {
            Text("Crear cuenta")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onBackClick, modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = White)
        ) {
            Text("Regresar")
        }
        if (localError.isNotBlank()) {
            Text(localError, color = White, modifier = Modifier.padding(8.dp))
        }
        if (message.isNotBlank()) {
            Text(message, color = White, modifier = Modifier.padding(8.dp))
        }
    }
}
