package com.example.proyreuniones.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.proyreuniones.ui.components.CircleLogo
import com.example.proyreuniones.ui.components.fieldColors
import com.example.proyreuniones.ui.theme.White

@Composable
fun LoginScreen(
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    message: String,
    onLoginClick: () -> Unit,
    onRegisterClick: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircleLogo()
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            email,
            onEmailChange,
            Modifier.fillMaxWidth(),
            label = { Text("Correo") },
            singleLine = true,
            colors = fieldColors()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            password,
            onPasswordChange,
            Modifier.fillMaxWidth(),
            label = { Text("Contraseña") },
            singleLine = true,
            colors = fieldColors(),
            visualTransformation = PasswordVisualTransformation()
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onLoginClick,
            colors = ButtonDefaults.buttonColors(containerColor = White, contentColor = Color.DarkGray),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Iniciar sesión")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onRegisterClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = White)
        ) {
            Text("Crear cuenta")
        }
        if (message.isNotBlank()) {
            Text(message, color = White, textAlign = TextAlign.Center, modifier = Modifier.padding(8.dp))
        }
    }
}
