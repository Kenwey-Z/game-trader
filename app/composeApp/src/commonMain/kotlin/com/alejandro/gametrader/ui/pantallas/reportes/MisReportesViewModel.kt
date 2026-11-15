package com.alejandro.gametrader.ui.pantallas.reportes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.ReporteRepository
import com.alejandro.gametrader.modelo.Reporte
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.cargarEstado
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Lista de mis reportes con su estado, para saber si el administrador ya los ha revisado
class MisReportesViewModel(private val reportes: ReporteRepository) : ViewModel() {

    private val _estado = MutableStateFlow<EstadoCarga<List<Reporte>>>(EstadoCarga.Cargando)
    val estado: StateFlow<EstadoCarga<List<Reporte>>> = _estado.asStateFlow()

    fun cargar() {
        viewModelScope.launch {
            if (_estado.value !is EstadoCarga.Contenido) _estado.value = EstadoCarga.Cargando
            _estado.value = cargarEstado { reportes.misReportes() }
        }
    }
}
