package com.alejandro.gametrader.ui.pantallas.biblioteca

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.BibliotecaRepository
import com.alejandro.gametrader.modelo.ElementoBiblioteca
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.Mensaje
import com.alejandro.gametrader.ui.componentes.aMensaje
import com.alejandro.gametrader.ui.componentes.cargarEstado
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Mi biblioteca: los objetos de mi colección, que puedo editar, quitar o poner a la venta
class MiBibliotecaViewModel(private val bibliotecas: BibliotecaRepository) : ViewModel() {

    private val _elementos = MutableStateFlow<EstadoCarga<List<ElementoBiblioteca>>>(EstadoCarga.Cargando)
    val elementos: StateFlow<EstadoCarga<List<ElementoBiblioteca>>> = _elementos.asStateFlow()

    private val _errorAccion = MutableStateFlow<Mensaje?>(null)
    val errorAccion: StateFlow<Mensaje?> = _errorAccion.asStateFlow()

    // Se llama cada vez que se abre la pantalla, también al volver de añadir o editar un objeto
    fun cargar() {
        viewModelScope.launch {
            if (_elementos.value !is EstadoCarga.Contenido) _elementos.value = EstadoCarga.Cargando
            _elementos.value = cargarEstado { bibliotecas.miBiblioteca() }
        }
    }

    fun quitar(elemento: ElementoBiblioteca) {
        viewModelScope.launch {
            _errorAccion.value = null
            try {
                bibliotecas.quitar(elemento.id)
                val actual = (_elementos.value as? EstadoCarga.Contenido)?.datos.orEmpty()
                _elementos.value = EstadoCarga.Contenido(actual.filterNot { it.id == elemento.id })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorAccion.value = e.aMensaje()
            }
        }
    }

    fun urlFoto(elemento: ElementoBiblioteca): String? = elemento.fotoUrl?.let(bibliotecas::urlFoto)
}
