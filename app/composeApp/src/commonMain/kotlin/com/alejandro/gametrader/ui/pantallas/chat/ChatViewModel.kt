package com.alejandro.gametrader.ui.pantallas.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.ChatRepository
import com.alejandro.gametrader.datos.EstadoSesion
import com.alejandro.gametrader.datos.SesionRepository
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.MensajeChat
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.Mensaje
import com.alejandro.gametrader.ui.componentes.aMensaje
import com.alejandro.gametrader.ui.componentes.cargarEstado
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Cada cuánto pide la pantalla del chat los mensajes nuevos mientras está abierta
const val INTERVALO_ACTUALIZACION_CHAT_MS = 3_000L

const val MAXIMO_CARACTERES_MENSAJE = 1000

data class ChatUiState(
    val mensajes: EstadoCarga<List<MensajeChat>> = EstadoCarga.Cargando,
    val texto: String = "",
    val errorTexto: ErrorCampo? = null,
    val enviando: Boolean = false,
    // Error al enviar: el mensaje no se pierde, se queda escrito para volver a intentarlo
    val errorEnvio: Mensaje? = null,
)

// Conversación con otro usuario. Al abrirse pide a la API la conversación (o la crea) y sus mensajes;
// después, la pantalla llama a traerNuevos() cada pocos segundos mientras está visible
class ChatViewModel(
    private val otroUsuarioId: Long,
    private val chat: ChatRepository,
    sesion: SesionRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(ChatUiState())
    val estado: StateFlow<ChatUiState> = _estado.asStateFlow()

    // Mi id, para pintar mis mensajes a la derecha y los del otro a la izquierda
    val miId: Long? = (sesion.estado.value as? EstadoSesion.Iniciada)?.usuario?.id

    private var conversacionId: Long? = null

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(mensajes = EstadoCarga.Cargando) }
            val resultado = cargarEstado {
                val conversacion = chat.abrirCon(otroUsuarioId)
                conversacionId = conversacion.id
                chat.mensajes(conversacion.id)
            }
            _estado.update { it.copy(mensajes = resultado) }
        }
    }

    // Pide solo los mensajes posteriores al último que ya hay. Si falla (por ejemplo, sin conexión),
    // no se muestra nada: se volverá a intentar en la siguiente vuelta
    fun traerNuevos() {
        val id = conversacionId ?: return
        val actuales = (_estado.value.mensajes as? EstadoCarga.Contenido)?.datos ?: return
        viewModelScope.launch {
            try {
                val nuevos = chat.mensajes(id, actuales.lastOrNull()?.id ?: 0)
                if (nuevos.isNotEmpty()) anadir(nuevos)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Sin conexión: se reintenta solo en la siguiente vuelta
            }
        }
    }

    fun cambiarTexto(texto: String) = _estado.update { it.copy(texto = texto, errorTexto = null, errorEnvio = null) }

    fun enviar() {
        val actual = _estado.value
        val id = conversacionId ?: return
        if (actual.enviando || actual.texto.isBlank()) return
        if (actual.texto.trim().length > MAXIMO_CARACTERES_MENSAJE) {
            _estado.update { it.copy(errorTexto = ErrorCampo.DEMASIADO_LARGO) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(enviando = true, errorEnvio = null) }
            try {
                val enviado = chat.enviar(id, actual.texto)
                anadir(listOf(enviado))
                _estado.update { it.copy(texto = "") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update { it.copy(errorEnvio = e.aMensaje()) }
            } finally {
                _estado.update { it.copy(enviando = false) }
            }
        }
    }

    // Añade mensajes sin repetir ninguno (un mensaje recién enviado también llega en la siguiente consulta)
    private fun anadir(nuevos: List<MensajeChat>) = _estado.update { estado ->
        val actuales = (estado.mensajes as? EstadoCarga.Contenido)?.datos.orEmpty()
        estado.copy(mensajes = EstadoCarga.Contenido((actuales + nuevos).distinctBy { it.id }.sortedBy { it.id }))
    }
}
