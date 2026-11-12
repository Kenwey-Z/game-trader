package com.alejandro.gametrader.ui.pantallas.amigos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.AmigoRepository
import com.alejandro.gametrader.modelo.SolicitudAmistad
import com.alejandro.gametrader.modelo.Vendedor
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.Mensaje
import com.alejandro.gametrader.ui.componentes.aMensaje
import com.alejandro.gametrader.ui.componentes.cargarEstado
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Lo que muestra la pantalla de amigos: primero las solicitudes por responder y después los amigos
data class DatosAmigos(
    val solicitudes: List<SolicitudAmistad>,
    val amigos: List<Vendedor>,
)

data class AmigosUiState(
    val datos: EstadoCarga<DatosAmigos> = EstadoCarga.Cargando,
    // Id de la solicitud o del amigo con una acción en marcha, para desactivar sus botones
    val respondiendo: Long? = null,
    val errorAccion: Mensaje? = null,
)

// Pantalla "Amigos" del perfil: aceptar o rechazar solicitudes y dejar de ser amigo de alguien
class AmigosViewModel(private val amigos: AmigoRepository) : ViewModel() {

    private val _estado = MutableStateFlow(AmigosUiState())
    val estado: StateFlow<AmigosUiState> = _estado.asStateFlow()

    init {
        cargar()
    }

    // Las dos listas se piden a la vez
    fun cargar() {
        viewModelScope.launch {
            if (_estado.value.datos !is EstadoCarga.Contenido) _estado.update { it.copy(datos = EstadoCarga.Cargando) }
            val resultado = cargarEstado {
                val solicitudes = async { amigos.solicitudes() }
                val lista = async { amigos.amigos() }
                DatosAmigos(solicitudes.await(), lista.await())
            }
            _estado.update { it.copy(datos = resultado) }
        }
    }

    fun aceptar(solicitud: SolicitudAmistad) = accion(solicitud.id) { amigos.aceptar(solicitud.id) }

    fun rechazar(solicitud: SolicitudAmistad) = accion(solicitud.id) { amigos.rechazar(solicitud.id) }

    fun eliminar(amigo: Vendedor) = accion(amigo.id) { amigos.eliminar(amigo.id) }

    // Hace la acción y, si sale bien, vuelve a cargar las listas para que se vea el cambio
    private fun accion(id: Long, bloque: suspend () -> Unit) {
        if (_estado.value.respondiendo != null) return
        viewModelScope.launch {
            _estado.update { it.copy(respondiendo = id, errorAccion = null) }
            try {
                bloque()
                val actualizado = cargarEstado { DatosAmigos(amigos.solicitudes(), amigos.amigos()) }
                _estado.update { it.copy(datos = actualizado) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update { it.copy(errorAccion = e.aMensaje()) }
            } finally {
                _estado.update { it.copy(respondiendo = null) }
            }
        }
    }
}
