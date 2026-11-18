package com.alejandro.gametrader.ui.pantallas.biblioteca

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.BibliotecaRepository
import com.alejandro.gametrader.datos.EstadoSesion
import com.alejandro.gametrader.datos.OfertaRepository
import com.alejandro.gametrader.datos.SesionRepository
import com.alejandro.gametrader.datos.remoto.ErrorApi
import com.alejandro.gametrader.modelo.ElementoBiblioteca
import com.alejandro.gametrader.modelo.PerfilPublico
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_no_acepta_ofertas
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.Mensaje
import com.alejandro.gametrader.ui.componentes.aMensaje
import com.alejandro.gametrader.ui.componentes.cargarEstado
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// La biblioteca de un usuario con su perfil (para el nombre y si acepta ofertas)
data class DatosBiblioteca(val perfil: PerfilPublico, val elementos: List<ElementoBiblioteca>)

data class BibliotecaUsuarioUiState(
    val datos: EstadoCarga<DatosBiblioteca> = EstadoCarga.Cargando,
    // Objeto al que se está haciendo una oferta (diálogo abierto)
    val ofertandoA: ElementoBiblioteca? = null,
    val enviandoOferta: Boolean = false,
    val errorOferta: Mensaje? = null,
    val ofertasEnviadas: Set<Long> = emptySet(),
)

// Biblioteca de otro usuario, con sus juegos favoritos arriba. Si el dueño las acepta, desde aquí
// se hacen ofertas sobre sus objetos
class BibliotecaUsuarioViewModel(
    private val usuarioId: Long,
    private val bibliotecas: BibliotecaRepository,
    private val ofertas: OfertaRepository,
    private val sesion: SesionRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(BibliotecaUsuarioUiState())
    val estado: StateFlow<BibliotecaUsuarioUiState> = _estado.asStateFlow()

    // A mi propia biblioteca no puedo hacerme ofertas
    val esMiBiblioteca: Boolean get() = (sesion.estado.value as? EstadoSesion.Iniciada)?.usuario?.id == usuarioId

    init {
        cargar()
    }

    // El perfil y la biblioteca se piden a la vez
    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(datos = EstadoCarga.Cargando) }
            val datos = cargarEstado {
                val perfil = async { bibliotecas.perfil(usuarioId) }
                val elementos = async { bibliotecas.bibliotecaDe(usuarioId) }
                DatosBiblioteca(perfil.await(), elementos.await())
            }
            _estado.update { it.copy(datos = datos) }
        }
    }

    fun abrirOferta(elemento: ElementoBiblioteca) = _estado.update { it.copy(ofertandoA = elemento, errorOferta = null) }
    fun cerrarOferta() = _estado.update { it.copy(ofertandoA = null) }

    fun ofertar(importe: Double) {
        val elemento = _estado.value.ofertandoA ?: return
        viewModelScope.launch {
            _estado.update { it.copy(enviandoOferta = true, errorOferta = null) }
            try {
                ofertas.ofertarEnBiblioteca(elemento.id, importe)
                _estado.update { it.copy(ofertandoA = null, ofertasEnviadas = it.ofertasEnviadas + elemento.id) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Si el dueño acaba de desactivar las ofertas, la API lo marca en errores.biblioteca
                val mensaje = if (e is ErrorApi && e.errores["biblioteca"] == "no_acepta_ofertas") {
                    Mensaje.DeRecursos(Res.string.error_no_acepta_ofertas)
                } else {
                    e.aMensaje()
                }
                _estado.update { it.copy(errorOferta = mensaje) }
            } finally {
                _estado.update { it.copy(enviandoOferta = false) }
            }
        }
    }

    // La foto del objeto y, si no tiene, la carátula de su juego del catálogo
    fun urlFoto(elemento: ElementoBiblioteca): String? = (elemento.fotoUrl ?: elemento.juego?.caratulaUrl)?.let(bibliotecas::urlFoto)
}
