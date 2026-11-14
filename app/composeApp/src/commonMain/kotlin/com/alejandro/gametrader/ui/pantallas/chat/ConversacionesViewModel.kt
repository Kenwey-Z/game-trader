package com.alejandro.gametrader.ui.pantallas.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.ChatRepository
import com.alejandro.gametrader.modelo.Conversacion
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.cargarEstado
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Lista de mis conversaciones, para la pestaña "Mensajes" del Buzón
class ConversacionesViewModel(private val chat: ChatRepository) : ViewModel() {

    private val _estado = MutableStateFlow<EstadoCarga<List<Conversacion>>>(EstadoCarga.Cargando)
    val estado: StateFlow<EstadoCarga<List<Conversacion>>> = _estado.asStateFlow()

    // Se llama cada vez que se ve la pestaña, para que los mensajes sin leer estén al día.
    // Si ya hay conversaciones, se siguen viendo mientras llegan las nuevas
    fun cargar() {
        viewModelScope.launch {
            if (_estado.value !is EstadoCarga.Contenido) _estado.value = EstadoCarga.Cargando
            _estado.value = cargarEstado { chat.conversaciones() }
        }
    }

    // Deslizar para recargar: espera a que lleguen, sin quitar de la pantalla las que ya se ven
    suspend fun recargar() {
        val cargadas = cargarEstado { chat.conversaciones() }
        if (cargadas is EstadoCarga.Contenido || _estado.value !is EstadoCarga.Contenido) _estado.value = cargadas
    }
}
