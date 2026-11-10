package com.alejandro.gametrader.ui.pantallas.detalle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.AnuncioRepository
import com.alejandro.gametrader.datos.EstadoSesion
import com.alejandro.gametrader.datos.FavoritoRepository
import com.alejandro.gametrader.datos.SesionRepository
import com.alejandro.gametrader.modelo.Anuncio
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_anuncio_no_existe
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.cargarEstado
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Detalle de un anuncio: sus datos, sus fotos y si está en favoritos
class DetalleViewModel(
    private val anuncioId: Long,
    private val anuncios: AnuncioRepository,
    private val favoritos: FavoritoRepository,
    private val sesion: SesionRepository,
) : ViewModel() {

    private val _anuncio = MutableStateFlow<EstadoCarga<Anuncio>>(EstadoCarga.Cargando)
    val anuncio: StateFlow<EstadoCarga<Anuncio>> = _anuncio.asStateFlow()

    val esFavorito: StateFlow<Boolean> = favoritos.ids
        .map { anuncioId in it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _anuncio.value = EstadoCarga.Cargando
            _anuncio.value = cargarEstado(mapOf(404 to Res.string.error_anuncio_no_existe)) { anuncios.detalle(anuncioId) }
        }
    }

    // El anuncio es mío si lo vendo yo: entonces se puede editar y no se puede ofertar
    fun esMio(anuncio: Anuncio): Boolean =
        (sesion.estado.value as? EstadoSesion.Iniciada)?.usuario?.id == anuncio.vendedor.id

    fun alternarFavorito() {
        val actual = (_anuncio.value as? EstadoCarga.Contenido)?.datos ?: return
        viewModelScope.launch { favoritos.alternar(actual, esFavorito.value) }
    }

    fun urlsFotos(anuncio: Anuncio): List<String> = anuncio.fotos.sortedBy { it.posicion }.map { anuncios.urlFoto(it.url) }
}
