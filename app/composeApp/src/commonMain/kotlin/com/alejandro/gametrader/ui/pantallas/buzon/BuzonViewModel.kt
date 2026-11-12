package com.alejandro.gametrader.ui.pantallas.buzon

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.OfertaRepository
import com.alejandro.gametrader.modelo.Oferta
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
    // Id de la oferta que se está aceptando o rechazando, para desactivar sus botones mientras tanto
    val respondiendo: Long? = null,
    val errorAccion: Mensaje? = null,
)

// Buzón: ofertas recibidas en mis anuncios (y en mi biblioteca) y ofertas que he enviado
class BuzonViewModel(private val ofertas: OfertaRepository) : ViewModel() {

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

    // Al aceptar, la API reserva el anuncio y rechaza las demás pendientes: se recargan las recibidas
    fun aceptar(oferta: Oferta) = responder(oferta) {
        ofertas.aceptar(oferta.id)
        _ofertaAceptada.trySend(Unit)
        _estado.update { it.copy(recibidas = cargarEstado { ofertas.recibidas() }) }
    }

    fun rechazar(oferta: Oferta) = responder(oferta) {
        val rechazada = ofertas.rechazar(oferta.id)
        _estado.update { estado ->
            val lista = (estado.recibidas as? EstadoCarga.Contenido)?.datos ?: return@update estado
            estado.copy(recibidas = EstadoCarga.Contenido(lista.map { if (it.id == rechazada.id) rechazada else it }))
        }
    }

    private fun responder(oferta: Oferta, accion: suspend () -> Unit) {
        if (_estado.value.respondiendo != null) return
        viewModelScope.launch {
            _estado.update { it.copy(respondiendo = oferta.id, errorAccion = null) }
            try {
                accion()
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
