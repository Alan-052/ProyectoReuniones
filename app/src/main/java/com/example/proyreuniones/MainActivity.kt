package com.example.proyreuniones

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.proyreuniones.ui.ReunionesApp
import com.example.proyreuniones.ui.theme.ProyReunionesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ProyReunionesTheme(dynamicColor = false) {
                ReunionesApp()
            }
        }
    }
}
