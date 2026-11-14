package com.alejandro.gametrader.ui.pantallas.favoritos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.AnuncioRepository
import com.alejandro.gametrader.datos.FavoritoRepository
import com.alejandro.gametrader.datos.local.Favorito
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Favoritos guardados en el móvil. Vale null mientras se leen de la base de datos local
class FavoritosViewModel(
    private val favoritos: FavoritoRepository,
    private val anuncios: AnuncioRepository,
) : ViewModel() {

    val lista: StateFlow<List<Favorito>?> = favoritos.favoritos.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // La pantalla lo llama cada vez que se abre: pone al día precios y estados, y quita los anuncios borrados.
    // Si no hay conexión, no pasa nada: la lista guardada en el móvil se sigue viendo
    fun actualizar() {
        viewModelScope.launch { runCatching { favoritos.sincronizar() } }
    }

    // Deslizar para recargar: igual, pero espera a que termine
    suspend fun recargar() {
        runCatching { favoritos.sincronizar() }
    }

    fun quitar(anuncioId: Long) {
        viewModelScope.launch { favoritos.quitar(anuncioId) }
    }

    fun urlFoto(favorito: Favorito): String? = favorito.rutaFoto?.let(anuncios::urlFoto)
}
