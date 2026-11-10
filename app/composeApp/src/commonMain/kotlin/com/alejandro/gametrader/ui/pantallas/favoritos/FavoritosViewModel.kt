package com.alejandro.gametrader.ui.pantallas.favoritos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.AnuncioRepository
import com.alejandro.gametrader.datos.FavoritoRepository
import com.alejandro.gametrader.datos.local.Favorito
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Favoritos guardados en el móvil. Vale null mientras se leen de la base de datos local
class FavoritosViewModel(
    private val favoritos: FavoritoRepository,
    private val anuncios: AnuncioRepository,
) : ViewModel() {

    val lista: StateFlow<List<Favorito>?> = favoritos.favoritos.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        // Al abrir la sección se comprueba si algún favorito ya no existe en la API. Si no hay conexión,
        // no pasa nada: la lista guardada en el móvil se sigue viendo
        viewModelScope.launch {
            runCatching { favoritos.sincronizar(favoritos.favoritos.first()) }
        }
    }

    fun quitar(anuncioId: Long) {
        viewModelScope.launch { favoritos.quitar(anuncioId) }
    }

    fun urlFoto(favorito: Favorito): String? = favorito.rutaFoto?.let(anuncios::urlFoto)
}
