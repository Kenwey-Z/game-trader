package com.alejandro.gametrader.ui.pantallas.acceso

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
import com.alejandro.gametrader.recursos.error_correo_no_enviado
import com.alejandro.gametrader.ui.componentes.Mensaje
import com.alejandro.gametrader.ui.componentes.aMensaje
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Las cifras del código: no se deja escribir más
const val CIFRAS_CODIGO = 6

data class ConfirmarEmailUiState(
    val codigo: String = "",
    val errorCodigo: ErrorCampo? = null,
    val enviando: Boolean = false,
    val reenviando: Boolean = false,
    val error: Mensaje? = null,
    // Aviso de que se ha enviado un código nuevo
    val aviso: Mensaje? = null,
)

// Pantalla del código que llega por correo al registrarse. Con el código bueno, la API devuelve el token
// y la app pasa sola a Inicio, igual que al iniciar sesión
class ConfirmarEmailViewModel(
    val email: String,
    private val sesion: SesionRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(ConfirmarEmailUiState())
    val estado: StateFlow<ConfirmarEmailUiState> = _estado.asStateFlow()

    // Solo cifras, y como mucho 6
    fun cambiarCodigo(texto: String) = _estado.update {
        it.copy(codigo = texto.filter(Char::isDigit).take(CIFRAS_CODIGO), errorCodigo = null, error = null, aviso = null)
    }

    fun confirmar() {
        val actual = _estado.value
        if (actual.enviando) return
        val errorCodigo = Validacion.codigo(actual.codigo)
        if (errorCodigo != null) {
            _estado.update { it.copy(errorCodigo = errorCodigo) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(enviando = true, error = null, aviso = null) }
            try {
                sesion.confirmarEmail(email, actual.codigo)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Un 400 puede ser código incorrecto o caducado: la API lo dice en el campo "codigo"
                val caducado = (e as? ErrorApi)?.errores?.get("codigo") == "caducado"
                val mensaje = e.aMensaje(
                    mapOf(
                        400 to if (caducado) Res.string.error_codigo_caducado else Res.string.error_codigo_incorrecto,
                        429 to Res.string.error_codigo_demasiados,
                    ),
                )
                _estado.update { it.copy(error = mensaje) }
            } finally {
                _estado.update { it.copy(enviando = false) }
            }
        }
    }

    fun reenviar() {
        if (_estado.value.reenviando) return
        viewModelScope.launch {
            _estado.update { it.copy(reenviando = true, error = null, aviso = null) }
            try {
                sesion.reenviarCodigo(email)
                _estado.update { it.copy(codigo = "", aviso = Mensaje.DeRecursos(Res.string.codigo_reenviado)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val mensaje = e.aMensaje(mapOf(429 to Res.string.error_codigo_espera, 503 to Res.string.error_correo_no_enviado))
                _estado.update { it.copy(error = mensaje) }
            } finally {
                _estado.update { it.copy(reenviando = false) }
            }
        }
    }
}
