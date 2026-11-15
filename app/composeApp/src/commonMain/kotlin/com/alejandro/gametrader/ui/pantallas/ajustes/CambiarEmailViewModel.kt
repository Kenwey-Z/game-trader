package com.alejandro.gametrader.ui.pantallas.ajustes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.SesionRepository
import com.alejandro.gametrader.datos.remoto.ErrorApi
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.Validacion
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.codigo_reenviado
import com.alejandro.gametrader.recursos.error_codigo_caducado
import com.alejandro.gametrader.recursos.error_codigo_demasiados
import com.alejandro.gametrader.recursos.error_codigo_espera
import com.alejandro.gametrader.recursos.error_codigo_incorrecto
import com.alejandro.gametrader.recursos.error_contrasena_actual
import com.alejandro.gametrader.recursos.error_correo_no_enviado
import com.alejandro.gametrader.recursos.error_demasiados_intentos
import com.alejandro.gametrader.recursos.error_email_igual
import com.alejandro.gametrader.recursos.error_email_repetido
import com.alejandro.gametrader.ui.componentes.Mensaje
import com.alejandro.gametrader.ui.componentes.aMensaje
import com.alejandro.gametrader.ui.pantallas.acceso.CIFRAS_CODIGO
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Los dos pasos del cambio: escribir el email nuevo y luego el código que le llega
enum class PasoCambioEmail { PEDIR, CODIGO, HECHO }

data class CambiarEmailUiState(
    val paso: PasoCambioEmail = PasoCambioEmail.PEDIR,
    val emailNuevo: String = "",
    val contrasena: String = "",
    val codigo: String = "",
    val errorEmail: ErrorCampo? = null,
    val errorContrasena: ErrorCampo? = null,
    val errorCodigo: ErrorCampo? = null,
    val enviando: Boolean = false,
    val error: Mensaje? = null,
    // Aviso de que se ha enviado un código nuevo
    val aviso: Mensaje? = null,
)

// Cambio de email desde Ajustes. Primero se pide con la contraseña actual y la API envía un código al email
// nuevo; con ese código, la cuenta pasa a usarlo. Hasta entonces sigue con el de siempre
class CambiarEmailViewModel(private val sesion: SesionRepository) : ViewModel() {

    private val _estado = MutableStateFlow(CambiarEmailUiState())
    val estado: StateFlow<CambiarEmailUiState> = _estado.asStateFlow()

    fun cambiarEmail(texto: String) = _estado.update { it.copy(emailNuevo = texto, errorEmail = null, error = null) }
    fun cambiarContrasena(texto: String) = _estado.update { it.copy(contrasena = texto, errorContrasena = null, error = null) }
    fun cambiarCodigo(texto: String) = _estado.update {
        it.copy(codigo = texto.filter(Char::isDigit).take(CIFRAS_CODIGO), errorCodigo = null, error = null, aviso = null)
    }

    // Primer paso. Si sale bien, pasa a la pantalla del código
    fun pedir() {
        val actual = _estado.value
        if (actual.enviando) return
        val errorEmail = Validacion.email(actual.emailNuevo)
        val errorContrasena = Validacion.obligatorio(actual.contrasena)
        if (errorEmail != null || errorContrasena != null) {
            _estado.update { it.copy(errorEmail = errorEmail, errorContrasena = errorContrasena) }
            return
        }
        enviarPeticion { _estado.update { it.copy(paso = PasoCambioEmail.CODIGO, codigo = "") } }
    }

    // Vuelve a pedir el cambio con los mismos datos, y la API envía otro código
    fun reenviar() = enviarPeticion { _estado.update { it.copy(codigo = "", aviso = Mensaje.DeRecursos(Res.string.codigo_reenviado)) } }

    // Para corregir el email si se escribió mal: vuelve al primer paso con lo escrito
    fun volverAPedir() = _estado.update { it.copy(paso = PasoCambioEmail.PEDIR, codigo = "", error = null, aviso = null) }

    fun confirmar() {
        val actual = _estado.value
        if (actual.enviando) return
        val errorCodigo = Validacion.codigo(actual.codigo)
        if (errorCodigo != null) {
            _estado.update { it.copy(errorCodigo = errorCodigo) }
            return
        }
        ejecutar(
            accion = {
                sesion.confirmarCambioEmail(actual.codigo)
                // La contraseña no se queda guardada en memoria más de lo necesario
                _estado.update { CambiarEmailUiState(paso = PasoCambioEmail.HECHO, emailNuevo = it.emailNuevo.trim().lowercase()) }
            },
            errores = { e ->
                val campo = (e as? ErrorApi)?.errores
                e.aMensaje(
                    mapOf(
                        400 to if (campo?.get("codigo") == "caducado") Res.string.error_codigo_caducado else Res.string.error_codigo_incorrecto,
                        409 to Res.string.error_email_repetido,
                        429 to Res.string.error_codigo_demasiados,
                    ),
                )
            },
        )
    }

    private fun enviarPeticion(alTerminar: () -> Unit) {
        val actual = _estado.value
        if (actual.enviando) return
        ejecutar(
            accion = {
                sesion.pedirCambioEmail(actual.emailNuevo, actual.contrasena)
                alTerminar()
            },
            errores = { e ->
                // Un 400 es la contraseña mal o el mismo email; un 429, esperar un minuto o demasiadas contraseñas mal
                val campo = (e as? ErrorApi)?.errores
                e.aMensaje(
                    mapOf(
                        400 to if (campo?.get("emailNuevo") == "igual") Res.string.error_email_igual else Res.string.error_contrasena_actual,
                        409 to Res.string.error_email_repetido,
                        429 to if (campo?.get("codigo") == "espera") Res.string.error_codigo_espera else Res.string.error_demasiados_intentos,
                        503 to Res.string.error_correo_no_enviado,
                    ),
                )
            },
        )
    }

    // Marca que se está enviando y convierte los errores de la API en un mensaje para el usuario
    private fun ejecutar(accion: suspend () -> Unit, errores: (Exception) -> Mensaje) {
        viewModelScope.launch {
            _estado.update { it.copy(enviando = true, error = null, aviso = null) }
            try {
                accion()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update { it.copy(error = errores(e)) }
            } finally {
                _estado.update { it.copy(enviando = false) }
            }
        }
    }
}
