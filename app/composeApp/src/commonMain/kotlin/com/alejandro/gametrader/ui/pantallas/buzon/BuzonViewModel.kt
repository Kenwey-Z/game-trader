package com.alejandro.gametrader.ui.pantallas.buzon

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.NotificacionRepository
import com.alejandro.gametrader.datos.OfertaRepository
import com.alejandro.gametrader.modelo.Oferta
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

// El orden es el de las pestañas en pantalla
enum class PestanaBuzon { MENSAJES, RECIBIDAS, ENVIADAS }

data class BuzonUiState(
    val pestana: PestanaBuzon = PestanaBuzon.RECIBIDAS,
    val recibidas: EstadoCarga<List<Oferta>> = EstadoCarga.Cargando,
    val enviadas: EstadoCarga<List<Oferta>> = EstadoCarga.Cargando,
    // Id de la oferta que se está respondiendo, para desactivar sus botones mientras tanto
    val respondiendo: Long? = null,
    val errorAccion: Mensaje? = null,
    // Oferta a la que el vendedor está escribiendo una contraoferta (diálogo abierto), y su error
    val contraofertando: Oferta? = null,
    val errorContraoferta: Mensaje? = null,
)

// Buzón: ofertas recibidas en mis anuncios (y en mi biblioteca) y ofertas que he enviado. Las respondo yo
// cuando me toca: como vendedor a una oferta pendiente, y como comprador a una contraoferta
class BuzonViewModel(
    private val ofertas: OfertaRepository,
    private val notificaciones: NotificacionRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(BuzonUiState())
    val estado: StateFlow<BuzonUiState> = _estado.asStateFlow()

    // Avisa a la pantalla de que se ha aceptado una oferta, para que suene el sonido una sola vez
    private val _ofertaAceptada = Channel<Unit>(Channel.CONFLATED)
    val ofertaAceptada: Flow<Unit> = _ofertaAceptada.receiveAsFlow()

    fun elegirPestana(pestana: PestanaBuzon) = _estado.update { it.copy(pestana = pestana) }

    // Se llama cada vez que se abre el Buzón: si ya hay datos, se siguen viendo mientras se recargan
    fun cargar() {
        viewModelScope.launch {
            val recibidas = cargarEstado { ofertas.recibidas() }
            _estado.update { it.copy(recibidas = recibidas) }
        }
        viewModelScope.launch {
            val enviadas = cargarEstado { ofertas.enviadas() }
            _estado.update { it.copy(enviadas = enviadas) }
        }
    }

    fun reintentar() {
        _estado.update { it.copy(recibidas = EstadoCarga.Cargando, enviadas = EstadoCarga.Cargando) }
        cargar()
    }

    // Al aceptar en un anuncio, la API también lo reserva y rechaza las demás: por eso se recarga todo
    fun aceptar(oferta: Oferta) = responder(oferta) {
        ofertas.aceptar(oferta.id)
        _ofertaAceptada.trySend(Unit)
    }

    fun rechazar(oferta: Oferta) = responder(oferta) { ofertas.rechazar(oferta.id) }

    // Cancela una reserva (oferta aceptada), con el motivo opcional. La API devuelve el anuncio a disponible
    fun cancelar(oferta: Oferta, motivo: String) = responder(oferta) { ofertas.cancelar(oferta.id, motivo) }

    fun abrirContraoferta(oferta: Oferta) = _estado.update { it.copy(contraofertando = oferta, errorContraoferta = null) }

    fun cerrarContraoferta() = _estado.update { it.copy(contraofertando = null, errorContraoferta = null) }

    // El diálogo se queda abierto si falla, con el error dentro. 400: el precio es igual al de la oferta
    fun contraofertar(importe: Double) {
        val oferta = _estado.value.contraofertando ?: return
        if (_estado.value.respondiendo != null) return
        viewModelScope.launch {
            _estado.update { it.copy(respondiendo = oferta.id, errorContraoferta = null) }
            try {
                ofertas.contraofertar(oferta.id, importe)
                _estado.update { it.copy(contraofertando = null) }
                recargar()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update { it.copy(errorContraoferta = e.aMensaje(mapOf(400 to Res.string.error_contraoferta_igual))) }
            } finally {
                _estado.update { it.copy(respondiendo = null) }
            }
        }
    }

    private fun responder(oferta: Oferta, accion: suspend () -> Unit) {
        if (_estado.value.respondiendo != null) return
        viewModelScope.launch {
            _estado.update { it.copy(respondiendo = oferta.id, errorAccion = null) }
            try {
                accion()
                recargar()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update { it.copy(errorAccion = e.aMensaje()) }
            } finally {
                _estado.update { it.copy(respondiendo = null) }
            }
        }
    }

    // Recarga las dos listas y los números de las notificaciones y espera a que lleguen: se usa tras responder
    // y al deslizar hacia abajo para recargar
    suspend fun recargar() {
        _estado.update { it.copy(recibidas = cargarEstado { ofertas.recibidas() }, enviadas = cargarEstado { ofertas.enviadas() }) }
        notificaciones.actualizar()
    }
}
