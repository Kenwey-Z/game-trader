package com.alejandro.gametrader

import androidx.compose.ui.window.ComposeUIViewController

// El contenedor se crea una sola vez, la primera vez que se abre la app
private val contenedor by lazy { ContenedorApp.crear() }

// Punto de entrada en iOS: el proyecto de Xcode (iosApp) muestra este controlador con la app compartida
fun MainViewController() = ComposeUIViewController { App(contenedor) }
