package com.alejandro.gametrader.ui.navegacion

import androidx.navigation.NavHostController
import androidx.navigation.NavGraph.Companion.findStartDestination

// Cambia a una sección del menú y abre su pantalla principal. Cada sección conserva su estado (scroll, filtros...)
// y no se apilan pantallas repetidas. Si la sección se dejó en una pantalla secundaria (un anuncio, Ajustes...), se
// vuelve a su pantalla principal: el menú lateral del ordenador se ve también en esas pantallas, y pulsar una
// sección tiene que llevar siempre a ella
internal fun NavHostController.irASeccion(seccion: Seccion) {
    navigate(seccion.ruta) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
    popBackStack(seccion.ruta, inclusive = false)
}

// Etiqueta de cada botón del menú (lateral o flotante), con la que las pruebas lo encuentran para pulsarlo
fun etiquetaMenu(seccion: Seccion): String = "menu_${seccion.name}"
