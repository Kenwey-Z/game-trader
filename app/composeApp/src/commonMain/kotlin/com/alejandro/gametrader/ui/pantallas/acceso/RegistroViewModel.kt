package com.alejandro.gametrader.ui.pantallas.acceso

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.SesionRepository
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.Validacion
import com.alejandro.gametrader.recursos.Res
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
    val email: String = "",
    val contrasena: String = "",
    val repetirContrasena: String = "",
    val ciudad: String = "",
    val errorNombre: ErrorCampo? = null,
    val errorEmail: ErrorCampo? = null,
    val errorContrasena: ErrorCampo? = null,
    val errorRepetir: ErrorCampo? = null,
    val errorCiudad: ErrorCampo? = null,
    val enviando: Boolean = false,
    val error: Mensaje? = null,
)

// Formulario de registro. Al crear la cuenta, la API devuelve un token y el usuario entra directamente
class RegistroViewModel(private val sesion: SesionRepository) : ViewModel() {

    private val _estado = MutableStateFlow(RegistroUiState())
    val estado: StateFlow<RegistroUiState> = _estado.asStateFlow()

    fun cambiarNombre(texto: String) = _estado.update { it.copy(nombre = texto, errorNombre = null, error = null) }
    fun cambiarEmail(texto: String) = _estado.update { it.copy(email = texto, errorEmail = null, error = null) }
    fun cambiarContrasena(texto: String) =
        _estado.update { it.copy(contrasena = texto, errorContrasena = null, errorRepetir = null, error = null) }
    fun cambiarRepetirContrasena(texto: String) =
        _estado.update { it.copy(repetirContrasena = texto, errorRepetir = null, error = null) }
    fun cambiarCiudad(texto: String) = _estado.update { it.copy(ciudad = texto, errorCiudad = null, error = null) }

    // Valida todos los campos a la vez, para que el usuario vea todos los errores de una vez
    fun registrarse() {
        val actual = _estado.value
        if (actual.enviando) return
        val validado = actual.copy(
            errorNombre = Validacion.nombre(actual.nombre),
            errorEmail = Validacion.email(actual.email),
            errorContrasena = Validacion.contrasenaNueva(actual.contrasena),
            errorRepetir = Validacion.repetirContrasena(actual.contrasena, actual.repetirContrasena),
            errorCiudad = Validacion.opcional(actual.ciudad, 100),
        )
        val hayErrores = listOf(
            validado.errorNombre, validado.errorEmail, validado.errorContrasena, validado.errorRepetir, validado.errorCiudad,
        ).any { it != null }
        if (hayErrores) {
            _estado.value = validado
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(enviando = true, error = null) }
            try {
                sesion.registrar(actual.nombre, actual.email, actual.contrasena, actual.ciudad)
            } catch (e: Exception) {
                _estado.update { it.copy(error = e.aMensaje(mapOf(409 to Res.string.error_email_repetido))) }
            } finally {
                _estado.update { it.copy(enviando = false) }
            }
        }
    }
}
