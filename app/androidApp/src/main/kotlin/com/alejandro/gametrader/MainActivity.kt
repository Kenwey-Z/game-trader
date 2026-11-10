package com.alejandro.gametrader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

// Punto de entrada en Android: dibuja de borde a borde y muestra la app compartida
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val contenedor = (application as GameTraderApplication).contenedor
        setContent { App(contenedor) }
    }
}
