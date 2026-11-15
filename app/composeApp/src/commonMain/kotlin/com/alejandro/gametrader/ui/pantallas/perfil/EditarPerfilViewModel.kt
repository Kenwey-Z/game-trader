package com.alejandro.gametrader.ui.pantallas.perfil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.EstadoSesion
import com.alejandro.gametrader.datos.SesionRepository
import com.alejandro.gametrader.datos.UsuarioRepository
import com.alejandro.gametrader.datos.remoto.ErrorApi
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.Limites
import com.alejandro.gametrader.modelo.Validacion
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_foto_no_valida
import com.alejandro.gametrader.ui.componentes.Mensaje
import com.alejandro.gametrader.ui.componentes.aMensaje
import com.alejandro.gametrader.ui.pantallas.acceso.ComprobacionNombreUsuario
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditarPerfilUiState(
    val nombre: String = "",
    val nombreUsuario: String = "",
    val ciudad: String = "",
    val errorNombre: ErrorCampo? = null,
    val errorNombreUsuario: ErrorCampo? = null,
    // true si el nombre de usuario está libre (o es el suyo), false si está cogido y null si aún no se sabe
    val nombreUsuarioLibre: Boolean? = null,
    val errorCiudad: ErrorCampo? = null,
    val enviando: Boolean = false,
    val error: Mensaje? = null,
    val guardado: Boolean = false,
    // La foto se guarda en cuanto se elige o se quita, sin esperar a "Guardar"
    val fotoUrl: String? = null,
    val cambiandoFoto: Boolean = false,
    val errorFoto: Mensaje? = null,
)

// Formulario para cambiar el nombre, el nombre de usuario, la ciudad y la foto de perfil del usuario conectado
class EditarPerfilViewModel(
    sesion: SesionRepository,
    private val usuarios: UsuarioRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(
        (sesion.estado.value as? EstadoSesion.Iniciada)?.usuario.let { usuario ->
            EditarPerfilUiState(
                nombre = usuario?.nombre.orEmpty(),
                nombreUsuario = usuario?.nombreUsuario.orEmpty(),
                ciudad = usuario?.ciudad.orEmpty(),
                fotoUrl = usuario?.fotoUrl,
            )
        },
    )
    val estado: StateFlow<EditarPerfilUiState> = _estado.asStateFlow()

    private val comprobacion = ComprobacionNombreUsuario(usuarios, viewModelScope, propio = _estado.value.nombreUsuario)

    fun cambiarNombre(texto: String) = _estado.update { it.copy(nombre = texto, errorNombre = null, error = null) }
    fun cambiarNombreUsuario(texto: String) {
        val nombre = texto.lowercase()
        _estado.update { it.copy(nombreUsuario = nombre, errorNombreUsuario = null, nombreUsuarioLibre = null, error = null) }
        comprobacion.comprobar(nombre) { libre ->
            _estado.update {
                it.copy(nombreUsuarioLibre = libre, errorNombreUsuario = if (libre == false) ErrorCampo.NOMBRE_USUARIO_OCUPADO else null)
            }
        }
    }

    fun cambiarCiudad(texto: String) = _estado.update { it.copy(ciudad = texto, errorCiudad = null, error = null) }

    fun guardar() {
        val actual = _estado.value
        if (actual.enviando) return
        val errorNombre = Validacion.nombre(actual.nombre)
        val errorCiudad = Validacion.opcional(actual.ciudad, Limites.CIUDAD)
        val errorNombreUsuario = Validacion.nombreUsuario(actual.nombreUsuario)
            ?: ErrorCampo.NOMBRE_USUARIO_OCUPADO.takeIf { actual.nombreUsuarioLibre == false }
        if (errorNombre != null || errorCiudad != null || errorNombreUsuario != null) {
            _estado.update { it.copy(errorNombre = errorNombre, errorCiudad = errorCiudad, errorNombreUsuario = errorNombreUsuario) }
            return
        }
        comprobacion.cancelar()
        viewModelScope.launch {
            _estado.update { it.copy(enviando = true, error = null) }
            try {
                usuarios.actualizarPerfil(actual.nombre, actual.nombreUsuario, actual.ciudad)
                _estado.update { it.copy(guardado = true) }
            } catch (e: Exception) {
                if ((e as? ErrorApi)?.errores?.get("nombreUsuario") == "ocupado") {
                    _estado.update { it.copy(errorNombreUsuario = ErrorCampo.NOMBRE_USUARIO_OCUPADO, nombreUsuarioLibre = false) }
                } else {
                    _estado.update { it.copy(error = e.aMensaje()) }
                }
            } finally {
                _estado.update { it.copy(enviando = false) }
            }
        }
    }

    // bytes es null si la foto elegida no se ha podido leer
    fun elegirFoto(bytes: ByteArray?) {
        if (bytes == null) {
            _estado.update { it.copy(errorFoto = Mensaje.DeRecursos(Res.string.error_foto_no_valida)) }
            return
        }
        cambiarFoto { usuarios.subirFoto(bytes).fotoUrl }
    }

    fun quitarFoto() = cambiarFoto { usuarios.quitarFoto().fotoUrl }

    private fun cambiarFoto(accion: suspend () -> String?) {
        if (_estado.value.cambiandoFoto) return
        viewModelScope.launch {
            _estado.update { it.copy(cambiandoFoto = true, errorFoto = null) }
            try {
                val url = accion()
                _estado.update { it.copy(fotoUrl = url) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update { it.copy(errorFoto = e.aMensaje()) }
            } finally {
                _estado.update { it.copy(cambiandoFoto = false) }
            }
        }
    }
}
