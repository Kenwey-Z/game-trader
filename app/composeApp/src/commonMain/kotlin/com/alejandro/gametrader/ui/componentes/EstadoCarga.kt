package com.alejandro.gametrader.ui.componentes

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope

// Estado de unos datos que se cargan de la API. Cada pantalla pinta uno de los tres casos;
// el caso "vacío" es un Contenido con una lista vacía
sealed interface EstadoCarga<out T> {
    data object Cargando : EstadoCarga<Nothing>
    data class Contenido<T>(val datos: T) : EstadoCarga<T>
    data class Error(val mensaje: Mensaje) : EstadoCarga<Nothing>
}

// Ejecuta una carga y devuelve su resultado como EstadoCarga. Si la carga se cancela (por ejemplo,
// porque el usuario cambia de filtro antes de que termine), la cancelación se deja pasar.
// La carga va dentro de coroutineScope para que pueda pedir varias cosas a la vez con async: si una falla, el error
// sale por aquí y se convierte en EstadoCarga.Error. Sin él, el error de un async llegaría también a la corrutina
// del ViewModel, que no lo captura, y cerraría la app
suspend fun <T> cargarEstado(
    porCodigo: Map<Int, org.jetbrains.compose.resources.StringResource> = emptyMap(),
    carga: suspend CoroutineScope.() -> T,
): EstadoCarga<T> = try {
    EstadoCarga.Contenido(coroutineScope { carga() })
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    EstadoCarga.Error(e.aMensaje(porCodigo))
}
