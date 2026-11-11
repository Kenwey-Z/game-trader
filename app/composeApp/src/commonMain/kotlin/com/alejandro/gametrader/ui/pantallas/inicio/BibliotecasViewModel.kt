package com.alejandro.gametrader.ui.pantallas.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.AnuncioRepository
import com.alejandro.gametrader.datos.BibliotecaRepository
import com.alejandro.gametrader.modelo.PerfilPublico
import com.alejandro.gametrader.modelo.Plataforma
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.cargarEstado
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BibliotecasUiState(
    val texto: String = "",
    val plataformaId: Long? = null,
    val plataformas: List<Plataforma> = emptyList(),
    val resultados: EstadoCarga<List<PerfilPublico>> = EstadoCarga.Cargando,
)

private const val ESPERA_BUSQUEDA_MS = 400L

// Descubrir bibliotecas: las mejor valoradas primero, con un buscador por juego y un filtro de plataforma
class BibliotecasViewModel(
    private val bibliotecas: BibliotecaRepository,
    private val anuncios: AnuncioRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(BibliotecasUiState())
    val estado: StateFlow<BibliotecasUiState> = _estado.asStateFlow()

    private var carga: Job? = null
    private var busqueda: Job? = null

    init {
        viewModelScope.launch {
            val plataformas = cargarEstado { anuncios.plataformas() }
            if (plataformas is EstadoCarga.Contenido) _estado.update { it.copy(plataformas = plataformas.datos) }
        }
        cargar()
    }

    fun cambiarTexto(texto: String) {
        _estado.update { it.copy(texto = texto) }
        busqueda?.cancel()
        busqueda = viewModelScope.launch {
            delay(ESPERA_BUSQUEDA_MS)
            cargar()
        }
    }

    // Pulsar la plataforma elegida la quita del filtro
    fun elegirPlataforma(id: Long) {
        _estado.update { it.copy(plataformaId = if (it.plataformaId == id) null else id) }
        cargar()
    }

    fun cargar() {
        carga?.cancel()
        carga = viewModelScope.launch {
            _estado.update { it.copy(resultados = EstadoCarga.Cargando) }
            val actual = _estado.value
            val resultados = cargarEstado { bibliotecas.descubrir(actual.texto, actual.plataformaId) }
            _estado.update { it.copy(resultados = resultados) }
        }
    }
}
