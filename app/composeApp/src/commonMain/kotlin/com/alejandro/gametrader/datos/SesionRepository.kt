package com.alejandro.gametrader.datos

import com.alejandro.gametrader.datos.local.FavoritoDao
import com.alejandro.gametrader.datos.remoto.AuthDto
import com.alejandro.gametrader.datos.remoto.ClienteApi
import com.alejandro.gametrader.datos.remoto.LoginPeticion
import com.alejandro.gametrader.datos.remoto.MotivoCierreSesion
import com.alejandro.gametrader.datos.remoto.RegistroPeticion
import com.alejandro.gametrader.datos.remoto.VersionDto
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

    suspend fun registrar(nombre: String, email: String, contrasena: String, ciudad: String?) {
        val respuesta: AuthDto = api.post(
            "/api/auth/registro",
            RegistroPeticion(nombre.trim(), email.trim(), contrasena, ciudad?.trim()?.ifBlank { null }),
        )
        guardar(respuesta)
    }

    // Cierra la sesión: borra el token, los datos del usuario y sus favoritos guardados en el móvil
    suspend fun cerrarSesion(motivo: MotivoCierreSesion? = null) {
        motivoUltimoCierre.value = motivo
        preferencias.borrarSesion()
        favoritoDao.borrarTodos()
    }

    // Pregunta su versión a la API en la dirección indicada, para el botón "Probar conexión"
    suspend fun probarConexion(urlServidor: String): VersionDto = api.versionEn(urlServidor)

    private suspend fun guardar(respuesta: AuthDto) {
        motivoUltimoCierre.value = null
        preferencias.guardarSesion(respuesta.token, respuesta.usuario)
    }
}
