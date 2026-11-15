package com.alejandro.gametrader.ui.pantallas.acceso

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.PreferenciasRepository
import com.alejandro.gametrader.datos.SesionRepository
import com.alejandro.gametrader.datos.remoto.ErrorApi
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.Validacion
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_credenciales
import com.alejandro.gametrader.recursos.error_cuenta_bloqueada
import com.alejandro.gametrader.recursos.error_demasiados_intentos
import com.alejandro.gametrader.ui.componentes.Mensaje
import com.alejandro.gametrader.ui.componentes.aMensaje
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val contrasena: String = "",
    val errorEmail: ErrorCampo? = null,
    val errorContrasena: ErrorCampo? = null,
    val enviando: Boolean = false,
    val error: Mensaje? = null,
    // Si la cuenta aún no está confirmada, su email: la pantalla abre la del código
    val emailPorConfirmar: String? = null,
)

// Formulario de inicio de sesión. Si el login va bien, la sesión cambia y la app pasa sola a Inicio
class LoginViewModel(
    private val sesion: SesionRepository,
    preferencias: PreferenciasRepository,
) : ViewModel() {

    // El email y la contraseña empiezan con los de Ajustes > Conexión, si se han guardado
    private val _estado = MutableStateFlow(
        LoginUiState(
            email = preferencias.actuales.usuarioConexion,
            contrasena = preferencias.actuales.contrasenaConexion,
        ),
    )
    val estado: StateFlow<LoginUiState> = _estado.asStateFlow()

    fun cambiarEmail(texto: String) = _estado.update { it.copy(email = texto, errorEmail = null, error = null) }

    fun cambiarContrasena(texto: String) =
        _estado.update { it.copy(contrasena = texto, errorContrasena = null, error = null) }

    // La pantalla lo llama al abrir la del código, para no volver a abrirla al volver atrás
    fun confirmacionAbierta() = _estado.update { it.copy(emailPorConfirmar = null) }

    fun entrar() {
        val actual = _estado.value
        if (actual.enviando) return
        val errorEmail = Validacion.email(actual.email)
        val errorContrasena = Validacion.obligatorio(actual.contrasena)
        if (errorEmail != null || errorContrasena != null) {
            _estado.update { it.copy(errorEmail = errorEmail, errorContrasena = errorContrasena) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(enviando = true, error = null) }
            try {
                sesion.iniciarSesion(actual.email, actual.contrasena)
            } catch (e: Exception) {
                if ((e as? ErrorApi)?.errores?.get("cuenta") == "sin_confirmar") {
                    _estado.update { it.copy(emailPorConfirmar = actual.email.trim()) }
                    return@launch
                }
                val mensaje = e.aMensaje(
                    mapOf(
                        401 to Res.string.error_credenciales,
                        403 to Res.string.error_cuenta_bloqueada,
                        429 to Res.string.error_demasiados_intentos,
                    ),
                )
                _estado.update { it.copy(error = mensaje) }
            } finally {
                _estado.update { it.copy(enviando = false) }
            }
        }
    }
}
