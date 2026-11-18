package com.alejandro.gametrader.ui.navegacion

import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController

// Reglas para moverse por la app con el menú y entre pantallas. Están juntas aquí para que se cumplan igual en el
// menú lateral del ordenador y en el flotante del móvil, y para poder probarlas

// Lo que marca el menú: la sección a la que pertenece la pantalla abierta, o Ajustes
data class MarcaMenu(val seccion: Seccion?, val ajustes: Boolean)

// Busca en la pila de pantallas, desde la de arriba, la primera que sea una sección o Ajustes: a esa pertenece la
// pantalla abierta. Así, un anuncio abierto desde Inicio marca Inicio, y Cambiar contraseña (que se abre desde
// Ajustes) marca Ajustes y ninguna sección
fun marcaDelMenu(pila: List<NavBackStackEntry>): MarcaMenu {
    for (entrada in pila.asReversed()) {
        val destino = entrada.destination
        if (destino.hierarchy.any { it.hasRoute(RutaAjustes::class) }) return MarcaMenu(seccion = null, ajustes = true)
        Seccion.entries.firstOrNull { seccion -> destino.hierarchy.any { it.hasRoute(seccion.ruta::class) } }
            ?.let { return MarcaMenu(seccion = it, ajustes = false) }
    }
    return MarcaMenu(seccion = null, ajustes = false)
}

// Cambia a una sección del menú y abre su pantalla principal. Al cambiar de sección, cada una conserva su estado
// (scroll, filtros...) y, si se dejó en una pantalla secundaria, se vuelve a su pantalla principal. Pulsar la sección
// en la que ya se está la abre desde el principio (el Buzón, en su pestaña de siempre y sin ningún chat abierto)
internal fun NavHostController.irASeccion(seccion: Seccion) {
    val pila = currentBackStack.value
    if (marcaDelMenu(pila).seccion == seccion) {
        popBackStack(seccion.ruta, inclusive = true)
        navigate(seccion.ruta)
        return
    }
    navigate(seccion.ruta) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
    popBackStack(seccion.ruta, inclusive = false)
}

// Ajustes desde el menú lateral: se comporta como una sección más y no se apila encima de la pantalla en la que se
// estaba. Si ya se está en Ajustes, se vuelve a su pantalla principal
internal fun NavHostController.irAAjustes() {
    navigate(RutaAjustes) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
    }
    popBackStack(RutaAjustes, inclusive = false)
}

// Abre una pantalla secundaria. Si ya está abierta más abajo en la pila (por ejemplo, perfil → chat → perfil), se
// vuelve a ella en lugar de apilar otra igual: así, al ir hacia atrás, no se entra en bucle
internal fun <T : Any> NavHostController.abrir(ruta: T) {
    if (!popBackStack(ruta, inclusive = false)) navigate(ruta) { launchSingleTop = true }
}

// Etiqueta de cada botón del menú (lateral o flotante), con la que las pruebas lo encuentran para pulsarlo
fun etiquetaMenu(seccion: Seccion): String = "menu_${seccion.name}"

// Etiqueta del botón de Ajustes del menú lateral, para las pruebas
const val ETIQUETA_MENU_AJUSTES = "menu_AJUSTES"
