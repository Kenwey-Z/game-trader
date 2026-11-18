package com.alejandro.gametrader.ui.pantallas.biblioteca

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.BibliotecaRepository
import com.alejandro.gametrader.modelo.ElementoBiblioteca
import com.alejandro.gametrader.modelo.MAXIMO_FAVORITOS
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_maximo_favoritos
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.Mensaje
import com.alejandro.gametrader.ui.componentes.aMensaje
import com.alejandro.gametrader.ui.componentes.cargarEstado
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Mi biblioteca: los objetos de mi colección, que puedo editar, quitar, poner a la venta o marcar
// como juegos favoritos (salen destacados arriba)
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

    // Si ya tengo MAXIMO_FAVORITOS, no se envía la petición y se avisa
    fun alternarFavorito(elemento: ElementoBiblioteca) {
        val favoritos = (_elementos.value as? EstadoCarga.Contenido)?.datos.orEmpty().count { it.destacado }
        if (!elemento.destacado && favoritos >= MAXIMO_FAVORITOS) {
            _errorAccion.value = Mensaje.DeRecursos(Res.string.error_maximo_favoritos)
            return
        }
        accion {
            bibliotecas.destacar(elemento.id, !elemento.destacado)
            // Se recarga para que la API devuelva el orden: favoritos primero
            _elementos.value = EstadoCarga.Contenido(bibliotecas.miBiblioteca())
        }
    }

    fun quitar(elemento: ElementoBiblioteca) = accion {
        bibliotecas.quitar(elemento.id)
        val actual = (_elementos.value as? EstadoCarga.Contenido)?.datos.orEmpty()
        _elementos.value = EstadoCarga.Contenido(actual.filterNot { it.id == elemento.id })
    }

    // La foto del objeto y, si no tiene, la carátula de su juego del catálogo
    fun urlFoto(elemento: ElementoBiblioteca): String? = (elemento.fotoUrl ?: elemento.juego?.caratulaUrl)?.let(bibliotecas::urlFoto)

    // Una acción sobre un objeto: si falla, el error se muestra encima de la cuadrícula.
    // La API responde 409 si ya hay MAXIMO_FAVORITOS (por ejemplo, marcados desde otro móvil)
    private fun accion(bloque: suspend () -> Unit) {
        viewModelScope.launch {
            _errorAccion.value = null
            try {
                bloque()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorAccion.value = e.aMensaje(mapOf(409 to Res.string.error_maximo_favoritos))
            }
        }
    }
}
