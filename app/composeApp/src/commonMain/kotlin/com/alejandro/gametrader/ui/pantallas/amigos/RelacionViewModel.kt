package com.alejandro.gametrader.ui.pantallas.amigos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.AmigoRepository
import com.alejandro.gametrader.modelo.Relacion
import com.alejandro.gametrader.modelo.RelacionAmistad
import com.alejandro.gametrader.ui.componentes.Mensaje
import com.alejandro.gametrader.ui.componentes.aMensaje
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RelacionUiState(
    // null mientras se carga: entonces no se muestra ningún botón de amistad
    val relacion: Relacion? = null,
    val cambiando: Boolean = false,
    val error: Mensaje? = null,
)

// Relación de amistad con el usuario de un perfil público, y las acciones del botón según el caso:
// enviar solicitud, cancelarla, aceptar la que me ha enviado o dejar de ser amigos
class RelacionViewModel(
    private val usuarioId: Long,
    private val amigos: AmigoRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(RelacionUiState())
    val estado: StateFlow<RelacionUiState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            // Si falla, el perfil se ve igual pero sin el botón de amistad
            runCatching { amigos.relacion(usuarioId) }.onSuccess { relacion -> _estado.update { it.copy(relacion = relacion) } }
        }
    }

    fun enviarSolicitud() = cambiar { amigos.enviarSolicitud(usuarioId) }

    fun aceptar() = cambiar {
        val solicitudId = _estado.value.relacion?.solicitudId ?: return@cambiar amigos.relacion(usuarioId)
        amigos.aceptar(solicitudId)
    }

    // Cancela la solicitud que envié o deja de ser amigos: en los dos casos se borra la relación
    fun eliminar() = cambiar {
        amigos.eliminar(usuarioId)
        Relacion(RelacionAmistad.NINGUNA)
    }

    private fun cambiar(accion: suspend () -> Relacion) {
        if (_estado.value.cambiando) return
        viewModelScope.launch {
            _estado.update { it.copy(cambiando = true, error = null) }
            try {
                val nueva = accion()
                _estado.update { it.copy(relacion = nueva) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update { it.copy(error = e.aMensaje()) }
            } finally {
                _estado.update { it.copy(cambiando = false) }
            }
        }
    }
}
