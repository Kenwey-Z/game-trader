package com.alejandro.gametrader.ui.pantallas.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.ChatRepository
import com.alejandro.gametrader.datos.EstadoSesion
import com.alejandro.gametrader.datos.OfertaRepository
import com.alejandro.gametrader.datos.SesionRepository
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.Limites
import com.alejandro.gametrader.modelo.MensajeChat
import com.alejandro.gametrader.modelo.Oferta
import com.alejandro.gametrader.modelo.Vendedor
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_contraoferta_igual
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.Mensaje
import com.alejandro.gametrader.ui.componentes.aMensaje
import com.alejandro.gametrader.ui.componentes.cargarEstado
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Cada cuánto pide la pantalla del chat los mensajes nuevos mientras está abierta
const val INTERVALO_ACTUALIZACION_CHAT_MS = 3_000L

data class ChatUiState(
    val mensajes: EstadoCarga<List<MensajeChat>> = EstadoCarga.Cargando,
    // Con quién es la conversación (para su foto en la barra de arriba). Llega al abrirla
    val otroUsuario: Vendedor? = null,
    val texto: String = "",
    val errorTexto: ErrorCampo? = null,
    val enviando: Boolean = false,
    // Error al enviar: el mensaje no se pierde, se queda escrito para volver a intentarlo
    val errorEnvio: Mensaje? = null,
    // Id de la oferta que se está aceptando o rechazando desde el chat, para desactivar sus botones
    val respondiendo: Long? = null,
    val errorOferta: Mensaje? = null,
    // Oferta a la que estoy escribiendo una contraoferta (diálogo abierto), y su error
    val contraofertando: Oferta? = null,
    val errorContraoferta: Mensaje? = null,
)

// Conversación con otro usuario. Al abrirse pide a la API la conversación (o la crea) y sus mensajes;
// después, la pantalla llama a traerNuevos() cada pocos segundos mientras está visible. Las ofertas entre los
// dos aparecen como tarjetas, y el vendedor las puede aceptar o rechazar desde aquí
class ChatViewModel(
    private val otroUsuarioId: Long,
    private val chat: ChatRepository,
    private val ofertas: OfertaRepository,
    sesion: SesionRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(ChatUiState())
    val estado: StateFlow<ChatUiState> = _estado.asStateFlow()

    // Mi id, para pintar mis mensajes a la derecha y los del otro a la izquierda
    val miId: Long? = (sesion.estado.value as? EstadoSesion.Iniciada)?.usuario?.id

    private var conversacionId: Long? = null

    // Avisa a la pantalla de que se ha aceptado una oferta, para que suene el sonido una sola vez
    private val _ofertaAceptada = Channel<Unit>(Channel.CONFLATED)
    val ofertaAceptada: Flow<Unit> = _ofertaAceptada.receiveAsFlow()

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(mensajes = EstadoCarga.Cargando) }
            val resultado = cargarEstado {
                val conversacion = chat.abrirCon(otroUsuarioId)
                conversacionId = conversacion.id
                _estado.update { it.copy(otroUsuario = conversacion.otroUsuario) }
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
        if (actual.texto.trim().length > Limites.MENSAJE) {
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
    // Los mensajes nuevos traen el estado más reciente de sus ofertas: se copia también a las tarjetas
    // anteriores de esas ofertas, para que dejen de mostrar los botones si ya está respondida
    private fun anadir(nuevos: List<MensajeChat>) = _estado.update { estado ->
        val actuales = (estado.mensajes as? EstadoCarga.Contenido)?.datos.orEmpty()
        val todos = (actuales + nuevos).distinctBy { it.id }.sortedBy { it.id }
        estado.copy(mensajes = EstadoCarga.Contenido(conOfertasAlDia(todos, nuevos.mapNotNull { it.oferta })))
    }

    // Aceptar o rechazar se pide con confirmación en la pantalla. La API deja el aviso en el chat, que llega
    // con traerNuevos(); mientras tanto, la tarjeta se actualiza con la respuesta
    fun aceptar(oferta: Oferta) = responder(oferta) {
        val aceptada = ofertas.aceptar(oferta.id)
        _ofertaAceptada.trySend(Unit)
        aceptada
    }

    fun rechazar(oferta: Oferta) = responder(oferta) { ofertas.rechazar(oferta.id) }

    fun abrirContraoferta(oferta: Oferta) = _estado.update { it.copy(contraofertando = oferta, errorContraoferta = null) }

    fun cerrarContraoferta() = _estado.update { it.copy(contraofertando = null, errorContraoferta = null) }

    // Si falla, el diálogo se queda abierto con el error dentro. 400: el precio es igual al de la oferta
    fun contraofertar(importe: Double) {
        val oferta = _estado.value.contraofertando ?: return
        if (_estado.value.respondiendo != null) return
        viewModelScope.launch {
            _estado.update { it.copy(respondiendo = oferta.id, errorContraoferta = null) }
            try {
                val actualizada = ofertas.contraofertar(oferta.id, importe)
                _estado.update { estado ->
                    val lista = (estado.mensajes as? EstadoCarga.Contenido)?.datos.orEmpty()
                    estado.copy(contraofertando = null, mensajes = EstadoCarga.Contenido(conOfertasAlDia(lista, listOf(actualizada))))
                }
                traerNuevos()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update { it.copy(errorContraoferta = e.aMensaje(mapOf(400 to Res.string.error_contraoferta_igual))) }
            } finally {
                _estado.update { it.copy(respondiendo = null) }
            }
        }
    }

    private fun responder(oferta: Oferta, accion: suspend () -> Oferta) {
        if (_estado.value.respondiendo != null) return
        viewModelScope.launch {
            _estado.update { it.copy(respondiendo = oferta.id, errorOferta = null) }
            try {
                val respondida = accion()
                _estado.update { estado ->
                    val lista = (estado.mensajes as? EstadoCarga.Contenido)?.datos ?: return@update estado
                    estado.copy(mensajes = EstadoCarga.Contenido(conOfertasAlDia(lista, listOf(respondida))))
                }
                traerNuevos()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update { it.copy(errorOferta = e.aMensaje()) }
            } finally {
                _estado.update { it.copy(respondiendo = null) }
            }
        }
    }
}

// Cambia la oferta de cada mensaje por su versión más reciente, si está entre las recibidas
private fun conOfertasAlDia(mensajes: List<MensajeChat>, recientes: List<Oferta>): List<MensajeChat> {
    if (recientes.isEmpty()) return mensajes
    val porId = recientes.associateBy { it.id }
    return mensajes.map { mensaje ->
        val reciente = mensaje.oferta?.let { porId[it.id] }
        if (reciente != null) mensaje.copy(oferta = reciente) else mensaje
    }
}
