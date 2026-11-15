package com.alejandro.gametrader.ui.pantallas.acceso

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.SesionRepository
import com.alejandro.gametrader.datos.UsuarioRepository
import com.alejandro.gametrader.datos.remoto.ErrorApi
import com.alejandro.gametrader.modelo.Limites
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.Validacion
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_correo_no_enviado
import com.alejandro.gametrader.recursos.error_email_repetido
import com.alejandro.gametrader.ui.componentes.Mensaje
import com.alejandro.gametrader.ui.componentes.aMensaje
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegistroUiState(
    val nombre: String = "",
    val nombreUsuario: String = "",
    val email: String = "",
    val contrasena: String = "",
    val repetirContrasena: String = "",
    val ciudad: String = "",
    val errorNombre: ErrorCampo? = null,
    val errorNombreUsuario: ErrorCampo? = null,
    // true si el nombre de usuario está libre, false si está cogido y null si aún no se sabe
    val nombreUsuarioLibre: Boolean? = null,
    val errorEmail: ErrorCampo? = null,
    val errorContrasena: ErrorCampo? = null,
    val errorRepetir: ErrorCampo? = null,
    val errorCiudad: ErrorCampo? = null,
    val enviando: Boolean = false,
    val error: Mensaje? = null,
    // Cuando la cuenta se ha creado, el email al que se ha enviado el código: la pantalla abre la del código
    val emailPorConfirmar: String? = null,
)

// Formulario de registro. Al crear la cuenta, la API envía un código al email y se pasa a la pantalla del código
class RegistroViewModel(
    private val sesion: SesionRepository,
    usuarios: UsuarioRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(RegistroUiState())
    val estado: StateFlow<RegistroUiState> = _estado.asStateFlow()

    private val comprobacion = ComprobacionNombreUsuario(usuarios, viewModelScope)

    fun cambiarNombre(texto: String) = _estado.update { it.copy(nombre = texto, errorNombre = null, error = null) }
    // Se escribe siempre en minúsculas, y se comprueba si está libre mientras se escribe
    fun cambiarNombreUsuario(texto: String) {
        val nombre = texto.lowercase()
        _estado.update { it.copy(nombreUsuario = nombre, errorNombreUsuario = null, nombreUsuarioLibre = null, error = null) }
        comprobacion.comprobar(nombre) { libre ->
            _estado.update {
                it.copy(nombreUsuarioLibre = libre, errorNombreUsuario = if (libre == false) ErrorCampo.NOMBRE_USUARIO_OCUPADO else null)
            }
        }
    }

    fun cambiarEmail(texto: String) = _estado.update { it.copy(email = texto, errorEmail = null, error = null) }
    fun cambiarContrasena(texto: String) =
        _estado.update { it.copy(contrasena = texto, errorContrasena = null, errorRepetir = null, error = null) }
    fun cambiarRepetirContrasena(texto: String) =
        _estado.update { it.copy(repetirContrasena = texto, errorRepetir = null, error = null) }
    fun cambiarCiudad(texto: String) = _estado.update { it.copy(ciudad = texto, errorCiudad = null, error = null) }

    // La pantalla lo llama al abrir la del código, para no volver a abrirla al volver atrás
    fun confirmacionAbierta() = _estado.update { it.copy(emailPorConfirmar = null) }

    // Valida todos los campos a la vez, para que el usuario vea todos los errores de una vez
    fun registrarse() {
        val actual = _estado.value
        if (actual.enviando) return
        val validado = actual.copy(
            errorNombre = Validacion.nombre(actual.nombre),
            errorNombreUsuario = Validacion.nombreUsuario(actual.nombreUsuario)
                ?: ErrorCampo.NOMBRE_USUARIO_OCUPADO.takeIf { actual.nombreUsuarioLibre == false },
            errorEmail = Validacion.email(actual.email),
            errorContrasena = Validacion.contrasenaNueva(actual.contrasena),
            errorRepetir = Validacion.repetirContrasena(actual.contrasena, actual.repetirContrasena),
            errorCiudad = Validacion.opcional(actual.ciudad, Limites.CIUDAD),
        )
        val hayErrores = listOf(
            validado.errorNombre, validado.errorNombreUsuario, validado.errorEmail, validado.errorContrasena, validado.errorRepetir, validado.errorCiudad,
        ).any { it != null }
        if (hayErrores) {
            _estado.value = validado
            return
        }
        comprobacion.cancelar()
        viewModelScope.launch {
            _estado.update { it.copy(enviando = true, error = null) }
            try {
                val email = sesion.registrar(actual.nombre, actual.nombreUsuario, actual.email, actual.contrasena, actual.ciudad)
                _estado.update { it.copy(emailPorConfirmar = email) }
            } catch (e: Exception) {
                // Si alguien ha cogido el nombre de usuario justo ahora, se dice debajo de su campo
                if ((e as? ErrorApi)?.errores?.get("nombreUsuario") == "ocupado") {
                    _estado.update { it.copy(errorNombreUsuario = ErrorCampo.NOMBRE_USUARIO_OCUPADO, nombreUsuarioLibre = false) }
                    return@launch
                }
                _estado.update { it.copy(error = e.aMensaje(mapOf(409 to Res.string.error_email_repetido, 503 to Res.string.error_correo_no_enviado))) }
            } finally {
                _estado.update { it.copy(enviando = false) }
            }
        }
    }
}
