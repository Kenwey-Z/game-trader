package com.alejandro.gametrader.ui.pantallas.acceso

import com.alejandro.gametrader.datos.UsuarioRepository
import com.alejandro.gametrader.modelo.Validacion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Espera desde la última tecla antes de preguntar a la API, para no hacer una petición por letra
const val ESPERA_COMPROBAR_NOMBRE_MS = 500L

// Comprueba si un nombre de usuario está libre mientras se escribe, en el registro y en Editar perfil. Si es el
// nombre que ya tiene el usuario ([propio]) no pregunta: está libre para él
class ComprobacionNombreUsuario(
    private val usuarios: UsuarioRepository,
    private val ambito: CoroutineScope,
    private val propio: String? = null,
) {
    private var trabajo: Job? = null

    // Al enviar el formulario manda la respuesta de la API: una comprobación pendiente no debe pisarla después
    fun cancelar() {
        trabajo?.cancel()
    }

    // alResultado recibe true (libre), false (cogido) o null (formato no válido o sin conexión: no se sabe)
    fun comprobar(texto: String, alResultado: (Boolean?) -> Unit) {
        trabajo?.cancel()
        val nombre = texto.trim().lowercase()
        if (Validacion.nombreUsuario(nombre) != null) {
            alResultado(null)
            return
        }
        if (nombre == propio) {
            alResultado(true)
            return
        }
        trabajo = ambito.launch {
            delay(ESPERA_COMPROBAR_NOMBRE_MS)
            val libre = try {
                usuarios.nombreUsuarioDisponible(nombre)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            alResultado(libre)
        }
    }
}
