package com.alejandro.gametrader.ui.pantallas.favoritos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.AnuncioRepository
import com.alejandro.gametrader.datos.FavoritoRepository
import com.alejandro.gametrader.modelo.Favorito
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.Mensaje
import com.alejandro.gametrader.ui.componentes.aMensaje
import com.alejandro.gametrader.ui.componentes.cargarEstado
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FavoritosUiState(
    val favoritos: EstadoCarga<List<Favorito>> = EstadoCarga.Cargando,
    // Error al quitar un favorito: el favorito se queda en la lista
    val errorAccion: Mensaje? = null,
)

// Mis favoritos, que están en el servidor: se ven igual en el móvil y en el ordenador
class FavoritosViewModel(
    private val favoritos: FavoritoRepository,
    private val anuncios: AnuncioRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(FavoritosUiState())
    val estado: StateFlow<FavoritosUiState> = _estado.asStateFlow()

    // La pantalla lo llama cada vez que se abre, para ver los precios y estados de ahora
    fun cargar() {
        viewModelScope.launch { recargar() }
    }

    // Deslizar para recargar, o al abrir la pantalla. Si falla y ya había una lista, se sigue viendo la de antes
    suspend fun recargar() {
        val resultado = cargarEstado { favoritos.cargar() }
        _estado.update {
            val conservar = resultado is EstadoCarga.Error && it.favoritos is EstadoCarga.Contenido
            it.copy(favoritos = if (conservar) it.favoritos else resultado)
        }
    }

    fun reintentar() {
        _estado.update { it.copy(favoritos = EstadoCarga.Cargando) }
        cargar()
    }

    fun quitar(anuncioId: Long) {
        viewModelScope.launch {
            _estado.update { it.copy(errorAccion = null) }
            try {
                favoritos.quitar(anuncioId)
                _estado.update { estado ->
                    val lista = (estado.favoritos as? EstadoCarga.Contenido)?.datos ?: return@update estado
                    estado.copy(favoritos = EstadoCarga.Contenido(lista.filter { it.anuncio.id != anuncioId }))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update { it.copy(errorAccion = e.aMensaje()) }
            }
        }
    }

    fun urlFoto(favorito: Favorito): String? = favorito.anuncio.fotoPrincipal?.let { anuncios.urlFoto(it.url) }
}
