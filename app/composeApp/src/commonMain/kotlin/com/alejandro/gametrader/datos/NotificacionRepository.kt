package com.alejandro.gametrader.datos

import com.alejandro.gametrader.datos.remoto.ClienteApi
import com.alejandro.gametrader.modelo.Notificaciones
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Lo que tengo pendiente. Las pantallas leen [actuales] para pintar los números, y la navegación lo
// actualiza cada pocos segundos y al cambiar de pantalla
class NotificacionRepository(private val api: ClienteApi) {

    private val _actuales = MutableStateFlow(Notificaciones())
    val actuales: StateFlow<Notificaciones> = _actuales.asStateFlow()

    suspend fun consultar(): Notificaciones = api.get("/api/notificaciones")

    // Si falla (por ejemplo, sin conexión), se siguen mostrando los últimos números
    suspend fun actualizar() {
        try {
            _actuales.value = consultar()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    // Al cerrar sesión, los números no deben pasar a la siguiente cuenta
    fun limpiar() {
        _actuales.value = Notificaciones()
    }
}
