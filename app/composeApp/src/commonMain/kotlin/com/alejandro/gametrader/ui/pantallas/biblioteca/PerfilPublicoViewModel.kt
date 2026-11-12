package com.alejandro.gametrader.ui.pantallas.biblioteca

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.BibliotecaRepository
import com.alejandro.gametrader.datos.EstadoSesion
import com.alejandro.gametrader.datos.SesionRepository
import com.alejandro.gametrader.modelo.Anuncio
import com.alejandro.gametrader.modelo.PerfilPublico
import com.alejandro.gametrader.modelo.Valoracion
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

// Lo que se ve en el perfil público de un usuario. Su biblioteca, sus reseñas y su lista de deseos
// tienen cada una su pantalla: aquí solo se cuentan
data class DatosPerfil(
    val perfil: PerfilPublico,
    val anuncios: List<Anuncio>,
    val valoraciones: List<Valoracion>,
)

data class PerfilPublicoUiState(
    val datos: EstadoCarga<DatosPerfil> = EstadoCarga.Cargando,
    val valorando: Boolean = false,
    val enviandoValoracion: Boolean = false,
    val errorValoracion: Mensaje? = null,
)

// Perfil público: datos del usuario, sus anuncios activos y las valoraciones de su biblioteca.
// Desde aquí se valora su biblioteca
class PerfilPublicoViewModel(
    private val usuarioId: Long,
    private val bibliotecas: BibliotecaRepository,
    private val sesion: SesionRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(PerfilPublicoUiState())
    val estado: StateFlow<PerfilPublicoUiState> = _estado.asStateFlow()

    // Mi perfil público no se puede valorar
    val esMiPerfil: Boolean get() = (sesion.estado.value as? EstadoSesion.Iniciada)?.usuario?.id == usuarioId

    // Las tres peticiones se hacen a la vez. Se llama cada vez que se abre la pantalla, también al
    // volver de sus reseñas o su lista de deseos, para que los contadores estén al día
    fun cargar() {
        viewModelScope.launch {
            if (_estado.value.datos !is EstadoCarga.Contenido) _estado.update { it.copy(datos = EstadoCarga.Cargando) }
            val datos = cargarEstado {
                val perfil = async { bibliotecas.perfil(usuarioId) }
                val anuncios = async { bibliotecas.anunciosDe(usuarioId) }
                val valoraciones = async { bibliotecas.valoraciones(usuarioId) }
                DatosPerfil(perfil.await(), anuncios.await(), valoraciones.await())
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

    fun urlFoto(rutaRelativa: String): String = bibliotecas.urlFoto(rutaRelativa)
}
