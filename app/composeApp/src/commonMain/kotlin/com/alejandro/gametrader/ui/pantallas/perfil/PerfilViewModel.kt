package com.alejandro.gametrader.ui.pantallas.perfil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.EstadoSesion
import com.alejandro.gametrader.datos.SesionRepository
import com.alejandro.gametrader.datos.UsuarioRepository
import com.alejandro.gametrader.modelo.Usuario
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Perfil del usuario conectado. Muestra la copia guardada en local al momento y la actualiza con la API
class PerfilViewModel(
    private val sesion: SesionRepository,
    private val usuarios: UsuarioRepository,
) : ViewModel() {

    val usuario: StateFlow<Usuario?> = sesion.estado
        .map { (it as? EstadoSesion.Iniciada)?.usuario }
        .stateIn(viewModelScope, SharingStarted.Eagerly, (sesion.estado.value as? EstadoSesion.Iniciada)?.usuario)

    init {
        actualizar()
    }

    // Si falla (por ejemplo, sin conexión), se sigue mostrando la copia local sin molestar al usuario
    fun actualizar() {
        viewModelScope.launch { runCatching { usuarios.miPerfil() } }
    }

    fun cerrarSesion() {
        viewModelScope.launch { sesion.cerrarSesion() }
    }
}
