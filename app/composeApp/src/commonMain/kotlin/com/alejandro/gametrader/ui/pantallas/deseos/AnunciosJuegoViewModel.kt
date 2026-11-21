package com.alejandro.gametrader.ui.pantallas.deseos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.AnuncioRepository
import com.alejandro.gametrader.datos.EstadoSesion
import com.alejandro.gametrader.datos.SesionRepository
import com.alejandro.gametrader.modelo.Anuncio
import com.alejandro.gametrader.modelo.CondicionesDeseo
import com.alejandro.gametrader.modelo.FiltrosCatalogo
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.cargarEstado
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Anuncios a la venta de un juego de la lista de deseos. El buscador del catálogo encuentra los títulos
// que contienen el texto ("Super Mario 64" también da "Super Mario 64 DS"), así que aquí se dejan solo
// los de ese título exacto, que no son míos y que cumplen las condiciones del deseo: los mismos que cuenta la API en
// anunciosDisponibles
class AnunciosJuegoViewModel(
    private val titulo: String,
    private val plataformaId: Long,
    private val anuncios: AnuncioRepository,
    private val sesion: SesionRepository,
    private val condiciones: CondicionesDeseo = CondicionesDeseo(),
) : ViewModel() {

    private val _anuncios = MutableStateFlow<EstadoCarga<List<Anuncio>>>(EstadoCarga.Cargando)
    val resultado: StateFlow<EstadoCarga<List<Anuncio>>> = _anuncios.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _anuncios.value = EstadoCarga.Cargando
            val miId = (sesion.estado.value as? EstadoSesion.Iniciada)?.usuario?.id
            _anuncios.value = cargarEstado {
                anuncios.catalogo(FiltrosCatalogo(texto = titulo, plataformaId = plataformaId))
                    .filter { it.titulo.equals(titulo, ignoreCase = true) && it.vendedor.id != miId && condiciones.lasCumple(it) }
            }
        }
    }

    fun urlFoto(anuncio: Anuncio): String? = anuncio.fotoPrincipal?.let { anuncios.urlFoto(it.url) }
}
