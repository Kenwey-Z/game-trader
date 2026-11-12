package com.alejandro.gametrader.ui.pantallas.resenas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.EstadoSesion
import com.alejandro.gametrader.datos.ResenaRepository
import com.alejandro.gametrader.datos.SesionRepository
import com.alejandro.gametrader.modelo.ComentarioResena
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.LONGITUD_MAXIMA_COMENTARIO
import com.alejandro.gametrader.modelo.Resena
import com.alejandro.gametrader.modelo.Validacion
import com.alejandro.gametrader.modelo.conMeGustaCambiado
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

// La reseña comentada y sus comentarios, del más antiguo al más nuevo
data class DatosComentarios(val resena: Resena, val comentarios: List<ComentarioResena>)

data class ComentariosUiState(
    val datos: EstadoCarga<DatosComentarios> = EstadoCarga.Cargando,
    val texto: String = "",
    val errorTexto: ErrorCampo? = null,
    val enviando: Boolean = false,
    // Error al enviar o al borrar un comentario
    val errorAccion: Mensaje? = null,
)

// Comentarios de una reseña: verlos, escribir uno y borrar los que se pueden borrar (los míos, y todos si
// la reseña es mía). Desde aquí también se da "me gusta" a la reseña
class ComentariosViewModel(
    private val resenaId: Long,
    private val resenas: ResenaRepository,
    private val sesion: SesionRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(ComentariosUiState())
    val estado: StateFlow<ComentariosUiState> = _estado.asStateFlow()

    private val miId: Long? get() = (sesion.estado.value as? EstadoSesion.Iniciada)?.usuario?.id

    init {
        cargar()
    }

    // La reseña y sus comentarios se piden a la vez
    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(datos = EstadoCarga.Cargando) }
            val datos = cargarEstado {
                val resena = async { resenas.resena(resenaId) }
                val comentarios = async { resenas.comentarios(resenaId) }
                DatosComentarios(resena.await(), comentarios.await())
            }
            _estado.update { it.copy(datos = datos) }
        }
    }

    // Lo puede borrar quien lo escribió o el autor de la reseña, igual que comprueba la API
    fun puedeBorrar(comentario: ComentarioResena): Boolean {
        val resena = (_estado.value.datos as? EstadoCarga.Contenido)?.datos?.resena ?: return false
        return miId != null && (comentario.autor.id == miId || resena.autor.id == miId)
    }

    fun cambiarTexto(texto: String) = _estado.update { it.copy(texto = texto, errorTexto = null) }

    fun enviar() {
        val actual = _estado.value
        if (actual.enviando) return
        val error = Validacion.obligatorio(actual.texto) ?: Validacion.opcional(actual.texto, LONGITUD_MAXIMA_COMENTARIO)
        if (error != null) {
            _estado.update { it.copy(errorTexto = error) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(enviando = true, errorAccion = null) }
            try {
                val nuevo = resenas.comentar(resenaId, actual.texto)
                cambiarDatos { it.copy(comentarios = it.comentarios + nuevo, resena = it.resena.conComentarios(+1)) }
                _estado.update { it.copy(texto = "") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update { it.copy(errorAccion = e.aMensaje()) }
            } finally {
                _estado.update { it.copy(enviando = false) }
            }
        }
    }

    fun borrar(comentario: ComentarioResena) {
        viewModelScope.launch {
            _estado.update { it.copy(errorAccion = null) }
            try {
                resenas.borrarComentario(comentario.id)
                cambiarDatos { datos ->
                    datos.copy(comentarios = datos.comentarios.filterNot { it.id == comentario.id }, resena = datos.resena.conComentarios(-1))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update { it.copy(errorAccion = e.aMensaje()) }
            }
        }
    }

    // El "me gusta" cambia al momento. Si la API falla, la reseña vuelve a como estaba
    fun alternarMeGusta() {
        val resena = (_estado.value.datos as? EstadoCarga.Contenido)?.datos?.resena ?: return
        cambiarDatos { it.copy(resena = resena.conMeGustaCambiado()) }
        viewModelScope.launch {
            val definitiva = try {
                resenas.alternarMeGusta(resena)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                resena
            }
            cambiarDatos { it.copy(resena = definitiva) }
        }
    }

    private fun Resena.conComentarios(cambio: Int) = copy(numeroComentarios = (numeroComentarios + cambio).coerceAtLeast(0))

    private fun cambiarDatos(cambio: (DatosComentarios) -> DatosComentarios) = _estado.update { estado ->
        val datos = (estado.datos as? EstadoCarga.Contenido)?.datos ?: return@update estado
        estado.copy(datos = EstadoCarga.Contenido(cambio(datos)))
    }
}
