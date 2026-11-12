package com.alejandro.gametrader.ui.pantallas.resenas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.ResenaRepository
import com.alejandro.gametrader.modelo.Resena
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.cargarEstado
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FeedResenasUiState(
    val soloAmigos: Boolean = false,
    val resenas: EstadoCarga<List<Resena>> = EstadoCarga.Cargando,
    val refrescando: Boolean = false,
)

// Feed de reseñas de la pestaña "Reseñas" de Inicio: las últimas de todos o solo las de mis amigos
class FeedResenasViewModel(private val resenas: ResenaRepository) : ViewModel() {

    private val _estado = MutableStateFlow(FeedResenasUiState())
    val estado: StateFlow<FeedResenasUiState> = _estado.asStateFlow()

    // Si se cambia de Todos a Amigos antes de que llegue la respuesta, se cancela la petición anterior
    private var carga: Job? = null

    init {
        cargar()
    }

    fun elegirSoloAmigos(soloAmigos: Boolean) {
        if (soloAmigos == _estado.value.soloAmigos) return
        _estado.update { it.copy(soloAmigos = soloAmigos) }
        cargar()
    }

    fun cargar() {
        carga?.cancel()
        carga = viewModelScope.launch {
            _estado.update { it.copy(resenas = EstadoCarga.Cargando) }
            val cargadas = cargarEstado { resenas.feed(_estado.value.soloAmigos) }
            _estado.update { it.copy(resenas = cargadas) }
        }
    }

    // Pull-to-refresh: se siguen viendo las reseñas de antes mientras llegan las nuevas
    fun refrescar() {
        carga?.cancel()
        carga = viewModelScope.launch {
            _estado.update { it.copy(refrescando = true) }
            val cargadas = cargarEstado { resenas.feed(_estado.value.soloAmigos) }
            _estado.update { it.copy(resenas = cargadas, refrescando = false) }
        }
    }
}
