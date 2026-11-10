package com.alejandro.gametrader.ui.pantallas.biblioteca

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.BibliotecaRepository
import com.alejandro.gametrader.datos.EstadoSesion
import com.alejandro.gametrader.datos.OfertaRepository
import com.alejandro.gametrader.datos.SesionRepository
import com.alejandro.gametrader.datos.remoto.ErrorApi
import com.alejandro.gametrader.modelo.Anuncio
import com.alejandro.gametrader.modelo.ElementoBiblioteca
import com.alejandro.gametrader.modelo.PerfilPublico
import com.alejandro.gametrader.modelo.Valoracion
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

// Todo lo que se ve en el perfil público de un usuario
data class DatosPerfil(
    val perfil: PerfilPublico,
    val biblioteca: List<ElementoBiblioteca>,
    val anuncios: List<Anuncio>,
    val valoraciones: List<Valoracion>,
)

data class PerfilPublicoUiState(
    val datos: EstadoCarga<DatosPerfil> = EstadoCarga.Cargando,
    val valorando: Boolean = false,
    val enviandoValoracion: Boolean = false,
    val errorValoracion: Mensaje? = null,
    // Objeto de la biblioteca al que se está haciendo una oferta (diálogo abierto)
    val ofertandoA: ElementoBiblioteca? = null,
    val enviandoOferta: Boolean = false,
    val errorOferta: Mensaje? = null,
    val ofertasEnviadas: Set<Long> = emptySet(),
)

// Perfil público: datos del usuario, su biblioteca, sus anuncios activos y las valoraciones que ha recibido.
// Desde aquí se valora su biblioteca y se hacen ofertas sobre sus objetos
class PerfilPublicoViewModel(
    private val usuarioId: Long,
    private val bibliotecas: BibliotecaRepository,
    private val ofertas: OfertaRepository,
    private val sesion: SesionRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(PerfilPublicoUiState())
    val estado: StateFlow<PerfilPublicoUiState> = _estado.asStateFlow()

    // Mi perfil público no se puede valorar ni recibir ofertas mías
    val esMiPerfil: Boolean get() = (sesion.estado.value as? EstadoSesion.Iniciada)?.usuario?.id == usuarioId

    init {
        cargar()
    }

    // Las cuatro peticiones se hacen a la vez
    fun cargar() {
        viewModelScope.launch {
            if (_estado.value.datos !is EstadoCarga.Contenido) _estado.update { it.copy(datos = EstadoCarga.Cargando) }
            val datos = cargarEstado {
                val perfil = async { bibliotecas.perfil(usuarioId) }
                val biblioteca = async { bibliotecas.bibliotecaDe(usuarioId) }
                val anuncios = async { bibliotecas.anunciosDe(usuarioId) }
                val valoraciones = async { bibliotecas.valoraciones(usuarioId) }
                DatosPerfil(perfil.await(), biblioteca.await(), anuncios.await(), valoraciones.await())
            }
            _estado.update { it.copy(datos = datos) }
        }
    }

    // Mi valoración anterior de esta biblioteca, para empezar el diálogo con ella
    fun miValoracion(): Valoracion? {
        val miId = (sesion.estado.value as? EstadoSesion.Iniciada)?.usuario?.id ?: return null
        return (_estado.value.datos as? EstadoCarga.Contenido)?.datos?.valoraciones?.firstOrNull { it.autor.id == miId }
    }

    fun abrirValoracion() = _estado.update { it.copy(valorando = true, errorValoracion = null) }
    fun cerrarValoracion() = _estado.update { it.copy(valorando = false) }

    fun valorar(puntuacion: Int, comentario: String) {
        viewModelScope.launch {
            _estado.update { it.copy(enviandoValoracion = true, errorValoracion = null) }
            try {
                bibliotecas.valorar(usuarioId, puntuacion, comentario)
                _estado.update { it.copy(valorando = false) }
                cargar()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update { it.copy(errorValoracion = e.aMensaje()) }
            } finally {
                _estado.update { it.copy(enviandoValoracion = false) }
            }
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

    fun urlFoto(rutaRelativa: String): String = bibliotecas.urlFoto(rutaRelativa)
}
