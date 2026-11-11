package com.alejandro.gametrader.ui.pantallas.detalle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.AnuncioRepository
import com.alejandro.gametrader.datos.EstadoSesion
import com.alejandro.gametrader.datos.FavoritoRepository
import com.alejandro.gametrader.datos.OfertaRepository
import com.alejandro.gametrader.datos.SesionRepository
import com.alejandro.gametrader.modelo.Anuncio
import com.alejandro.gametrader.modelo.EstadoAnuncio
import com.alejandro.gametrader.modelo.EstadoOferta
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_anuncio_no_existe
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.Mensaje
import com.alejandro.gametrader.ui.componentes.aMensaje
import com.alejandro.gametrader.ui.componentes.cargarEstado
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OfertaDetalleUiState(
    val tengoPendiente: Boolean = false,
    val dialogoAbierto: Boolean = false,
    val enviando: Boolean = false,
    val error: Mensaje? = null,
    val enviada: Boolean = false,
)

// Detalle de un anuncio: sus datos, sus fotos y si está en favoritos
class DetalleViewModel(
    private val anuncioId: Long,
    private val anuncios: AnuncioRepository,
    private val favoritos: FavoritoRepository,
    private val sesion: SesionRepository,
    private val ofertas: OfertaRepository,
) : ViewModel() {

    private val _anuncio = MutableStateFlow<EstadoCarga<Anuncio>>(EstadoCarga.Cargando)
    val anuncio: StateFlow<EstadoCarga<Anuncio>> = _anuncio.asStateFlow()

    val esFavorito: StateFlow<Boolean> = favoritos.ids
        .map { anuncioId in it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    // La pantalla lo llama cada vez que se muestra, también al volver de editar el anuncio.
    // Si ya hay datos, se siguen viendo mientras llegan los nuevos
    fun cargar() {
        viewModelScope.launch {
            if (_anuncio.value !is EstadoCarga.Contenido) _anuncio.value = EstadoCarga.Cargando
            _anuncio.value = cargarEstado(mapOf(404 to Res.string.error_anuncio_no_existe)) { anuncios.detalle(anuncioId) }
            comprobarOfertaPendiente()
        }
    }

    // El anuncio es mío si lo vendo yo: entonces se puede editar y no se puede ofertar
    fun esMio(anuncio: Anuncio): Boolean =
        (sesion.estado.value as? EstadoSesion.Iniciada)?.usuario?.id == anuncio.vendedor.id

    fun alternarFavorito() {
        val actual = (_anuncio.value as? EstadoCarga.Contenido)?.datos ?: return
        viewModelScope.launch { favoritos.alternar(actual, esFavorito.value) }
    }

    // Error de la última acción del dueño (cambiar estado o borrar)
    private val _errorAccion = MutableStateFlow<Mensaje?>(null)
    val errorAccion: StateFlow<Mensaje?> = _errorAccion.asStateFlow()

    // Pasa a true cuando el dueño borra el anuncio, para que la pantalla se cierre
    private val _borrado = MutableStateFlow(false)
    val borrado: StateFlow<Boolean> = _borrado.asStateFlow()

    fun cambiarEstado(estado: EstadoAnuncio) = accion {
        _anuncio.value = EstadoCarga.Contenido(anuncios.cambiarEstado(anuncioId, estado))
    }

    fun borrar() = accion {
        anuncios.borrar(anuncioId)
        _borrado.value = true
    }

    private fun accion(bloque: suspend () -> Unit) {
        viewModelScope.launch {
            _errorAccion.value = null
            try {
                bloque()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorAccion.value = e.aMensaje()
            }
        }
    }

    // Estado de mi oferta sobre este anuncio (cuando no es mío)
    private val _oferta = MutableStateFlow(OfertaDetalleUiState())
    val oferta: StateFlow<OfertaDetalleUiState> = _oferta.asStateFlow()

    fun abrirDialogoOferta() = _oferta.update { it.copy(dialogoAbierto = true, error = null) }

    fun cerrarDialogoOferta() = _oferta.update { it.copy(dialogoAbierto = false, error = null) }

    fun hacerOferta(importe: Double) {
        viewModelScope.launch {
            _oferta.update { it.copy(enviando = true, error = null) }
            try {
                ofertas.ofertarEnAnuncio(anuncioId, importe)
                _oferta.update { it.copy(dialogoAbierto = false, enviada = true, tengoPendiente = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _oferta.update { it.copy(error = e.aMensaje()) }
            } finally {
                _oferta.update { it.copy(enviando = false) }
            }
        }
    }

    // Cada comprador solo puede tener una oferta pendiente por anuncio: se comprueba con mis ofertas enviadas
    private suspend fun comprobarOfertaPendiente() {
        val anuncio = (_anuncio.value as? EstadoCarga.Contenido)?.datos ?: return
        if (esMio(anuncio)) return
        val pendiente = runCatching {
            ofertas.enviadas().any { it.anuncioId == anuncioId && it.estado == EstadoOferta.PENDIENTE }
        }.getOrDefault(false)
        _oferta.update { it.copy(tengoPendiente = pendiente) }
    }

    fun urlsFotos(anuncio: Anuncio): List<String> = anuncio.fotos.sortedBy { it.posicion }.map { anuncios.urlFoto(it.url) }
}
