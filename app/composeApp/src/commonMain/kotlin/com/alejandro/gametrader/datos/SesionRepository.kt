package com.alejandro.gametrader.datos

import kotlinx.coroutines.CancellationException
import com.alejandro.gametrader.datos.local.FavoritoDao
import com.alejandro.gametrader.datos.remoto.AuthDto
import com.alejandro.gametrader.datos.remoto.CambioContrasenaPeticion
import com.alejandro.gametrader.datos.remoto.CambioEmailPeticion
import com.alejandro.gametrader.datos.remoto.ConfirmarCambioEmailPeticion
import com.alejandro.gametrader.datos.remoto.ConfirmarEmailPeticion
import com.alejandro.gametrader.datos.remoto.DesbloqueoPeticion
import com.alejandro.gametrader.datos.remoto.ClienteApi
import com.alejandro.gametrader.datos.remoto.LoginPeticion
import com.alejandro.gametrader.datos.remoto.MotivoCierreSesion
import com.alejandro.gametrader.datos.remoto.RegistroPeticion
import com.alejandro.gametrader.datos.remoto.RegistroRespuesta
import com.alejandro.gametrader.datos.remoto.ReenviarCodigoPeticion
import com.alejandro.gametrader.modelo.Usuario
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

// Estado de la sesión que decide qué ve el usuario: el login o la app
sealed interface EstadoSesion {
    // Todavía se están leyendo las preferencias guardadas
    data object Cargando : EstadoSesion

    // No hay sesión. Si la API la ha cerrado (token caducado o cuenta bloqueada), se dice el motivo
    data class SinSesion(val motivo: MotivoCierreSesion? = null) : EstadoSesion

    data class Iniciada(val usuario: Usuario) : EstadoSesion
}

// Inicio de sesión, registro y cierre de sesión. El token se guarda en local para mantener la sesión
class SesionRepository(
    private val api: ClienteApi,
    private val preferencias: PreferenciasRepository,
    private val favoritoDao: FavoritoDao,
    ambito: CoroutineScope,
) {
    private val motivoUltimoCierre = MutableStateFlow<MotivoCierreSesion?>(null)

    val estado: StateFlow<EstadoSesion> = combine(preferencias.preferencias, motivoUltimoCierre) { datos, motivo ->
        when {
            datos == null -> EstadoSesion.Cargando
            datos.token != null && datos.usuario != null -> EstadoSesion.Iniciada(datos.usuario)
            else -> EstadoSesion.SinSesion(motivo)
        }
    }.stateIn(ambito, SharingStarted.Eagerly, EstadoSesion.Cargando)

    suspend fun iniciarSesion(email: String, contrasena: String) {
        val respuesta: AuthDto = api.post("/api/auth/login", LoginPeticion(email.trim(), contrasena))
        guardar(respuesta)
    }

    // Crea la cuenta y la API envía un código al email. Devuelve el email tal como lo guardó la API, para la
    // pantalla del código. La sesión no empieza hasta confirmarlo
    suspend fun registrar(nombre: String, nombreUsuario: String, email: String, contrasena: String, ciudad: String?): String {
        val respuesta: RegistroRespuesta = api.post(
            "/api/auth/registro",
            RegistroPeticion(nombre.trim(), nombreUsuario.trim().lowercase(), email.trim(), contrasena, ciudad?.trim()?.ifBlank { null }),
        )
        return respuesta.email
    }

    // Con el código bueno, la API confirma la cuenta y devuelve el token: la sesión empieza
    suspend fun confirmarEmail(email: String, codigo: String) {
        val respuesta: AuthDto = api.post("/api/auth/confirmar", ConfirmarEmailPeticion(email.trim(), codigo.trim()))
        guardar(respuesta)
    }

    suspend fun reenviarCodigo(email: String) = api.postSinRespuesta("/api/auth/reenviar-codigo", ReenviarCodigoPeticion(email.trim()))

    // Cambia la contraseña. La API invalida los tokens anteriores y devuelve uno nuevo, que se guarda para
    // seguir con la sesión iniciada en este móvil
    suspend fun cambiarContrasena(actual: String, nueva: String) {
        val respuesta: AuthDto = api.put("/api/auth/contrasena", CambioContrasenaPeticion(actual, nueva))
        guardar(respuesta)
    }

    // Un usuario bloqueado pide que le desbloqueen. Se responde desde el panel de escritorio
    suspend fun pedirDesbloqueo(email: String, contrasena: String, mensaje: String) =
        api.postSinRespuesta("/api/auth/desbloqueo", DesbloqueoPeticion(email.trim(), contrasena, mensaje.trim()))

    // Primer paso para cambiar el email: la API envía un código al email nuevo. Volver a llamarlo envía otro
    suspend fun pedirCambioEmail(emailNuevo: String, contrasenaActual: String) =
        api.postSinRespuesta("/api/auth/email", CambioEmailPeticion(emailNuevo.trim(), contrasenaActual))

    // Segundo paso: con el código bueno, la API devuelve el perfil ya con el email nuevo y se guarda en el móvil
    suspend fun confirmarCambioEmail(codigo: String) {
        val usuario: Usuario = api.post("/api/auth/email/confirmar", ConfirmarCambioEmailPeticion(codigo.trim()))
        preferencias.guardarUsuario(usuario)
    }

    // Cierra la sesión: borra el token, los datos del usuario y sus favoritos guardados en el móvil
    suspend fun cerrarSesion(motivo: MotivoCierreSesion? = null) {
        // Si la cierra el usuario, se avisa también a la API para que el token deje de valer. Si falla
        // (por ejemplo, sin conexión), la sesión se cierra igualmente en el móvil
        if (motivo == null) {
            try {
                api.postSinRespuesta("/api/auth/logout")
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
        motivoUltimoCierre.value = motivo
        preferencias.borrarSesion()
        favoritoDao.borrarTodos()
    }

    private suspend fun guardar(respuesta: AuthDto) {
        motivoUltimoCierre.value = null
        preferencias.guardarSesion(respuesta.token, respuesta.usuario)
    }
}
