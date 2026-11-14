package com.alejandro.gametrader.ui.pantallas.ajustes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.SesionRepository
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.Validacion
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_contrasena_actual
import com.alejandro.gametrader.recursos.error_demasiados_intentos
import com.alejandro.gametrader.ui.componentes.Mensaje
import com.alejandro.gametrader.ui.componentes.aMensaje
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CambiarContrasenaUiState(
    val actual: String = "",
    val nueva: String = "",
    val repetir: String = "",
    val errorActual: ErrorCampo? = null,
    val errorNueva: ErrorCampo? = null,
    val errorRepetir: ErrorCampo? = null,
    val enviando: Boolean = false,
    val error: Mensaje? = null,
    val cambiada: Boolean = false,
)

// Cambio de contraseña desde Ajustes: la actual y la nueva dos veces, con las mismas reglas que el registro
class CambiarContrasenaViewModel(private val sesion: SesionRepository) : ViewModel() {

    private val _estado = MutableStateFlow(CambiarContrasenaUiState())
    val estado: StateFlow<CambiarContrasenaUiState> = _estado.asStateFlow()

    fun cambiarActual(texto: String) = _estado.update { it.copy(actual = texto, errorActual = null, error = null, cambiada = false) }
    fun cambiarNueva(texto: String) =
        _estado.update { it.copy(nueva = texto, errorNueva = null, errorRepetir = null, error = null, cambiada = false) }
    fun cambiarRepetir(texto: String) = _estado.update { it.copy(repetir = texto, errorRepetir = null, error = null, cambiada = false) }

    fun guardar() {
        val actual = _estado.value
        if (actual.enviando) return
        val validado = actual.copy(
            errorActual = Validacion.obligatorio(actual.actual),
            errorNueva = Validacion.contrasenaNueva(actual.nueva),
            errorRepetir = Validacion.repetirContrasena(actual.nueva, actual.repetir),
        )
        if (listOf(validado.errorActual, validado.errorNueva, validado.errorRepetir).any { it != null }) {
            _estado.value = validado
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(enviando = true, error = null) }
            try {
                sesion.cambiarContrasena(actual.actual, actual.nueva)
                // Los campos se vacían para que la contraseña no se quede escrita en pantalla
                _estado.value = CambiarContrasenaUiState(cambiada = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // 400: la actual no es correcta (el resto de reglas ya se comprueban aquí antes de enviar)
                val mensaje = e.aMensaje(mapOf(400 to Res.string.error_contrasena_actual, 429 to Res.string.error_demasiados_intentos))
                _estado.update { it.copy(error = mensaje) }
            } finally {
                _estado.update { it.copy(enviando = false) }
            }
        }
    }
}
