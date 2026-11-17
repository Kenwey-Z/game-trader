package com.alejandro.gametrader.ui.pantallas.acceso

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.PreferenciasRepository
import com.alejandro.gametrader.datos.SesionRepository
import com.alejandro.gametrader.datos.remoto.ErrorApi
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.EstadoPeticion
import com.alejandro.gametrader.modelo.Limites
import com.alejandro.gametrader.modelo.Sancion
import com.alejandro.gametrader.modelo.Validacion
import com.alejandro.gametrader.modelo.sancionDe
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_credenciales
import com.alejandro.gametrader.recursos.error_cuenta_bloqueada
import com.alejandro.gametrader.recursos.error_demasiados_intentos
import com.alejandro.gametrader.recursos.error_desbloqueo_espera
import com.alejandro.gametrader.ui.componentes.Mensaje
import com.alejandro.gametrader.ui.componentes.aMensaje
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// La cuenta está bloqueada: cómo va su petición de desbloqueo (null si no ha pedido ninguna), si se rechazó, lo
// que contestó el administrador, y el motivo del bloqueo y cuánto le falta (si es temporal)
data class CuentaBloqueada(
    val peticion: EstadoPeticion? = null,
    val respuesta: String? = null,
    val sancion: Sancion = Sancion(),
)

data class LoginUiState(
    val email: String = "",
    val contrasena: String = "",
    val errorEmail: ErrorCampo? = null,
    val errorContrasena: ErrorCampo? = null,
    val enviando: Boolean = false,
    val error: Mensaje? = null,
    // Si la cuenta aún no está confirmada, su email: la pantalla abre la del código
    val emailPorConfirmar: String? = null,
    // Si la cuenta está bloqueada, la pantalla lo explica y deja pedir el desbloqueo
    val bloqueo: CuentaBloqueada? = null,
    // Diálogo para pedir el desbloqueo
    val pidiendoDesbloqueo: Boolean = false,
    val mensajeDesbloqueo: String = "",
    val errorMensajeDesbloqueo: ErrorCampo? = null,
    val enviandoDesbloqueo: Boolean = false,
    val errorDesbloqueo: Mensaje? = null,
)

// Formulario de inicio de sesión. Si el login va bien, la sesión cambia y la app pasa sola a Inicio. Si la cuenta
// está bloqueada, desde aquí se pide el desbloqueo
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

    // Al cambiar de cuenta, el aviso de bloqueo de la anterior ya no vale
    fun cambiarEmail(texto: String) = _estado.update { it.copy(email = texto, errorEmail = null, error = null, bloqueo = null) }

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
            _estado.update { it.copy(enviando = true, error = null, bloqueo = null) }
            try {
                sesion.iniciarSesion(actual.email, actual.contrasena)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val errores = (e as? ErrorApi)?.errores
                when (errores?.get("cuenta")) {
                    "sin_confirmar" -> _estado.update { it.copy(emailPorConfirmar = actual.email.trim()) }
                    "bloqueada" -> _estado.update {
                        val peticion = EstadoPeticion.entries.firstOrNull { estado -> estado.name == errores["peticion"] }
                        it.copy(bloqueo = CuentaBloqueada(peticion, errores["respuesta"], sancionDe(errores)))
                    }
                    else -> {
                        val mensaje = e.aMensaje(
                            mapOf(
                                401 to Res.string.error_credenciales,
                                403 to Res.string.error_cuenta_bloqueada,
                                429 to Res.string.error_demasiados_intentos,
                            ),
                        )
                        _estado.update { it.copy(error = mensaje) }
                    }
                }
            } finally {
                _estado.update { it.copy(enviando = false) }
            }
        }
    }

    fun abrirDesbloqueo() = _estado.update { it.copy(pidiendoDesbloqueo = true, errorDesbloqueo = null) }
    fun cerrarDesbloqueo() = _estado.update { it.copy(pidiendoDesbloqueo = false, errorDesbloqueo = null) }
    fun cambiarMensajeDesbloqueo(texto: String) =
        _estado.update { it.copy(mensajeDesbloqueo = texto, errorMensajeDesbloqueo = null, errorDesbloqueo = null) }

    // Envía la petición con el email y la contraseña escritos, que demuestran que la cuenta es suya
    fun pedirDesbloqueo() {
        val actual = _estado.value
        if (actual.enviandoDesbloqueo) return
        val errorMensaje = Validacion.obligatorio(actual.mensajeDesbloqueo)
            ?: Validacion.opcional(actual.mensajeDesbloqueo, Limites.MENSAJE_DESBLOQUEO)
        if (errorMensaje != null) {
            _estado.update { it.copy(errorMensajeDesbloqueo = errorMensaje) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(enviandoDesbloqueo = true, errorDesbloqueo = null) }
            try {
                sesion.pedirDesbloqueo(actual.email, actual.contrasena, actual.mensajeDesbloqueo)
                _estado.update {
                    it.copy(pidiendoDesbloqueo = false, mensajeDesbloqueo = "", bloqueo = it.bloqueoPendiente())
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // 409: ya había una pendiente, así que se dice como si se acabara de enviar
                if ((e as? ErrorApi)?.estado == 409) {
                    _estado.update { it.copy(pidiendoDesbloqueo = false, bloqueo = it.bloqueoPendiente()) }
                    return@launch
                }
                // Un 429 puede ser "ya lo pediste hoy" o demasiadas contraseñas mal: lo dice el campo "peticion"
                val esperaPeticion = (e as? ErrorApi)?.errores?.get("peticion") == "espera"
                val mensaje = e.aMensaje(
                    mapOf(
                        401 to Res.string.error_credenciales,
                        429 to if (esperaPeticion) Res.string.error_desbloqueo_espera else Res.string.error_demasiados_intentos,
                    ),
                )
                _estado.update { it.copy(errorDesbloqueo = mensaje) }
            } finally {
                _estado.update { it.copy(enviandoDesbloqueo = false) }
            }
        }
    }
}

// Tras pedir el desbloqueo, la petición queda pendiente, pero se sigue viendo el motivo y la cuenta atrás
private fun LoginUiState.bloqueoPendiente() =
    bloqueo?.copy(peticion = EstadoPeticion.PENDIENTE, respuesta = null) ?: CuentaBloqueada(EstadoPeticion.PENDIENTE)
