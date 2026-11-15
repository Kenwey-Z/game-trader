package com.alejandro.gametrader.ui.pantallas.avisos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.AvisoRepository
import com.alejandro.gametrader.datos.NotificacionRepository
import com.alejandro.gametrader.modelo.Aviso
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.cargarEstado
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Pantalla de avisos. Al cargarlos, los no leídos se marcan como leídos y el contador del Perfil vuelve a cero;
// los que eran nuevos se siguen resaltando mientras la pantalla está abierta
class AvisosViewModel(
    private val avisos: AvisoRepository,
    private val notificaciones: NotificacionRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow<EstadoCarga<List<Aviso>>>(EstadoCarga.Cargando)
    val estado: StateFlow<EstadoCarga<List<Aviso>>> = _estado.asStateFlow()

    fun cargar() {
        viewModelScope.launch {
            if (_estado.value !is EstadoCarga.Contenido) _estado.value = EstadoCarga.Cargando
            val cargados = cargarEstado { avisos.misAvisos() }
            _estado.value = cargados
            if (cargados is EstadoCarga.Contenido && cargados.datos.any { !it.leido }) {
                runCatching { avisos.marcarLeidos() }
                notificaciones.actualizar()
            }
        }
    }
}
