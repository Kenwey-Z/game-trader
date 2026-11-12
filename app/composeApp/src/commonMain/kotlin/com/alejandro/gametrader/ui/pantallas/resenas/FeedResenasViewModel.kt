package com.alejandro.gametrader.ui.pantallas.resenas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.ResenaRepository
import com.alejandro.gametrader.modelo.Resena
import com.alejandro.gametrader.modelo.conMeGustaCambiado
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.cargarEstado
import kotlinx.coroutines.CancellationException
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

// Feed de reseñas de la pestaña "Reseñas" de Inicio: las últimas de todos o solo las de mis amigos,
// con sus "me gusta" y comentarios
class FeedResenasViewModel(private val resenas: ResenaRepository) : ViewModel() {

    private val _estado = MutableStateFlow(FeedResenasUiState())
    val estado: StateFlow<FeedResenasUiState> = _estado.asStateFlow()

    // Si se cambia de Todos a Amigos antes de que llegue la respuesta, se cancela la petición anterior
    private var carga: Job? = null

    fun elegirSoloAmigos(soloAmigos: Boolean) {
        if (soloAmigos == _estado.value.soloAmigos) return
        _estado.update { it.copy(soloAmigos = soloAmigos, resenas = EstadoCarga.Cargando) }
        cargar()
    }

    // Se llama al abrir la pestaña y al volver de los comentarios de una reseña. Si ya había reseñas,
    // se siguen viendo mientras llegan las nuevas
    fun cargar() {
        carga?.cancel()
        carga = viewModelScope.launch {
            val cargadas = cargarEstado { resenas.feed(_estado.value.soloAmigos) }
            if (cargadas is EstadoCarga.Error && _estado.value.resenas is EstadoCarga.Contenido) return@launch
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

    // El "me gusta" cambia al momento. Si la API falla, la reseña vuelve a como estaba
    fun alternarMeGusta(resena: Resena) {
        reemplazar(resena.conMeGustaCambiado())
        viewModelScope.launch {
            val definitiva = try {
                resenas.alternarMeGusta(resena)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                resena
            }
            reemplazar(definitiva)
        }
    }

    private fun reemplazar(resena: Resena) = _estado.update { estado ->
        val lista = (estado.resenas as? EstadoCarga.Contenido)?.datos ?: return@update estado
        estado.copy(resenas = EstadoCarga.Contenido(lista.map { if (it.id == resena.id) resena else it }))
    }
}
