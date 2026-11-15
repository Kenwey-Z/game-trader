package com.alejandro.gametrader.ui.pantallas.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.AnuncioRepository
import com.alejandro.gametrader.datos.FavoritoRepository
import com.alejandro.gametrader.datos.PreferenciasRepository
import com.alejandro.gametrader.modelo.Anuncio
import com.alejandro.gametrader.modelo.FiltrosCatalogo
import com.alejandro.gametrader.modelo.Plataforma
import com.alejandro.gametrader.modelo.anadirBusqueda
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.cargarEstado
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CatalogoUiState(
    val filtros: FiltrosCatalogo = FiltrosCatalogo(),
    val plataformas: List<Plataforma> = emptyList(),
    val anuncios: EstadoCarga<List<Anuncio>> = EstadoCarga.Cargando,
    val refrescando: Boolean = false,
)

// Tiempo que se espera mientras el usuario escribe antes de buscar, para no hacer una petición por letra
private const val ESPERA_BUSQUEDA_MS = 400L

// Catálogo de Inicio: anuncios disponibles y reservados, con búsqueda, filtros y pull-to-refresh
class CatalogoViewModel(
    private val anuncios: AnuncioRepository,
    private val favoritos: FavoritoRepository,
    private val preferencias: PreferenciasRepository,
) : ViewModel() {

    // Empieza con los últimos filtros usados, que se guardan en el móvil
    private val _estado = MutableStateFlow(CatalogoUiState(filtros = preferencias.actuales.filtros))
    val estado: StateFlow<CatalogoUiState> = _estado.asStateFlow()

    val idsFavoritos: StateFlow<Set<Long>> = favoritos.ids.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    // Las últimas búsquedas, guardadas en el móvil
    val busquedasRecientes: StateFlow<List<String>> = preferencias.preferencias
        .map { it?.busquedasRecientes.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Se guarda la búsqueda al pulsar "Buscar" en el teclado y al abrir uno de sus resultados
    fun guardarBusqueda() {
        val texto = _estado.value.filtros.texto
        viewModelScope.launch { preferencias.guardarBusquedas(anadirBusqueda(busquedasRecientes.value, texto)) }
    }

    // Tocar una búsqueda reciente la vuelve a hacer, y la sube la primera
    fun usarBusqueda(busqueda: String) {
        cambiarTexto(busqueda)
        guardarBusqueda()
    }

    fun quitarBusqueda(busqueda: String) {
        viewModelScope.launch { preferencias.guardarBusquedas(busquedasRecientes.value - busqueda) }
    }

    fun borrarBusquedas() {
        viewModelScope.launch { preferencias.guardarBusquedas(emptyList()) }
    }

    private var carga: Job? = null
    private var busqueda: Job? = null

    init {
        cargarPlataformas()
        cargar()
    }

    fun cambiarTexto(texto: String) {
        _estado.update { it.copy(filtros = it.filtros.copy(texto = texto)) }
        busqueda?.cancel()
        busqueda = viewModelScope.launch {
            delay(ESPERA_BUSQUEDA_MS)
            filtrosCambiados()
        }
    }

    // Aplica los filtros elegidos. Si el mínimo es mayor que el máximo, se intercambian
    fun aplicarFiltros(filtros: FiltrosCatalogo) {
        val minimo = filtros.precioMin
        val maximo = filtros.precioMax
        val corregidos = if (minimo != null && maximo != null && minimo > maximo) {
            filtros.copy(precioMin = maximo, precioMax = minimo)
        } else {
            filtros
        }
        _estado.update { it.copy(filtros = corregidos.copy(texto = it.filtros.texto)) }
        filtrosCambiados()
    }

    fun limpiarFiltros() {
        busqueda?.cancel()
        _estado.update { it.copy(filtros = FiltrosCatalogo()) }
        filtrosCambiados()
    }

    // Pull-to-refresh: recarga sin quitar de la pantalla los anuncios que ya se ven
    fun refrescar() {
        _estado.update { it.copy(refrescando = true) }
        cargar(mostrarCargando = false)
    }

    fun reintentar() {
        if (_estado.value.plataformas.isEmpty()) cargarPlataformas()
        cargar()
    }

    fun alternarFavorito(anuncio: Anuncio) {
        viewModelScope.launch { favoritos.alternar(anuncio, anuncio.id in idsFavoritos.value) }
    }

    fun urlFoto(anuncio: Anuncio): String? = anuncio.fotoPrincipal?.let { anuncios.urlFoto(it.url) }

    private fun filtrosCambiados() {
        viewModelScope.launch { preferencias.guardarFiltros(_estado.value.filtros) }
        cargar()
    }

    // Al volver a Inicio o a la app: recarga sin el aviso de carga, solo si ya estaban cargados y no hay otra
    // carga en marcha. Si falla (sin conexión), se siguen viendo los anuncios de antes
    fun actualizar() {
        if (_estado.value.anuncios is EstadoCarga.Contenido && carga?.isActive != true) cargar(mostrarCargando = false)
    }

    // Si ya hay una carga en marcha (por ejemplo, de un filtro anterior), se cancela
    private fun cargar(mostrarCargando: Boolean = true) {
        carga?.cancel()
        carga = viewModelScope.launch {
            if (mostrarCargando) _estado.update { it.copy(anuncios = EstadoCarga.Cargando) }
            val resultado = cargarEstado { anuncios.catalogo(_estado.value.filtros) }
            _estado.update {
                val conservar = resultado is EstadoCarga.Error && !mostrarCargando && it.anuncios is EstadoCarga.Contenido
                it.copy(anuncios = if (conservar) it.anuncios else resultado, refrescando = false)
            }
        }
    }

    private fun cargarPlataformas() {
        viewModelScope.launch {
            val resultado = cargarEstado { anuncios.plataformas() }
            if (resultado is EstadoCarga.Contenido) _estado.update { it.copy(plataformas = resultado.datos) }
        }
    }
}
