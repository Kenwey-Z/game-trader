package com.alejandro.gametrader

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts

// Punto de entrada en Android: dibuja de borde a borde y muestra la app compartida
class MainActivity : ComponentActivity() {

    // Si el usuario dice que no, la app funciona igual, solo que sin avisos fuera de ella
    private val pedirPermisoAvisos = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val contenedor = (application as GameTraderApplication).contenedor
        setContent { App(contenedor) }
        // Desde Android 13, las notificaciones necesitan permiso. Android solo lo pregunta un par de veces
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pedirPermisoAvisos.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
